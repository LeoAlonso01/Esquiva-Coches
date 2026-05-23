package com.example.game

import androidx.compose.animation.*
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.db.HighScore
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.sin

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun MainGameUI(viewModel: GameViewModel) {
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()
    val topScores by viewModel.topScores.collectAsStateWithLifecycle()
    val redFlash by viewModel.redFlash.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1A1C1E)) // Immersive UI dark background
    ) {
        // Red flashing damage overlay
        if (redFlash) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x33FF0000))
            )
        }

        // Screen state swapping
        AnimatedContent(
            targetState = gameState,
            transitionSpec = {
                fadeIn(spring()) with fadeOut(spring())
            },
            label = "ScreenTransition"
        ) { targetState ->
            when (targetState) {
                GameState.MENU -> MainMenuScreen(viewModel, topScores)
                GameState.PLAYING, GameState.PAUSED -> GameplayScreen(viewModel)
                GameState.GAME_OVER -> GameOverScreen(viewModel)
                GameState.LEADERBOARD -> LeaderboardScreen(viewModel, topScores)
            }
        }
    }
}

@Composable
fun MainMenuScreen(viewModel: GameViewModel, topScores: List<HighScore>) {
    val playerCar by viewModel.playerCar.collectAsStateWithLifecycle()
    var isShowingTutorial by remember { mutableStateOf(false) }

    val peakScore = topScores.firstOrNull()?.score ?: 0

    // Immersive background perspective lines in the menu
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                val gridColor = Color(0x1AD1E4FF)
                val strokeWidth = 1.dp.toPx()
                val w = size.width
                val h = size.height
                // Draw decorative vertical guidelines
                val lanesCount = 6
                for (i in 0..lanesCount) {
                    val x = w * (i.toFloat() / lanesCount)
                    drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth)
                }
            }
            .padding(24.dp)
            .navigationBarsPadding()
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(androidx.compose.foundation.rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header styled in accordance with Immersive UI spec
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 16.dp)
            ) {
                Text(
                    text = "AUTOPISTA INTERACTIVA",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 5.sp,
                    color = Color(0xFFD1E4FF),
                    fontFamily = FontFamily.Monospace
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    text = "ESQUIVA COCHES",
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFE2E2E6),
                    textAlign = TextAlign.Center,
                    fontFamily = FontFamily.SansSerif,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // High score badge / level indicators style
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF43474E),
                    border = BorderStroke(1.dp, Color(0xFFD1E4FF).copy(alpha = 0.35f)),
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(Color(0xFFD1E4FF), CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "MÁXIMO RÉCORD: $peakScore PTS",
                            color = Color(0xFFD1E4FF),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            // Interactive Car Color Customizer Bay styled in the Immersive theme
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF2E3133).copy(alpha = 0.5f)),
                border = BorderStroke(1.dp, Color(0xFFD1E4FF).copy(alpha = 0.2f)),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "— CABINA DE CONFIGURACIÓN —",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFC4C7C5),
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 2.sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Simulated 3D Neon Stand Preview using a Canvas!
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .background(Color(0xFF07070F), RoundedCornerShape(12.dp))
                            .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        // Background neon grid stand
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            
                            // Perspective lines
                            val gridColor = Color(playerCar.color.accentHexColor).copy(alpha = 0.12f)
                            for (x in 0..10) {
                                val xPos = w * (x / 10f)
                                drawLine(gridColor, Offset(xPos, h), Offset(w/2, h*0.3f), 1.dp.toPx())
                            }
                            
                            for (y in 0..5) {
                                val yPos = h * (0.3f + 0.7f * (y / 5f))
                                drawLine(gridColor, Offset(0f, yPos), Offset(w, yPos), 1.dp.toPx())
                            }

                            // Glowing circular stand plate
                            val carAccent = Color(playerCar.color.hexColor)
                            drawOval(
                                color = carAccent.copy(alpha = 0.35f),
                                topLeft = Offset(w * 0.3f, h * 0.62f),
                                size = Size(w * 0.4f, h * 0.25f)
                            )
                            drawOval(
                                color = carAccent,
                                topLeft = Offset(w * 0.3f, h * 0.62f),
                                size = Size(w * 0.4f, h * 0.25f),
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }

                        // Preview of the actual custom drawn Player Car!
                        Box(
                            modifier = Modifier
                                .size(50.dp, 80.dp)
                                .offset(y = (-4).dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                // Draw preview car
                                val carCol = Color(playerCar.color.hexColor)
                                val accent = Color(playerCar.color.accentHexColor)
                                val w = size.width
                                val h = size.height

                                // Tires
                                val tireW = w * 0.12f
                                val tireH = h * 0.18f
                                drawRoundRect(Color.Black, Offset(w*0.04f, h*0.1f), Size(tireW, tireH), CornerRadius(2.dp.toPx()))
                                drawRoundRect(Color.Black, Offset(w*0.84f, h*0.1f), Size(tireW, tireH), CornerRadius(2.dp.toPx()))
                                drawRoundRect(Color.Black, Offset(w*0.04f, h*0.72f), Size(tireW, tireH), CornerRadius(2.dp.toPx()))
                                drawRoundRect(Color.Black, Offset(w*0.84f, h*0.72f), Size(tireW, tireH), CornerRadius(2.dp.toPx()))

                                // Main chassis
                                drawRoundRect(carCol, Offset(w*0.15f, h*0.12f), Size(w*0.7f, h*0.76f), CornerRadius(8.dp.toPx()))
                                
                                // Accent body stripes
                                drawRoundRect(accent, Offset(w*0.25f, h*0.25f), Size(w*0.5f, h*0.14f), CornerRadius(3.dp.toPx()))
                                
                                // Windshield glass
                                drawArc(
                                    color = Color(0xFF88CCFF).copy(alpha = 0.85f),
                                    startAngle = 180f,
                                    sweepAngle = 180f,
                                    useCenter = true,
                                    topLeft = Offset(w*0.25f, h*0.42f),
                                    size = Size(w*0.5f, h*0.18f)
                                )

                                // Spoiler
                                drawRect(accent, Offset(w*0.12f, h*0.85f), Size(w*0.76f, h*0.06f))
                                drawRect(Color.Black, Offset(w*0.12f, h*0.87f), Size(w*0.06f, h*0.05f))
                                drawRect(Color.Black, Offset(w*0.82f, h*0.87f), Size(w*0.06f, h*0.05f))

                                // Glowing Headlights pointing up
                                drawCircle(Color.White, radius = 3.dp.toPx(), center = Offset(w * 0.35f, h * 0.16f))
                                drawCircle(Color.White, radius = 3.dp.toPx(), center = Offset(w * 0.65f, h * 0.16f))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = playerCar.color.nameEs,
                        color = Color(playerCar.color.accentHexColor),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.SansSerif
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Color Selector row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CarColor.values().forEach { col ->
                            val isSelected = playerCar.color == col
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 6.dp)
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(col.hexColor))
                                    .border(
                                        width = if (isSelected) 3.dp else 1.dp,
                                        color = if (isSelected) Color.White else Color(0x33FFFFFF),
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        viewModel.setCarColor(col)
                                    }
                            )
                        }
                    }
                }
            }

            // Launch Action Section styled in the Immersive theme
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Main Run Button (Immersive primary styling)
                Button(
                    onClick = { viewModel.startGame() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .testTag("submit_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(playerCar.color.hexColor)
                    ),
                    shape = RoundedCornerShape(32.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Iniciar",
                        tint = if (playerCar.color == CarColor.YELLOW) Color.Black else Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "¡INICIAR CARRERA!",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.SansSerif,
                        color = if (playerCar.color == CarColor.YELLOW) Color.Black else Color.White,
                        letterSpacing = 1.sp
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Leaderboard button (Styled using #43474E)
                    Button(
                        onClick = { viewModel.showLeaderboard() },
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp),
                        shape = RoundedCornerShape(27.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF43474E),
                            contentColor = Color(0xFFE2E2E6)
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = "Récords",
                            tint = Color(0xFFD1E4FF),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Récords",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE2E2E6)
                        )
                    }

                    // How to Play button (Styled using #43474E)
                    Button(
                        onClick = { isShowingTutorial = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp),
                        shape = RoundedCornerShape(27.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF43474E),
                            contentColor = Color(0xFFE2E2E6)
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Help,
                            contentDescription = "Ayuda",
                            tint = Color(0xFFD1E4FF),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Controles",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE2E2E6)
                        )
                    }
                }
            }
        }
    }

    // Interactive Tutorial Dialog
    if (isShowingTutorial) {
        Dialog(onDismissRequest = { isShowingTutorial = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF131422)),
                border = BorderStroke(1.dp, Color(0xFF00FFCC)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "¿CÓMO JUGAR?",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        fontFamily = FontFamily.SansSerif
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(Color(0x1A00FFCC), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.TouchApp, contentDescription = "Deslizar", tint = Color(0xFF00FFCC))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Arrastra el cochecito horizontalmente con el dedo para esquivar obstáculos con control fluido.",
                            color = Color(0xFFDBDBE9),
                            fontSize = 12.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(Color(0x1A00FFCC), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Flechas", tint = Color(0xFF00FFCC))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "También puedes pulsar o mantener los botones de flecha (◀ ▶) en la zona inferior de la pantalla.",
                            color = Color(0xFFDBDBE9),
                            fontSize = 12.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(Color(0x1AFF3333), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Obstáculo", tint = Color(0xFFFF3333))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Evita los autos deportivos y baches (cráteres en el asfalto). Cada colisión daña -1❤️ a tu coche.",
                            color = Color(0xFFDBDBE9),
                            fontSize = 12.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(Color(0x1AFFCC00), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Star, contentDescription = "Premios", tint = Color(0xFFFFCC00))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Recoge Monedas ($) de +100 PTS, Escudos (🛡️) para inmunidad breve e inyectores de Gasolina (⛽) para reparar corazones.",
                            color = Color(0xFFDBDBE9),
                            fontSize = 12.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = { isShowingTutorial = false },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00FFCC)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("¡ENTENDIDO!", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun GameplayScreen(viewModel: GameViewModel) {
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()
    val playerCar by viewModel.playerCar.collectAsStateWithLifecycle()
    val obstacles by viewModel.obstacles.collectAsStateWithLifecycle()
    val collectibles by viewModel.collectibles.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    
    val roadScroll by viewModel.roadScroll.collectAsStateWithLifecycle()
    val screenShake by viewModel.screenShake.collectAsStateWithLifecycle()

    val screenHeightPx = remember { mutableStateOf(1000f) }
    val screenWidthPx = remember { mutableStateOf(1000f) }

    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            // Offset for visual screen shaking on layout level!
            .offset(
                x = if (screenShake > 0f) (sin(System.currentTimeMillis() * 0.1f) * screenShake / 2f).dp else 0.dp,
                y = if (screenShake > 0f) (sin(System.currentTimeMillis() * 0.14f) * screenShake / 2f).dp else 0.dp
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Core game Canvas drawing
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    // Direct Touch horizontal gliding drag gesture support
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val currentCarXRelState = playerCar.x
                        val dxRel = dragAmount.x / size.width
                        viewModel.setCarPositionRelative(currentCarXRelState + dxRel)
                    }
                }
                .pointerInput(Unit) {
                    // Touch tap road lanes to glides horizontally
                    detectTapGestures { offset ->
                        val tapRatio = offset.x / size.width
                        viewModel.setCarPositionRelative(tapRatio)
                    }
                }
        ) {
            val w = size.width
            val h = size.height

            screenWidthPx.value = w
            screenHeightPx.value = h

            // 1. Draw Side Grass Fields
            val roadMarginLeft = w * 0.18f
            val roadMarginRight = w * 0.82f
            val roadWidth = roadMarginRight - roadMarginLeft

            drawRect(
                color = Color(0xFF111315), // Elegant dark immersive sidebar fields
                topLeft = Offset(0f, 0f),
                size = Size(w, h)
            )

            // 2. Draw Main Asphalt Highway
            drawRect(
                color = Color(0xFF2E3133), // Realistic premium highway gray asphalt
                topLeft = Offset(roadMarginLeft, 0f),
                size = Size(roadWidth, h)
            )

            // Side Red-White Zebra Safety Curbs
            val curbWidth = 12.dp.toPx()
            val curbPatternLen = 40.dp.toPx()
            val scrollsOffsetPx = (roadScroll * curbPatternLen)

            var cy = -curbPatternLen
            while (cy < h + curbPatternLen) {
                val currentY = cy + scrollsOffsetPx
                val isRedPattern = (cy / curbPatternLen).toInt() % 2 == 0
                val col = if (isRedPattern) Color(0xFFFF2244) else Color.White

                // Left curb segment
                drawRect(
                    color = col,
                    topLeft = Offset(roadMarginLeft - curbWidth, currentY),
                    size = Size(curbWidth, curbPatternLen)
                )

                // Right curb segment
                drawRect(
                    color = col,
                    topLeft = Offset(roadMarginRight, currentY),
                    size = Size(curbWidth, curbPatternLen)
                )

                cy += curbPatternLen.toInt()
            }

            // 3. Draw Lane Dividers Dotted Lines
            // 2 parallel lines mapping 3 lanes
            val laneOneBound = roadMarginLeft + roadWidth / 3f
            val laneTwoBound = roadMarginLeft + (roadWidth / 3f) * 2f

            val dashWidth = 4.dp.toPx()
            val dashHeight = 35.dp.toPx()
            val dashGap = 55.dp.toPx()
            val fullPatternLen = dashHeight + dashGap
            val dashOffset = roadScroll * fullPatternLen

            var dy = -fullPatternLen
            while (dy < h + fullPatternLen) {
                // Dash on lane left-mid (Immersive yellow dashed lane style)
                drawRect(
                    color = Color(0xCCFACC15), // Yellow 400 with 80% opacity
                    topLeft = Offset(laneOneBound - dashWidth/2f, dy + dashOffset),
                    size = Size(dashWidth, dashHeight)
                )

                // Dash on lane mid-right (Immersive yellow dashed lane style)
                drawRect(
                    color = Color(0xCCFACC15), // Yellow 400 with 10% opacity
                    topLeft = Offset(laneTwoBound - dashWidth/2f, dy + dashOffset),
                    size = Size(dashWidth, dashHeight)
                )

                dy += fullPatternLen.toInt()
            }

            // 4. Draw Obstacles
            for (obs in obstacles) {
                val ox = obs.x * w
                val oy = obs.y * h
                val ow = obs.width * w
                val oh = obs.height * h

                if (obs.type == ObstacleType.POTHOLE) {
                    // Draw Pothole (Bache) – Cracked dark crater
                    drawOval(
                        color = Color(0xFF0F0F16), // Dark hollow cavity
                        topLeft = Offset(ox - ow/2, oy - oh/2),
                        size = Size(ow, oh)
                    )
                    // Cracked outline
                    drawOval(
                        color = Color(0xFFFF5500), // Alert glowing outline
                        topLeft = Offset(ox - ow/2, oy - oh/2),
                        size = Size(ow, oh),
                        style = Stroke(width = 2.dp.toPx())
                    )
                    // Construction warning diagonal hatch hashes inside
                    drawLine(
                        color = Color(0x44FFFF33),
                        start = Offset(ox - ow*0.3f, oy),
                        end = Offset(ox + ow*0.3f, oy),
                        strokeWidth = 3.dp.toPx()
                    )
                } else {
                    // Draw Obstacle Vehicle (Enemy Car)
                    val enemyColor = Color(obs.vehicleColor)
                    
                    // Wheel rims
                    val tw = ow * 0.15f
                    val th = oh * 0.2f
                    drawRoundRect(Color.Black, Offset(ox - ow/2 - tw*0.4f, oy - oh/3), Size(tw, th), CornerRadius(2.dp.toPx()))
                    drawRoundRect(Color.Black, Offset(ox + ow/2 - tw*0.6f, oy - oh/3), Size(tw, th), CornerRadius(2.dp.toPx()))
                    drawRoundRect(Color.Black, Offset(ox - ow/2 - tw*0.4f, oy + oh/4), Size(tw, th), CornerRadius(2.dp.toPx()))
                    drawRoundRect(Color.Black, Offset(ox + ow/2 - tw*0.6f, oy + oh/4), Size(tw, th), CornerRadius(2.dp.toPx()))

                    // Chassis core rectangle
                    drawRoundRect(
                        color = enemyColor,
                        topLeft = Offset(ox - ow/2, oy - oh/2),
                        size = Size(ow, oh),
                        cornerRadius = CornerRadius(6.dp.toPx())
                    )

                    // Windshield pointing downwards
                    drawArc(
                        color = Color(0xCC0D0E15), // Tinted dark glass
                        startAngle = 0f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(ox - ow*0.3f, oy - oh*0.1f),
                        size = Size(ow*0.6f, oh*0.32f)
                    )

                    // Active headlights pointing downward
                    drawCircle(Color(0xFFFFFF99), radius = 3.dp.toPx(), center = Offset(ox - ow * 0.28f, oy + oh * 0.38f))
                    drawCircle(Color(0xFFFFFF99), radius = 3.dp.toPx(), center = Offset(ox + ow * 0.28f, oy + oh * 0.38f))
                }
            }

            // 5. Draw Collectibles
            for (col in collectibles) {
                val cx = col.x * w
                val cy = col.y * h
                val cw = col.width * w
                val ch = col.height * h

                // Add pulsate animation metrics based on current time
                val pulsate = 1.0f + 0.12f * sin(System.currentTimeMillis() * 0.012f).toFloat()
                val radiusPx = (cw / 2f) * pulsate

                when (col.type) {
                    PowerUpType.COIN -> {
                        // Drawing Glowing Gold Coin Token
                        drawCircle(
                            color = Color(0xFFFFAA00),
                            radius = radiusPx + 3.dp.toPx(),
                            center = Offset(cx, cy)
                        )
                        drawCircle(
                            color = Color(0xFFFFDD00),
                            radius = radiusPx,
                            center = Offset(cx, cy)
                        )
                        // Inner metallic ring
                        drawCircle(
                            color = Color(0xFFC78100),
                            radius = radiusPx * 0.6f,
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }
                    PowerUpType.FUEL -> {
                        // Red Jerrycan
                        drawRoundRect(
                            color = Color(0xFF00C853), // Active repair Green
                            topLeft = Offset(cx - cw/2, cy - ch/2),
                            size = Size(cw, ch),
                            cornerRadius = CornerRadius(2.dp.toPx())
                        )
                        // Fuel tag cross line
                        drawLine(
                            color = Color.White,
                            start = Offset(cx - cw/2 + 2.dp.toPx(), cy - ch/2 + 2.dp.toPx()),
                            end = Offset(cx + cw/2 - 2.dp.toPx(), cy + ch/2 - 2.dp.toPx()),
                            strokeWidth = 2.dp.toPx()
                        )
                        drawLine(
                            color = Color.White,
                            start = Offset(cx + cw/2 - 2.dp.toPx(), cy - ch/2 + 2.dp.toPx()),
                            end = Offset(cx - cw/2 + 2.dp.toPx(), cy + ch/2 - 2.dp.toPx()),
                            strokeWidth = 2.dp.toPx()
                        )
                    }
                    PowerUpType.SHIELD -> {
                        // Cyan Shield badge
                        val shieldColor = Color(0xFF00E5FF)
                        drawOval(
                            color = shieldColor.copy(alpha = 0.25f),
                            topLeft = Offset(cx - cw/2, cy - ch/2),
                            size = Size(cw, ch)
                        )
                        drawOval(
                            color = shieldColor,
                            topLeft = Offset(cx - cw/2, cy - ch/2),
                            size = Size(cw, ch),
                            style = Stroke(width = 2.dp.toPx())
                        )
                        // Center dot
                        drawCircle(shieldColor, radius = 3.dp.toPx(), center = Offset(cx, cy))
                    }
                }
            }

            // 6. Draw Player Car inside safe boundaries
            val px = playerCar.x * w
            val py = 0.82f * h // styled position near the bottom
            val pw = playerCar.width * w
            val ph = playerCar.height * h

            // Blink drawing if invulnerable
            val isBlinkOn = if (uiState.isInvulnerable) {
                System.currentTimeMillis() % 250 > 125
            } else {
                true
            }

            if (isBlinkOn) {
                val carCol = Color(playerCar.color.hexColor)
                val accent = Color(playerCar.color.accentHexColor)

                // Tires
                val tireW = pw * 0.12f
                val tireH = ph * 0.18f
                drawRoundRect(Color.Black, Offset(px - pw/2 - tireW*0.1f, py - ph/3), Size(tireW, tireH), CornerRadius(2.dp.toPx()))
                drawRoundRect(Color.Black, Offset(px + pw/2 - tireW*0.9f, py - ph/3), Size(tireW, tireH), CornerRadius(2.dp.toPx()))
                drawRoundRect(Color.Black, Offset(px - pw/2 - tireW*0.1f, py + ph/4), Size(tireW, tireH), CornerRadius(2.dp.toPx()))
                drawRoundRect(Color.Black, Offset(px + pw/2 - tireW*0.9f, py + ph/4), Size(tireW, tireH), CornerRadius(2.dp.toPx()))

                // Main sports chassis
                drawRoundRect(
                    color = carCol,
                    topLeft = Offset(px - pw/2, py - ph/2),
                    size = Size(pw, ph),
                    cornerRadius = CornerRadius(8.dp.toPx())
                )

                // Sports line detailing
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(px - pw*0.3f, py - ph*0.25f),
                    size = Size(pw*0.6f, ph*0.14f),
                    cornerRadius = CornerRadius(3.dp.toPx())
                )

                // Windshield pointing up
                drawArc(
                    color = Color(0xBB88CCFF),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(px - pw*0.25f, py - ph*0.08f),
                    size = Size(pw*0.5f, ph*0.22f)
                )

                // Dynamic glowing yellow back exhaust tail sparks
                drawRect(accent, Offset(px - pw * 0.38f, py + ph * 0.43f), Size(pw * 0.76f, ph * 0.06f))
                
                // Active rear red break lights
                drawCircle(Color.Red, radius = 3.dp.toPx(), center = Offset(px - pw * 0.32f, py + ph * 0.38f))
                drawCircle(Color.Red, radius = 3.dp.toPx(), center = Offset(px + pw * 0.32f, py + ph * 0.38f))

                // 7. Active Bubble Shield outline!
                if (uiState.isShielded) {
                    val shieldGazeHz = 1.0f + 0.08f * sin(System.currentTimeMillis() * 0.015f).toFloat()
                    val bubbleRadius = (ph * 0.72f) * shieldGazeHz
                    drawCircle(
                        color = Color(0x3300E5FF),
                        radius = bubbleRadius,
                        center = Offset(px, py)
                    )
                    drawCircle(
                        color = Color(0xFF00E5FF),
                        radius = bubbleRadius,
                        center = Offset(px, py),
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                }
            }

            // 8. Draw visual particle bursts
            for (p in uiState.particles) {
                drawCircle(
                    color = Color(p.color).copy(alpha = p.life),
                    radius = p.size.dp.toPx(),
                    center = Offset(p.x * w, p.y * h)
                )
            }
        }

        // 9. Overlay dynamic floating text cues
        for (txt in uiState.popTexts) {
            Box(
                modifier = Modifier
                    .offset(
                        x = (txt.x * 100).coerceIn(0f, 90f).toInt().dp * 3, // adapt to screen space spacing approx safely
                        y = (txt.y * 100).coerceIn(10f, 90f).toInt().dp * 8
                    )
            ) {
                Text(
                    text = txt.text,
                    color = Color(txt.color).copy(alpha = txt.life),
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.background(Color(0xE60F101A), RoundedCornerShape(4.dp)).padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }

        // 10. Floating Interactive Speed / Score / Health Dashboard HUD (Immersive style)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Score meter styled per specifications
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xF21A1C1E), // Immersive backing
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                        Text(
                            text = "SCORE",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFC4C7C5),
                            letterSpacing = 1.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "%06d".format(uiState.score),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFFD1E4FF),
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Speed / Velocity telemetry HUD styled per specifications
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xF21A1C1E),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = "Velocidad",
                            tint = Color(0xFFD1E4FF),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "VELOCIDAD",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFC4C7C5),
                                letterSpacing = 1.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "${uiState.speedKmh} km/h",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFFD1E4FF),
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                // Pause controller button (Circle shaped matching custom theme guidelines)
                IconButton(
                    onClick = { viewModel.pauseGame() },
                    modifier = Modifier
                        .size(48.dp)
                        .background(Color(0xF21A1C1E), CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.15f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Pause,
                        contentDescription = "Pausar",
                        tint = Color(0xFFE2E2E6)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Sub Status Row: Shield Gauge and Health Hearts
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Shield timeline indicator
                if (uiState.isShielded) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0x2600E5FF),
                        border = BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = "Escudo",
                                tint = Color(0xFF00E5FF),
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "SHIELD: %.1fs".format(uiState.shieldTimeRemainingSec),
                                color = Color(0xFF00E5FF),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                // Health hearts tracking styled consistently in the Immersive theme
                Row(
                    modifier = Modifier
                        .background(Color(0xF21A1C1E), RoundedCornerShape(20.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (i in 1..3) {
                        val isAlive = i <= uiState.lives
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = "Vida $i",
                            tint = if (isAlive) Color(0xFFBA1A1A) else Color(0xFF43474E),
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .size(16.dp)
                        )
                    }
                }
            }
        }

        // 11. Large semi-transparent HUD Steering Buttons Overlay (Left & Right arrows) (Active zone) - Immersive style
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(115.dp)
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp, start = 16.dp, end = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left arrow zone (Styled like active:bg-[#D1E4FF] / default bg-[#43474E] / rounded-3xl)
                Box(
                    modifier = Modifier
                        .size(115.dp, 84.dp)
                        .clip(RoundedCornerShape(32.dp))
                        .background(Color(0xE643474E))
                        .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(32.dp))
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    viewModel.startMovingLeft(true)
                                    tryAwaitRelease()
                                    viewModel.startMovingLeft(false)
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBackIos,
                        contentDescription = "Girar Izquierda",
                        tint = Color(0xFFD1E4FF),
                        modifier = Modifier
                            .offset(x = 4.dp)
                            .size(32.dp)
                    )
                }

                // Tiny touch advice center panel
                Text(
                    text = "◀ HORIZONTAL DESIGN ▶",
                    color = Color(0xFFC4C7C5).copy(alpha = 0.4f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.sp
                )

                // Right arrow zone (Styled like active:bg-[#D1E4FF] / default bg-[#43474E] / rounded-3xl)
                Box(
                    modifier = Modifier
                        .size(115.dp, 84.dp)
                        .clip(RoundedCornerShape(32.dp))
                        .background(Color(0xE643474E))
                        .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(32.dp))
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    viewModel.startMovingRight(true)
                                    tryAwaitRelease()
                                    viewModel.startMovingRight(false)
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowForwardIos,
                        contentDescription = "Girar Derecha",
                        tint = Color(0xFFD1E4FF),
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }

        // Pause HUD overlay backdrop
        if (gameState == GameState.PAUSED) {
            Dialog(onDismissRequest = { viewModel.resumeGame() }) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF131422)),
                    border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "JUEGO EN PAUSA",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 2.sp
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        // Resume button
                        Button(
                            onClick = { viewModel.resumeGame() },
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00FFCC)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Reanudar", tint = Color.Black)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("REANUDAR CARRERA", color = Color.Black, fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Quit button
                        OutlinedButton(
                            onClick = { viewModel.setMenuState() },
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            border = BorderStroke(1.dp, Color(0x22FFFFFF))
                        ) {
                            Text("SALIR AL MENÚ", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GameOverScreen(viewModel: GameViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playerCar by viewModel.playerCar.collectAsStateWithLifecycle()
    var pilotName by remember { mutableStateOf("") }
    var scoreSaved by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .navigationBarsPadding()
            .statusBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())
        ) {
            // Big crash warning heading in Immersive Red (#BA1A1A)
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .background(Color(0xFFBA1A1A).copy(alpha = 0.15f), CircleShape)
                    .border(2.dp, Color(0xFFBA1A1A), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.MinorCrash,
                    contentDescription = "Colision",
                    tint = Color(0xFFBA1A1A),
                    modifier = Modifier.size(36.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "¡FIN DE LA CARRERA!",
                color = Color(0xFFE2E2E6),
                fontSize = 26.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                fontFamily = FontFamily.SansSerif
            )

            Text(
                text = "Colisión registrada en la autopista",
                color = Color(0xFFC4C7C5),
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Score details card styled with Immersive dark styling
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF2E3133).copy(alpha = 0.5f)),
                border = BorderStroke(1.dp, Color(0xFFD1E4FF).copy(alpha = 0.15f)),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "PUNTUACIÓN OBTENIDA",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFC4C7C5),
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "${uiState.score} PTS",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFD1E4FF),
                        fontFamily = FontFamily.Monospace
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Distancia", fontSize = 11.sp, color = Color(0xFFC4C7C5))
                            Text("${uiState.distance} m", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Vel. Máxima", fontSize = 11.sp, color = Color(0xFFC4C7C5))
                            Text("${uiState.speedKmh} km/h", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Coche", fontSize = 11.sp, color = Color(0xFFC4C7C5))
                            Text(playerCar.color.nameEs, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(playerCar.color.accentHexColor))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // High Score input card styled consistently
            if (!scoreSaved) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF111315)),
                    border = BorderStroke(1.dp, Color(playerCar.color.hexColor).copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "REGISTRAR EN TABLA DE RÉCORDS",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFD1E4FF),
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.sp
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Pilot Name Field with rounded styling
                        OutlinedTextField(
                            value = pilotName,
                            onValueChange = { if (it.length <= 15) pilotName = it },
                            placeholder = { Text("Escribe tu nombre...", color = Color(0xFFC4C7C5).copy(alpha = 0.6f)) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedContainerColor = Color(0xFF1A1C1E),
                                unfocusedContainerColor = Color(0xFF1A1C1E),
                                focusedBorderColor = Color(playerCar.color.hexColor),
                                unfocusedBorderColor = Color.White.copy(alpha = 0.15f)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                viewModel.saveHighScore(pilotName)
                                scoreSaved = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(playerCar.color.hexColor)),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Save,
                                contentDescription = "Guardar",
                                tint = if (playerCar.color == CarColor.YELLOW) Color.Black else Color.White
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "GUARDAR REGISTRO",
                                fontWeight = FontWeight.Bold,
                                color = if (playerCar.color == CarColor.YELLOW) Color.Black else Color.White
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = "¡Récord guardado exitosamente!",
                    color = Color(0xFFD1E4FF),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Navigation choices styled consistently
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Play Again
                Button(
                    onClick = { viewModel.startGame() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBA1A1A)),
                    shape = RoundedCornerShape(25.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Default.Replay, contentDescription = "Reiniciar", tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("VOLVER A JUGAR", color = Color.White, fontWeight = FontWeight.Black)
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Back to menu
                Button(
                    onClick = { viewModel.setMenuState() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(25.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF43474E),
                        contentColor = Color(0xFFE2E2E6)
                    )
                ) {
                    Text("VOLVER AL MENÚ", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun LeaderboardScreen(viewModel: GameViewModel, topScores: List<HighScore>) {
    var isShowingClearConfirm by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.setMenuState() },
                    modifier = Modifier
                        .size(40.dp)
                        .background(Color(0x1AFFFFFF), CircleShape)
                ) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Atrás", tint = Color.White)
                }

                Text(
                    text = "TABLA DE RÉCORDS 🏆",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    fontFamily = FontFamily.SansSerif
                )

                IconButton(
                    onClick = { isShowingClearConfirm = true },
                    modifier = Modifier
                        .size(40.dp)
                        .background(Color(0x1AFF3333), CircleShape)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Borrar Todo", tint = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // High scores table
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0x331E1E2E)),
                border = BorderStroke(1.dp, Color(0x1AFFFFFF)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (topScores.isEmpty()) {
                    // Empty state layout!
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.DirectionsCar,
                            contentDescription = "No hay records",
                            tint = Color.Gray,
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "¡AÚN NO HAY RÉCORDS!",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.LightGray
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Acelera en la autopista y sé el primero en guardar un récord.",
                            fontSize = 12.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Header block
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF131422))
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("PILOTO", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray, modifier = Modifier.weight(2f))
                            Text("COCHE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray, modifier = Modifier.weight(1.5f), textAlign = TextAlign.Center)
                            Text("MÁX VEL", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray, modifier = Modifier.weight(1.5f), textAlign = TextAlign.Center)
                            Text("PUNTOS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray, modifier = Modifier.weight(1.5f), textAlign = TextAlign.End)
                        }

                        // Scorers rows
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            itemsIndexed(topScores) { index, item ->
                                val position = index + 1
                                val rankColor = when (position) {
                                    1 -> Color(0xFFFFCC00) // Gold
                                    2 -> Color(0xFFCCCCCC) // Silver
                                    3 -> Color(0xFFCD7F32) // Bronze
                                    else -> Color.White
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Player + Rank info
                                    Row(
                                        modifier = Modifier.weight(2f),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "#$position",
                                            fontWeight = FontWeight.Black,
                                            fontSize = 14.sp,
                                            color = rankColor,
                                            modifier = Modifier.width(32.dp)
                                        )
                                        Text(
                                            text = item.playerName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = Color.White
                                        )
                                    }

                                    // Car Color info
                                    Text(
                                        text = item.carColor,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.LightGray,
                                        modifier = Modifier.weight(1.5f),
                                        textAlign = TextAlign.Center
                                    )

                                    // Max Velocity reached
                                    Text(
                                        text = "${item.maxSpeed} km/h",
                                        fontSize = 12.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF00FFCC),
                                        modifier = Modifier.weight(1.5f),
                                        textAlign = TextAlign.Center
                                    )

                                    // Final Score Points
                                    Text(
                                        text = "${item.score}",
                                        fontSize = 14.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Black,
                                        color = Color(0xFFFFCC00),
                                        modifier = Modifier.weight(1.5f),
                                        textAlign = TextAlign.End
                                    )
                                }
                                Divider(color = Color(0x0FFFFFFF))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Back button
            Button(
                onClick = { viewModel.setMenuState() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00FFCC)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("REGRESAR AL MENÚ", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        }
    }

    // Confirmation delete Dialog box
    if (isShowingClearConfirm) {
        Dialog(onDismissRequest = { isShowingClearConfirm = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1212)),
                border = BorderStroke(1.dp, Color(0xFFFF3333)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.Warning, contentDescription = "Peligro", tint = Color(0xFFFF3333), modifier = Modifier.size(36.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "¿BORRAR TODOS LOS RÉCORDS?",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Esta acción eliminará de forma irreversible todas las marcas de la base de datos.",
                        color = Color.Gray,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { isShowingClearConfirm = false },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            border = BorderStroke(1.dp, Color(0x33FFFFFF))
                        ) {
                            Text("Cancelar")
                        }

                        Button(
                            onClick = {
                                viewModel.clearAllLeaderboards()
                                isShowingClearConfirm = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF3333)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("BORRAR", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
