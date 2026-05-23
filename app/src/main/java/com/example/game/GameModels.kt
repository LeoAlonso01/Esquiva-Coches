package com.example.game

enum class GameState {
    MENU,
    PLAYING,
    PAUSED,
    GAME_OVER,
    LEADERBOARD
}

enum class CarColor(val nameEs: String, val hexColor: Long, val accentHexColor: Long) {
    RED("Rojo Imersivo", 0xFFBA1A1A, 0xFFFF7777),
    BLUE("Azul Neon", 0xFF00D2FC, 0xFF00FFFF),
    YELLOW("Amarillo Rayo", 0xFFFFEE00, 0xFFFFFF88),
    CYAN("Cian Laser", 0xFF00FFCC, 0xFFE0FFFF),
    PURPLE("Purpura Metalico", 0xFF9E00FF, 0xFFFF00F0)
}

enum class ObstacleType {
    VEHICLE,
    POTHOLE
}

enum class PowerUpType {
    COIN,
    SHIELD,
    FUEL
}

data class PlayerCar(
    val x: Float = 0.5f, // 0.0 (left edge of road) to 1.0 (right edge)
    val color: CarColor = CarColor.RED,
    val width: Float = 0.12f,
    val height: Float = 0.16f
)

data class Obstacle(
    val id: Long,
    val x: Float,
    val y: Float, // -0.2 (above) to 1.2 (past bottom)
    val type: ObstacleType,
    val speedOffset: Float, // how fast moves relative to general flow
    val vehicleColor: Long = 0xFFCCCCCC, // color of enemy car
    val laneNum: Int,
    val width: Float = 0.13f,
    val height: Float = 0.15f,
    val name: String = "Seda"
)

data class Collectible(
    val id: Long,
    val x: Float,
    val y: Float,
    val type: PowerUpType,
    val width: Float = 0.08f,
    val height: Float = 0.08f,
    val laneNum: Int
)

data class GameUIState(
    val score: Int = 0,
    val distance: Int = 0, // meters
    val speedKmh: Int = 80,
    val lives: Int = 3,
    val isShielded: Boolean = false,
    val shieldTimeRemainingSec: Float = 0f,
    val isInvulnerable: Boolean = false,
    val invulnTimeRemainingSec: Float = 0f,
    val particles: List<Particle> = emptyList(),
    val popTexts: List<FloatingText> = emptyList()
)

data class Particle(
    val id: Long,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val color: Long,
    val size: Float,
    val life: Float, // 1f to 0f
    val decay: Float
)

data class FloatingText(
    val id: Long,
    val text: String,
    val x: Float,
    val y: Float,
    val color: Long,
    val life: Float // 1f to 0f
)
