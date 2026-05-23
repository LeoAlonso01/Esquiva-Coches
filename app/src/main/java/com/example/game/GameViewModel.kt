package com.example.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.db.AppDatabase
import com.example.db.HighScore
import com.example.db.ScoreRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.random.Random

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val scoreRepository: ScoreRepository
    val topScores = MutableStateFlow<List<HighScore>>(emptyList())

    init {
        val db = AppDatabase.getDatabase(application)
        scoreRepository = ScoreRepository(db.highScoreDao())
        
        // Listen to top scores
        viewModelScope.launch {
            scoreRepository.topScores.collectLatest {
                topScores.value = it
            }
        }
    }

    // Game states
    private val _gameState = MutableStateFlow(GameState.MENU)
    val gameState: StateFlow<GameState> = _gameState.asStateFlow()

    private val _playerCar = MutableStateFlow(PlayerCar())
    val playerCar: StateFlow<PlayerCar> = _playerCar.asStateFlow()

    private val _obstacles = MutableStateFlow<List<Obstacle>>(emptyList())
    val obstacles: StateFlow<List<Obstacle>> = _obstacles.asStateFlow()

    private val _collectibles = MutableStateFlow<List<Collectible>>(emptyList())
    val collectibles: StateFlow<List<Collectible>> = _collectibles.asStateFlow()

    private val _uiState = MutableStateFlow(GameUIState())
    val uiState: StateFlow<GameUIState> = _uiState.asStateFlow()

    // Animation & Visual offsets
    private val _roadScroll = MutableStateFlow(0f)
    val roadScroll: StateFlow<Float> = _roadScroll.asStateFlow()

    private val _screenShake = MutableStateFlow(0f)
    val screenShake: StateFlow<Float> = _screenShake.asStateFlow()

    private val _redFlash = MutableStateFlow(false)
    val redFlash: StateFlow<Boolean> = _redFlash.asStateFlow()

    // Driving controls (Hold logic)
    private var isPressingLeft = false
    private var isPressingRight = false

    // Game loop variables
    private var gameJob: Job? = null
    private var lastTimeMillis = 0L
    private var obstacleIdCounter = 0L
    private var collectibleIdCounter = 0L
    private var particleIdCounter = 0L
    private var textIdCounter = 0L
    private var spawnTimer = 0f
    private var speedTimer = 0f

    // Configurable speeds
    private val baseCarSpeed = 1.0f // movement sensitivity of arrow keys

    fun startGame() {
        _gameState.value = GameState.PLAYING
        _playerCar.value = PlayerCar(x = 0.5f, color = _playerCar.value.color)
        _obstacles.value = emptyList()
        _collectibles.value = emptyList()
        _uiState.value = GameUIState(
            score = 0,
            distance = 0,
            speedKmh = 80,
            lives = 3,
            isShielded = false,
            isInvulnerable = false
        )
        _roadScroll.value = 0f
        _screenShake.value = 0f
        _redFlash.value = false
        isPressingLeft = false
        isPressingRight = false
        spawnTimer = 0f
        speedTimer = 0f
        lastTimeMillis = System.currentTimeMillis()

        // Restart ticker job
        gameJob?.cancel()
        gameJob = viewModelScope.launch {
            while (_gameState.value == GameState.PLAYING) {
                val now = System.currentTimeMillis()
                val dt = (now - lastTimeMillis).coerceIn(1L, 100L) / 1000f // clamped delta time
                lastTimeMillis = now

                updateGamePhysics(dt)
                delay(16L) // Cap at ~60fps
            }
        }
    }

    fun pauseGame() {
        if (_gameState.value == GameState.PLAYING) {
            _gameState.value = GameState.PAUSED
            gameJob?.cancel()
        }
    }

    fun resumeGame() {
        if (_gameState.value == GameState.PAUSED) {
            _gameState.value = GameState.PLAYING
            lastTimeMillis = System.currentTimeMillis()
            gameJob?.cancel()
            gameJob = viewModelScope.launch {
                while (_gameState.value == GameState.PLAYING) {
                    val now = System.currentTimeMillis()
                    val dt = (now - lastTimeMillis).coerceIn(1L, 100L) / 1000f
                    lastTimeMillis = now

                    updateGamePhysics(dt)
                    delay(16L)
                }
            }
        }
    }

    fun setCarColor(color: CarColor) {
        _playerCar.value = _playerCar.value.copy(color = color)
    }

    fun startMovingLeft(moving: Boolean) {
        isPressingLeft = moving
    }

    fun startMovingRight(moving: Boolean) {
        isPressingRight = moving
    }

    fun setCarPositionRelative(x: Float) {
        if (_gameState.value == GameState.PLAYING) {
            // Clamp horizontal range so they don't drive off-screen on the grass completely
            // 0.2 is the left lane edge, 0.8 is right lane edge
            val clampedX = x.coerceIn(0.18f, 0.82f)
            _playerCar.value = _playerCar.value.copy(x = clampedX)
        }
    }

    private fun updateGamePhysics(dt: Float) {
        val currentUi = _uiState.value

        // 1. Horizontal keyboard/arrow movement
        var newX = _playerCar.value.x
        if (isPressingLeft) {
            newX -= baseCarSpeed * dt
        }
        if (isPressingRight) {
            newX += baseCarSpeed * dt
        }
        newX = newX.coerceIn(0.18f, 0.82f) // keep inside road boundaries
        _playerCar.value = _playerCar.value.copy(x = newX)

        // 2. Progresive velocity calculation
        speedTimer += dt
        // Every 3 seconds of dodging, the car speed increases by +5 km/h
        val addedSpeed = (speedTimer / 3.0f).toInt() * 5
        val targetSpeedKmh = (80 + addedSpeed).coerceAtMost(260)

        // Speed of the environment flow
        val currentSpeedMultiplier = targetSpeedKmh / 100f // 0.8f up to 2.6f
        _roadScroll.value = (_roadScroll.value + 1.2f * currentSpeedMultiplier * dt) % 1.0f

        // Distance progresses
        val newDistance = currentUi.distance + (dt * (targetSpeedKmh / 3.6f)).toInt()

        // Continuous scoring over time
        val rawTimeScore = dt * (targetSpeedKmh / 4.0f)
        val newScore = currentUi.score + rawTimeScore.toInt()

        // Decaying red flash & screen shake
        if (_screenShake.value > 0.1f) {
            _screenShake.value = (_screenShake.value - 40f * dt).coerceAtLeast(0f)
        }
        if (_redFlash.value) {
            // Turn off flash after brief moment
            _redFlash.value = _screenShake.value > 5f
        }

        // 3. Timers for powerups and invulnerability
        var shieldTime = currentUi.shieldTimeRemainingSec
        var isShielded = currentUi.isShielded
        if (shieldTime > 0) {
            shieldTime -= dt
            if (shieldTime <= 0) {
                isShielded = false
                shieldTime = 0f
                addFloatingText("ESCUDO AGOTADO!", 0.5f, 0.4f, 0xFFFF0055)
            }
        }

        var invulnTime = currentUi.invulnTimeRemainingSec
        var isInvuln = currentUi.isInvulnerable
        if (invulnTime > 0) {
            invulnTime -= dt
            if (invulnTime <= 0) {
                isInvuln = false
                invulnTime = 0f
            }
        }

        // 4. Update particles
        val updatedParticles = currentUi.particles.mapNotNull { p ->
            val nextLife = p.life - p.decay * dt
            if (nextLife <= 0f) null
            else p.copy(
                x = p.x + p.vx * dt,
                y = p.y + p.vy * dt,
                life = nextLife
            )
        }

        // 5. Update floating texts
        val updatedTexts = currentUi.popTexts.mapNotNull { t ->
            val nextLife = t.life - 1.2f * dt
            if (nextLife <= 0f) null
            else t.copy(
                y = t.y - 0.15f * dt, // floating upwards
                life = nextLife
            )
        }

        // 6. Spawn Obstacles & Collectibles
        spawnTimer += dt
        val spawnInterval = (1.5f - (targetSpeedKmh - 80) / 240f * 0.9f).coerceIn(0.6f, 1.6f)
        var nextObstacles = _obstacles.value.map { obs ->
            // Obstacles move downward relative to player speed.
            // Potholes (POTHOLE) static on road, so move faster. Vehicles move slightly slower.
            val relativeSpeed = if (obs.type == ObstacleType.POTHOLE) {
                1.2f * currentSpeedMultiplier
            } else {
                (1.2f * currentSpeedMultiplier) - (0.4f + obs.speedOffset)
            }
            obs.copy(y = obs.y + relativeSpeed * dt)
        }

        var nextCollectibles = _collectibles.value.map { col ->
            col.copy(y = col.y + (1.2f * currentSpeedMultiplier) * dt)
        }

        if (spawnTimer >= spawnInterval) {
            spawnTimer = 0f
            
            // Decisive lane selection: guaranteed escape path!
            // Lanes indices: 0 (Left), 1 (Center), 2 (Right)
            val availableLanes = mutableListOf(0, 1, 2)
            val countToSpawn = Random.nextInt(1, 3) // spawn 1 or 2 items so at least 1 lane is ALWAYS free

            for (i in 0 until countToSpawn) {
                if (availableLanes.isEmpty()) break
                val selectedLane = availableLanes.removeAt(Random.nextInt(availableLanes.size))
                
                // 80% chance obstacle, 20% chance collectible
                if (Random.nextFloat() < 0.82f) {
                    val isPothole = Random.nextFloat() < 0.35f
                    val laneX = getLaneCenterX(selectedLane)
                    
                    if (isPothole) {
                        // Spawn a Pothole
                        val bache = Obstacle(
                            id = ++obstacleIdCounter,
                            x = laneX + Random.nextFloat() * 0.04f - 0.02f, // slight offset inside the lane
                            y = -0.1f,
                            type = ObstacleType.POTHOLE,
                            speedOffset = 0f,
                            laneNum = selectedLane,
                            width = 0.11f,
                            height = 0.08f
                        )
                        nextObstacles = nextObstacles + bache
                    } else {
                        // Spawn a Vehicle
                        val enemyColors = listOf(0xFF00FF66, 0xFFFFCC00, 0xFFFF33CC, 0xFF00E5FF, 0xFFFFA07A)
                        val enemyNames = listOf("Deportivo", "Taxi Rapido", "Furgoneta", "Compacto", "Trailer")
                        val enemyIndex = Random.nextInt(enemyColors.size)
                        
                        val speedOffset = Random.nextFloat() * 0.25f - 0.1f
                        val enemyWidth = if (enemyIndex == 4) 0.14f else 0.12f // trailer is wider
                        val enemyHeight = if (enemyIndex == 4) 0.20f else 0.15f
                        
                        val enemyCar = Obstacle(
                            id = ++obstacleIdCounter,
                            x = laneX,
                            y = -0.2f,
                            type = ObstacleType.VEHICLE,
                            speedOffset = speedOffset,
                            vehicleColor = enemyColors[enemyIndex],
                            laneNum = selectedLane,
                            width = enemyWidth,
                            height = enemyHeight,
                            name = enemyNames[enemyIndex]
                        )
                        nextObstacles = nextObstacles + enemyCar
                    }
                } else {
                    // Spawn a Collectible
                    val laneX = getLaneCenterX(selectedLane)
                    val rand = Random.nextFloat()
                    val pType = when {
                        rand < 0.65f -> PowerUpType.COIN
                        rand < 0.85f -> PowerUpType.FUEL
                        else -> PowerUpType.SHIELD
                    }
                    
                    val bonusItem = Collectible(
                        id = ++collectibleIdCounter,
                        x = laneX,
                        y = -0.1f,
                        type = pType,
                        laneNum = selectedLane
                    )
                    nextCollectibles = nextCollectibles + bonusItem
                }
            }
        }

        // Clean up out of bounds objects (past y = 1.15f)
        val activeObstaclesBeforeVal = nextObstacles
        nextObstacles = nextObstacles.filter { it.y < 1.15f }
        
        // Reward points for successfully dodged obstacles!
        val dodgedCount = activeObstaclesBeforeVal.size - nextObstacles.size
        val dodgeBonus = dodgedCount * 15
        val bonusScore = if (dodgeBonus > 0) newScore + dodgeBonus else newScore

        nextCollectibles = nextCollectibles.filter { it.y < 1.15f }

        // 7. Process collisions and collecting
        val car = _playerCar.value
        val carLeft = car.x - car.width / 2
        val carRight = car.x + car.width / 2
        // Player height center is styled at 0.82f relative
        val carTop = 0.82f - car.height / 2
        val carBottom = 0.82f + car.height / 2

        var finalScore = bonusScore
        var finalLives = currentUi.lives
        var finalShield = isShielded
        var finalShieldTime = shieldTime
        var finalIsInvuln = isInvuln
        var finalInvulnTime = invulnTime

        val remObstacles = mutableListOf<Obstacle>()
        var collisionHappened = false

        for (obs in nextObstacles) {
            val obsLeft = obs.x - obs.width / 2
            val obsRight = obs.x + obs.width / 2
            val obsTop = obs.y - obs.height / 2
            val obsBottom = obs.y + obs.height / 2

            // Box intersection
            val overlapsX = carLeft < obsRight && carRight > obsLeft
            val overlapsY = carTop < obsBottom && carBottom > obsTop

            if (overlapsX && overlapsY) {
                // Collision!
                if (!finalIsInvuln) {
                    collisionHappened = true
                    if (finalShield) {
                        // Shield blocks the hit!
                        finalShield = false
                        finalShieldTime = 0f
                        finalIsInvuln = true
                        finalInvulnTime = 1.2f // 1.2s instant dynamic immunity
                        _screenShake.value = 14f
                        addFloatingText("ESCUDO ROTO!", car.x, 0.7f, 0xFF00FFCC)
                        triggerSparkBurst(obs.x, obs.y, 0xFF00FFCC, 12)
                    } else {
                        // Lose a life
                        finalLives -= 1
                        _screenShake.value = 26f
                        _redFlash.value = true
                        finalIsInvuln = true
                        finalInvulnTime = 1.8f // 1.8 seconds invincibility after taking damage
                        
                        val obsTypeWord = if (obs.type == ObstacleType.POTHOLE) "¡BACHE!" else "¡CHOQUE!"
                        addFloatingText("$obsTypeWord -1❤️", car.x, 0.65f, 0xFFFF3333)
                        triggerSparkBurst(obs.x, obs.y, 0xFFFF3333, 20)
                    }
                }
                // Don't add to remaining. Clear this obstacle so the player isn't repeatedly hit!
            } else {
                remObstacles.add(obs)
            }
        }

        val remCollectibles = mutableListOf<Collectible>()
        for (col in nextCollectibles) {
            val colLeft = col.x - col.width / 2
            val colRight = col.x + col.width / 2
            val colTop = col.y - col.height / 2
            val colBottom = col.y + col.height / 2

            val overlapsX = carLeft < colRight && carRight > colLeft
            val overlapsY = carTop < colBottom && carBottom > colTop

            if (overlapsX && overlapsY) {
                // Collect!
                when (col.type) {
                    PowerUpType.COIN -> {
                        finalScore += 100
                        addFloatingText("+100 COIN", col.x, col.y - 0.05f, 0xFFFFEE00)
                        triggerSparkBurst(col.x, col.y, 0xFFFFD700, 10)
                    }
                    PowerUpType.FUEL -> {
                        finalScore += 50
                        if (finalLives < 3) {
                            finalLives++
                            addFloatingText("+1❤️ GASOLINA", col.x, col.y - 0.05f, 0xFF00FF66)
                        } else {
                            finalScore += 150 // bonus points if life is full
                            addFloatingText("+200 SUPER GAS", col.x, col.y - 0.05f, 0xFF00FF66)
                        }
                        triggerSparkBurst(col.x, col.y, 0xFF00FF66, 12)
                    }
                    PowerUpType.SHIELD -> {
                        finalShield = true
                        finalShieldTime = 8f  // 8 seconds active protect bubble
                        addFloatingText("¡ESCUDO ACTIVO! 🛡️", col.x, col.y - 0.05f, 0xFF00D2FC)
                        triggerSparkBurst(col.x, col.y, 0xFF00D2FC, 15)
                    }
                }
            } else {
                remCollectibles.add(col)
            }
        }

        _obstacles.value = remObstacles
        _collectibles.value = remCollectibles

        // Game Over condition
        if (finalLives <= 0) {
            finalLives = 0
            _gameState.value = GameState.GAME_OVER
            gameJob?.cancel()
            triggerSparkBurst(car.x, 0.82f, 0xFFFF3300, 40)
            addFloatingText("CRASH!!! GAME OVER", car.x, 0.78f, 0xFFFF1111)
        }

        // Apply visual and stats states back
        _uiState.value = GameUIState(
            score = finalScore,
            distance = newDistance,
            speedKmh = targetSpeedKmh,
            lives = finalLives,
            isShielded = finalShield,
            shieldTimeRemainingSec = finalShieldTime,
            isInvulnerable = finalIsInvuln,
            invulnTimeRemainingSec = finalInvulnTime,
            particles = updatedParticles,
            popTexts = updatedTexts
        )
    }

    private fun getLaneCenterX(laneNum: Int): Float {
        // Road occupies horizontal space. Mapping center positions:
        return when (laneNum) {
            0 -> 0.32f  // Center of Left Lane
            1 -> 0.50f  // Center of Middle Lane
            else -> 0.68f // Center of Right Lane
        }
    }

    private fun triggerSparkBurst(x: Float, y: Float, colorHex: Long, count: Int) {
        val nextParticles = mutableListOf<Particle>()
        for (i in 0 until count) {
            val angle = Random.nextFloat() * 2f * Math.PI.toFloat()
            val speed = 0.15f + Random.nextFloat() * 0.35f
            nextParticles.add(
                Particle(
                    id = ++particleIdCounter,
                    x = x,
                    y = y,
                    vx = Math.cos(angle.toDouble()).toFloat() * speed,
                    vy = Math.sin(angle.toDouble()).toFloat() * speed,
                    color = colorHex,
                    size = 4f + Random.nextFloat() * 6f,
                    life = 1f,
                    decay = 1.0f + Random.nextFloat() * 1.5f // decays in ~0.4s - 1.0s
                )
            )
        }
        val currentParticles = _uiState.value.particles
        _uiState.value = _uiState.value.copy(particles = currentParticles + nextParticles)
    }

    private fun addFloatingText(text: String, x: Float, y: Float, colorHex: Long) {
        val ft = FloatingText(
            id = ++textIdCounter,
            text = text,
            x = x,
            y = y,
            color = colorHex,
            life = 1.0f
        )
        val currentTexts = _uiState.value.popTexts
        _uiState.value = _uiState.value.copy(popTexts = currentTexts + ft)
    }

    fun saveHighScore(nameRaw: String) {
        val trimmedName = nameRaw.trim()
        val finalName = if (trimmedName.isEmpty()) "Jugador" else trimmedName
        val stats = _uiState.value
        val colorNameEs = _playerCar.value.color.nameEs

        viewModelScope.launch {
            val record = HighScore(
                playerName = finalName,
                score = stats.score,
                maxSpeed = stats.speedKmh,
                carColor = colorNameEs
            )
            scoreRepository.insertScore(record)
            _gameState.value = GameState.LEADERBOARD
        }
    }

    fun clearAllLeaderboards() {
        viewModelScope.launch {
            scoreRepository.clearScores()
        }
    }

    fun setMenuState() {
        _gameState.value = GameState.MENU
        gameJob?.cancel()
    }

    fun showLeaderboard() {
        _gameState.value = GameState.LEADERBOARD
        gameJob?.cancel()
    }

    override fun onCleared() {
        super.onCleared()
        gameJob?.cancel()
    }
}
