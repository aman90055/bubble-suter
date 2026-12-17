package com.example.ui.screens

import android.graphics.PointF
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.*
import com.example.ui.components.PowerUpSelect
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GamePlayScreen(
    gameEngine: GameEngine,
    equippedThemeId: String,
    bombCount: Int,
    fireCount: Int,
    lightningCount: Int,
    rainbowCount: Int,
    freezeCount: Int,
    colorSwapCount: Int,
    highScore: Int,
    isGameOver: Boolean,
    isGameSuccess: Boolean,
    starsEarned: Int,
    completedCoins: Int,
    onBackClick: () -> Unit,
    onUsePowerUp: (PowerUpType) -> Boolean,
    onNextLevelClick: () -> Unit,
    onRetryClick: () -> Unit,
    onWatchAdClick: () -> Unit
) {
    var canvasSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }

    val context = androidx.compose.ui.platform.LocalContext.current
    val sharedPrefs = remember { context.getSharedPreferences("bubble_shooter_prefs", android.content.Context.MODE_PRIVATE) }
    var showTutorial by remember {
        mutableStateOf(!sharedPrefs.getBoolean("has_seen_tutorial", false))
    }
    var showInGameSettings by remember { mutableStateOf(false) }

    val isPaused = remember { mutableStateOf(false) }
    var autoLoadTimer by remember(isGameSuccess) { mutableStateOf(4000L) }
    val viewModel: com.example.ui.GameViewModel = androidx.lifecycle.viewmodel.compose.viewModel()

    // Automatic transition level loading countdown
    LaunchedEffect(isGameSuccess) {
        if (isGameSuccess) {
            autoLoadTimer = 4000L
            while (autoLoadTimer > 0) {
                delay(100)
                autoLoadTimer -= 100
            }
            onNextLevelClick()
        }
    }

    // Automatically mute audio tracks when paused, restore previous state on resume
    LaunchedEffect(isPaused.value) {
        AudioManager.isMuted = isPaused.value
    }

    // Real-time achievement triggers loop
    var lastRecordedPops by remember { mutableStateOf(0) }
    LaunchedEffect(gameEngine.bubblesPoppedInSession.value) {
        val currentPops = gameEngine.bubblesPoppedInSession.value
        val diff = currentPops - lastRecordedPops
        if (diff > 0) {
            viewModel.triggerAchievementProgress("ach_pop_100", diff)
            viewModel.triggerAchievementProgress("ach_pop_500", diff)
            viewModel.triggerAchievementProgress("ach_pop_1000", diff)
            lastRecordedPops = currentPops
        }
    }

    LaunchedEffect(gameEngine.comboCount.value) {
        val combo = gameEngine.comboCount.value
        if (combo >= 5) {
            viewModel.triggerAchievementProgress("ach_combo_5", 1)
        }
    }

    // Safely restore sound features when navigating away from this play screen
    DisposableEffect(Unit) {
        onDispose {
            AudioManager.isMuted = false
        }
    }

    // Auto-save the active gameplay board state and scores every 3 seconds to Local Storage SharedPreferences
    LaunchedEffect(gameEngine, isGameOver, isGameSuccess, isPaused.value) {
        if (!isGameOver && !isGameSuccess && !isPaused.value) {
            while (true) {
                delay(3000)
                viewModel.saveCurrentGameState()
            }
        }
    }

    // 60FPS Game Tick loop
    LaunchedEffect(gameEngine, isPaused.value) {
        while (true) {
            // Only update logic if states are active and game is NOT paused
            if (!isGameOver && !isGameSuccess && !isPaused.value) {
                gameEngine.update()
            }
            delay(16) // tick every ~16ms
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "LaserGlowTransition")

    // Wave animation for the laser pointer dash movement
    val dashPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "LaserDashPhase"
    )

    // Pulsing alpha for warning line / danger glows
    val dangerPulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "DangerPulse"
    )

    // Minor loading indicator rotation or target bubble size pulsator
    val targetPulseScale by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "TargetPulse"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        val levelTitle = if (gameEngine.requiredScore == Int.MAX_VALUE) {
                            "ENDLESS CHASE"
                        } else {
                            "CAMPAIGN LEVEL"
                        }
                        Text(
                            text = levelTitle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color.White
                        )
                        Text(
                            text = "Target Score: ${if (gameEngine.requiredScore == Int.MAX_VALUE) "∞" else gameEngine.requiredScore}",
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showInGameSettings = true },
                        modifier = Modifier.testTag("ingame_settings_button")
                    ) {
                        Text(
                            text = "⚙️",
                            fontSize = 18.sp
                        )
                    }
                    IconButton(
                        onClick = {
                            isPaused.value = !isPaused.value
                            if (isPaused.value) {
                                viewModel.saveCurrentGameState() // Auto-save game board state on pausing!
                            }
                        }
                    ) {
                        Text(
                            text = if (isPaused.value) "▶" else "⏸",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onRetryClick) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "Retry", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF0F0E17)
                )
            )
        },
        containerColor = Color.Transparent,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0F0E17),
                        Color(0xFF13111C),
                        Color(0xFF1E152E)
                    )
                )
            )
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top HUD: Score & Ammo
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Score & High-score info row
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            val animatedScore by androidx.compose.animation.core.animateIntAsState(
                                targetValue = gameEngine.currentScore.value,
                                animationSpec = androidx.compose.animation.core.tween(durationMillis = 300)
                            )
                            Text("SCORE", fontSize = 10.sp, color = Color.White.copy(alpha = 0.6f))
                            Text(
                                text = animatedScore.toString(),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF56CCF2)
                            )
                        }
                        Column {
                            val maxScore = maxOf(highScore, gameEngine.currentScore.value)
                            val animatedBest by androidx.compose.animation.core.animateIntAsState(
                                targetValue = maxScore,
                                animationSpec = androidx.compose.animation.core.tween(durationMillis = 300)
                            )
                            Text("🏆 BEST", fontSize = 10.sp, color = Color.White.copy(alpha = 0.6f))
                            Text(
                                text = animatedBest.toString(),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFFFFCC00)
                            )
                        }
                    }

                    // Ammo
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🔴 PROJ LEFT: ",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = gameEngine.remainingBalls.value.toString(),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFFF2C94C)
                        )
                    }
                }

                // Dynamic Ceiling Descent Progress Indicator
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 1.dp)
                ) {
                    val descentProgress = gameEngine.descentProgressFraction.value
                    val isFrozen = gameEngine.activeFreezeTurns.value > 0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "⚡ ROOF DESCENT SPEED: LEVEL ${gameEngine.levelId}",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isFrozen) Color(0xFF56CCF2) else if (descentProgress < 0.3f) Color(0xFFFF5555) else Color(0xFFFFCC00)
                        )
                        Text(
                            text = if (isFrozen) "❄️ FROZEN (${gameEngine.activeFreezeTurns.value} SHOTS)" else "DROPS IN ${(descentProgress * (gameEngine.maxDescentCooldownMillis / 1000f)).toInt()}s",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isFrozen) Color(0xFF56CCF2) else Color.White
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    LinearProgressIndicator(
                        progress = { descentProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = if (isFrozen) Color(0xFF56CCF2) else if (descentProgress < 0.3f) Color(0xFFFF5555) else Color(0xFFFFCC00),
                        trackColor = Color.White.copy(alpha = 0.12f)
                    )
                }

                // Smooth Real-Time Level Progress & Score Tracker HUD
                val trackerProgress = if (gameEngine.requiredScore > 0 && gameEngine.requiredScore != Int.MAX_VALUE) {
                    (gameEngine.currentScore.value.toFloat() / gameEngine.requiredScore.toFloat()).coerceIn(0f, 1f)
                } else {
                    0.0f
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (gameEngine.requiredScore == Int.MAX_VALUE) "✨ ENDLESS MILESTONE" else "🎯 TARGET PROGRESS",
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                            Text(
                                text = if (gameEngine.requiredScore == Int.MAX_VALUE) {
                                    "${gameEngine.currentScore.value} pts"
                                } else {
                                    "${(trackerProgress * 100).toInt()}% (${gameEngine.currentScore.value}/${gameEngine.requiredScore})"
                                },
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp,
                                color = Color(0xFF56CCF2)
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        LinearProgressIndicator(
                            progress = { if (gameEngine.requiredScore == Int.MAX_VALUE) 0.5f else trackerProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape),
                            color = if (trackerProgress >= 1.0f) Color(0xFF27AE60) else Color(0xFF56CCF2),
                            trackColor = Color.White.copy(alpha = 0.15f)
                        )
                    }

                    if (gameEngine.comboCount.value > 0) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFE2B93B).copy(alpha = 0.18f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "COMBO",
                                fontSize = 7.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF2C94C)
                            )
                            Text(
                                text = "x${gameEngine.comboCount.value}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFFF2C94C)
                            )
                        }
                    }

                    if (gameEngine.rapidComboMultiplier.value > 1) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFEB5757).copy(alpha = 0.22f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "RAPID",
                                fontSize = 7.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFF8E8E)
                            )
                            Text(
                                text = "x${gameEngine.rapidComboMultiplier.value}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFFFF8E8E)
                            )
                        }
                    }
                }

                // Main Game Board Canvas Card
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF08060F)),
                    border = CardDefaults.outlinedCardBorder()
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        val shakeAmt = gameEngine.shakeIntensity.value
                        val shakeX = if (shakeAmt > 0f) {
                            (kotlin.random.Random.nextFloat() * 2f - 1f) * shakeAmt
                        } else 0f
                        val shakeY = if (shakeAmt > 0f) {
                            (kotlin.random.Random.nextFloat() * 2f - 1f) * shakeAmt
                        } else 0f

                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .offset(x = shakeX.dp, y = shakeY.dp)
                                .testTag("game_board_canvas")
                                .onSizeChanged { canvasSize = it }
                                .pointerInput(gameEngine, isPaused.value) {
                                    if (isPaused.value) return@pointerInput
                                    awaitEachGesture {
                                        val down = awaitFirstDown()
                                        if (!gameEngine.isBallFlying.value && gameEngine.remainingBalls.value > 0) {
                                            gameEngine.isDraggingToAim.value = true
                                            val x = if (canvasSize.width > 0) {
                                                down.position.x * (GameEngine.BOARD_WIDTH / canvasSize.width)
                                            } else down.position.x
                                            val y = if (canvasSize.height > 0) {
                                                down.position.y * (GameEngine.BOARD_HEIGHT / canvasSize.height)
                                            } else down.position.y
                                            gameEngine.setAimTarget(x, y)
                                        }

                                        var dragSuccess = false
                                        drag(down.id) { change ->
                                            dragSuccess = true
                                            val x = if (canvasSize.width > 0) {
                                                change.position.x * (GameEngine.BOARD_WIDTH / canvasSize.width)
                                            } else change.position.x
                                            val y = if (canvasSize.height > 0) {
                                                change.position.y * (GameEngine.BOARD_HEIGHT / canvasSize.height)
                                            } else change.position.y
                                            gameEngine.setAimTarget(x, y)
                                            change.consume()
                                        }

                                        // Release to Fire!
                                        gameEngine.isDraggingToAim.value = false
                                        if (!gameEngine.isBallFlying.value && gameEngine.remainingBalls.value > 0) {
                                            gameEngine.fireBubble()
                                            viewModel.saveCurrentGameState() // Auto-save after a physical aim-release shot!
                                        }
                                    }
                                }
                        ) {
                            val canvasW = size.width
                            val canvasH = size.height

                            // Scale factors to fit BOARD_WIDTH/BOARD_HEIGHT to actual Canvas sizes securely
                            val scaleX = canvasW / GameEngine.BOARD_WIDTH
                            val scaleY = canvasH / GameEngine.BOARD_HEIGHT
                            val radius = GameEngine.BUBBLE_RADIUS * scaleX

                            // Draw Theme Background Aesthetics (with dynamic layered parallax parameters)
                            drawThemeBackgroundAesthetic(
                                themeId = equippedThemeId,
                                w = canvasW,
                                h = canvasH,
                                aimAngle = gameEngine.aimAngle.value,
                                timePhase = dashPhase
                            )

                            // 1. Draw High-Fidelity Futuristic Laser Warning Boundary Line (Limit Deadline)
                            val limitRowNear = gameEngine.grid.values.any { 
                                (it.color != null || it.powerUp != null) && it.row >= 8 
                            }
                            val dangerY = (9 * GameEngine.ROW_HEIGHT + GameEngine.BUBBLE_RADIUS + 15f) * scaleY
                            val glowColor = if (limitRowNear) Color(0xFFFF2222) else Color(0xFFFF5555)
                            val glowLineAlpha = if (limitRowNear) dangerPulseAlpha else 0.45f

                            // Glowing bar shadow depth
                            drawRect(
                                color = glowColor.copy(alpha = glowLineAlpha * 0.12f),
                                topLeft = Offset(0f, dangerY - 10f * scaleY),
                                size = androidx.compose.ui.geometry.Size(canvasW, 20f * scaleY)
                            )

                            // Animated pulsing laser boundary line
                            drawLine(
                                color = glowColor.copy(alpha = glowLineAlpha),
                                start = Offset(0f, dangerY),
                                end = Offset(canvasW, dangerY),
                                strokeWidth = if (limitRowNear) 6f else 3.5f,
                                pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                                    floatArrayOf(25f, 15f),
                                    if (limitRowNear) -dashPhase * 1.5f else -dashPhase * 0.5f
                                )
                            )

                            // Decorative limit label text drawn on the canvas
                            val warningTextPaint = android.graphics.Paint().apply {
                                textSize = 11f * scaleX
                                color = if (limitRowNear) android.graphics.Color.parseColor("#FF2222") else android.graphics.Color.parseColor("#FF5555")
                                textAlign = android.graphics.Paint.Align.RIGHT
                                typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                                alpha = (glowLineAlpha * 255f).toInt().coerceIn(0, 255)
                            }
                            drawContext.canvas.nativeCanvas.drawText(
                                "LIMIT DEADLINE",
                                canvasW - 16f * scaleX,
                                dangerY - 6f,
                                warningTextPaint
                            )

                            // 2. Draw Bubbles Grid
                            for (cell in gameEngine.grid.values) {
                                if (cell.color != null || cell.powerUp != null) {
                                    val cellCenter = gameEngine.getCellCenter(cell.row, cell.col)
                                    val cx = cellCenter.x * scaleX
                                    val cy = cellCenter.y * scaleY

                                    if (cell.isFalling) {
                                        val fallX = cell.fallX * scaleX
                                        val fallY = cell.fallY * scaleY
                                        drawSingleBubbleCell(
                                            themeId = equippedThemeId,
                                            color = cell.color,
                                            powerUp = cell.powerUp,
                                            cx = fallX,
                                            cy = fallY,
                                            r = radius,
                                            alpha = (1.0f - (cell.fallY / (GameEngine.BOARD_HEIGHT + 35f))).coerceIn(0f, 1f),
                                            z = cell.z,
                                            rotationAngle = cell.rotationAngle
                                        )
                                    } else if (cell.isPopping) {
                                        drawSingleBubbleCell(
                                            themeId = equippedThemeId,
                                            color = cell.color,
                                            powerUp = cell.powerUp,
                                            cx = cx,
                                            cy = cy,
                                            r = radius,
                                            alpha = cell.popScale.coerceIn(0f, 1f),
                                            z = cell.z,
                                            rotationAngle = cell.rotationAngle
                                        )
                                    } else {
                                        drawSingleBubbleCell(
                                            themeId = equippedThemeId,
                                            color = cell.color,
                                            powerUp = cell.powerUp,
                                            cx = cx,
                                            cy = cy,
                                            r = radius,
                                            alpha = 1.0f,
                                            z = cell.z,
                                            rotationAngle = cell.rotationAngle
                                        )
                                    }
                                }
                            }

                            // 3. Draw High Fidelity Pulsing Plasma Laser Aim Guide Pointer (Appears strictly when dragging to aim)
                            if (!gameEngine.isBallFlying.value && gameEngine.remainingBalls.value > 0 && gameEngine.isDraggingToAim.value) {
                                val points = gameEngine.predictionPoints.value
                                if (points.size >= 2) {
                                    val laserColor = Color(gameEngine.projectileColor.value?.hexColor ?: 0xFFFFFFFF)
                                    val dotRadius = 5.5f * scaleX
                                    val stepPx = 22f * scaleX // Space between dots
                                    
                                    // Global scrolling flow animation offset based on dashPhase
                                    val flowOffset = (dashPhase * 0.35f * scaleX) % stepPx
                                    var distanceCoveredSinceLastDot = stepPx - flowOffset

                                    for (i in 0 until points.size - 1) {
                                        val p1 = points[i]
                                        val p2 = points[i + 1]
                                        val p1x = p1.x * scaleX
                                        val p1y = p1.y * scaleY
                                        val p2x = p2.x * scaleX
                                        val p2y = p2.y * scaleY
                                        
                                        val dx = p2x - p1x
                                        val dy = p2y - p1y
                                        val segmentLength = kotlin.math.sqrt(dx * dx + dy * dy)
                                        if (segmentLength <= 0f) continue
                                        
                                        val dirX = dx / segmentLength
                                        val dirY = dy / segmentLength
                                        
                                        var progress = distanceCoveredSinceLastDot
                                        while (progress < segmentLength) {
                                            val dotX = p1x + dirX * progress
                                            val dotY = p1y + dirY * progress
                                            
                                            // A. Soft outer magical aura glow
                                            drawCircle(
                                                color = laserColor.copy(alpha = 0.2f * targetPulseScale),
                                                radius = dotRadius * 2.5f * targetPulseScale,
                                                center = Offset(dotX, dotY)
                                            )
                                            // B. Medium energy colored core
                                            drawCircle(
                                                color = laserColor.copy(alpha = 0.75f),
                                                radius = dotRadius,
                                                center = Offset(dotX, dotY)
                                            )
                                            // C. White highlight reflecting specular point
                                            drawCircle(
                                                color = Color.White.copy(alpha = 0.95f),
                                                radius = dotRadius * 0.45f,
                                                center = Offset(dotX - dotRadius * 0.25f, dotY - dotRadius * 0.25f)
                                            )
                                            
                                            progress += stepPx
                                        }
                                        
                                        // Carry over remaining distance to the next segment for seamless flowing animation around corners
                                        distanceCoveredSinceLastDot = progress - segmentLength
                                    }
                                }

                                // Target prediction indicator bubble: Pulsing Landing Target Pad
                                val landingTarget = gameEngine.predictionTargetCell.value
                                if (landingTarget != null) {
                                    val tc = gameEngine.getCellCenter(landingTarget.first, landingTarget.second)
                                    val activePower = gameEngine.projectilePowerUp.value
                                    val projectHex = activePower?.spec?.primaryColorHex
                                        ?: gameEngine.projectileColor.value?.hexColor
                                        ?: 0xFFFFFF00
                                    val landingColor = Color(projectHex)

                                    // Soft pulsing outer radar sweep halo
                                    drawCircle(
                                        color = landingColor.copy(alpha = 0.16f * targetPulseScale),
                                        center = Offset(tc.x * scaleX, tc.y * scaleY),
                                        radius = radius * 1.35f * targetPulseScale
                                    )

                                    // Spinning dash-bounded centering pad
                                    drawCircle(
                                        color = landingColor.copy(alpha = 0.55f),
                                        center = Offset(tc.x * scaleX, tc.y * scaleY),
                                        radius = radius * 0.95f,
                                        style = Stroke(
                                            width = 3.5f,
                                            pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                                                floatArrayOf(6f, 4f),
                                                dashPhase
                                            )
                                        )
                                    )

                                    // Highlight all cells inside the Power-Up's predicted blast or color-match cluster
                                    if (activePower != null) {
                                        val highlightColor = Color(activePower.spec.primaryColorHex)
                                        for ((pRow, pCol) in gameEngine.predictedPowerUpCells.value) {
                                            val cellCenter = gameEngine.getCellCenter(pRow, pCol)
                                            drawCircle(
                                                color = highlightColor.copy(alpha = 0.22f * targetPulseScale),
                                                center = Offset(cellCenter.x * scaleX, cellCenter.y * scaleY),
                                                radius = radius * 1.18f * targetPulseScale
                                            )
                                            drawCircle(
                                                color = highlightColor.copy(alpha = 0.85f),
                                                center = Offset(cellCenter.x * scaleX, cellCenter.y * scaleY),
                                                radius = radius * 1.05f,
                                                style = Stroke(width = 2.5f)
                                            )
                                        }
                                    }
                                }
                            }

                            // 4. Draw Flying Projectile (with dynamic flight trajectory Z rotation and perspective scaling)
                            if (gameEngine.isBallFlying.value) {
                                val fx = gameEngine.ballX.value * scaleX
                                val fy = gameEngine.ballY.value * scaleY
                                drawSingleBubbleCell(
                                    themeId = equippedThemeId,
                                    color = gameEngine.projectileColor.value,
                                    powerUp = gameEngine.projectilePowerUp.value,
                                    cx = fx,
                                    cy = fy,
                                    r = radius,
                                    alpha = 1.0f,
                                    z = gameEngine.ballZ.value,
                                    rotationAngle = gameEngine.ballFlightTicks.value * 3.5f
                                )
                            }

                            // 5. Draw Launcher Loader
                            val lx = GameEngine.LAUNCHER_X * scaleX
                            val ly = GameEngine.LAUNCHER_Y * scaleY

                            // Base metal bracket
                            drawCircle(
                                color = Color(0xFF1F1D2B),
                                radius = radius * 1.5f,
                                center = Offset(lx, ly)
                            )
                            drawCircle(
                                color = Color(0xFF323048),
                                radius = radius * 1.5f,
                                center = Offset(lx, ly),
                                style = Stroke(width = 4f)
                            )

                            // Decorative rotating/pulsing bracket aura behind the muzzle
                            drawCircle(
                                color = Color(gameEngine.projectileColor.value?.hexColor ?: 0xFF8BE2FF).copy(alpha = 0.08f * targetPulseScale),
                                radius = radius * 2.3f * targetPulseScale,
                                center = Offset(lx, ly)
                            )

                            // High Tech Laser Pointer Muzzle Casing
                            val arrowLen = radius * 1.8f
                            val ax = lx + cos(gameEngine.aimAngle.value) * arrowLen
                            val ay = ly + sin(gameEngine.aimAngle.value) * arrowLen
                             
                            val barrelColor = Color(gameEngine.projectileColor.value?.hexColor ?: 0xFFFFFFFF)
                            drawLine(
                                color = barrelColor.copy(alpha = 0.45f),
                                start = Offset(lx, ly),
                                end = Offset(ax, ay),
                                strokeWidth = 14f,
                                pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                                    floatArrayOf(5f, 5f), 0f
                                )
                            )
                            drawLine(
                                color = Color.White,
                                start = Offset(lx, ly),
                                end = Offset(ax, ay),
                                strokeWidth = 6f
                            )

                            // Current waiting loaded bubble in center
                            if (!gameEngine.isBallFlying.value && gameEngine.remainingBalls.value > 0) {
                                drawSingleBubbleCell(
                                    equippedThemeId,
                                    gameEngine.projectileColor.value,
                                    gameEngine.projectilePowerUp.value,
                                    lx,
                                    ly,
                                    radius,
                                    1.0f
                                )
                                
                                // High visual clarity ammunition count drawn directly inside the loaded launcher bubble
                                val countText = gameEngine.remainingBalls.value.toString()
                                val countPaint = android.graphics.Paint().apply {
                                    textSize = radius * 0.95f
                                    textAlign = android.graphics.Paint.Align.CENTER
                                    color = android.graphics.Color.WHITE
                                    typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                                    // Soft drop shadow shadow layer to make it highly readable on any bubble color
                                    setShadowLayer(4f, 1f, 1f, android.graphics.Color.BLACK)
                                }
                                drawContext.canvas.nativeCanvas.drawText(
                                    countText,
                                    lx,
                                    ly + (radius * 0.33f),
                                    countPaint
                                )
                            }

                            // 6. Draw 3D Spherical Particle Explosions
                            for (p in gameEngine.particles) {
                                val pc = Color(p.color)
                                val px_ = p.x * scaleX
                                val py_ = p.y * scaleY
                                val pr = p.size * scaleX
                                if (pr > 0.1f) {
                                    // Base bubble
                                    drawCircle(
                                        color = pc.copy(alpha = p.alpha),
                                        center = Offset(px_, py_),
                                        radius = pr
                                    )
                                    // White specular reflective highlight
                                    drawCircle(
                                        color = Color.White.copy(alpha = p.alpha * 0.85f),
                                        center = Offset(px_ - pr * 0.28f, py_ - pr * 0.28f),
                                        radius = pr * 0.38f
                                    )
                                }
                            }

                            // 7. Draw Freeze Overlays
                            if (gameEngine.activeFreezeTurns.value > 0) {
                                drawRect(
                                    color = Color(0xFF8BE2FF).copy(alpha = 0.15f),
                                    size = size
                                )
                            }
                        }

                        // Score Emerging Popups text representation
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            for (popup in gameEngine.scorePopups) {
                                val scalePercent = (popup.maxAge - popup.age).toFloat() / popup.maxAge
                                Text(
                                    text = popup.text,
                                    color = Color(popup.color).copy(alpha = scalePercent),
                                    fontSize = (12 + (1f - scalePercent) * 10).sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.offset(
                                        x = this@BoxWithConstraints.maxWidth * (popup.x / GameEngine.BOARD_WIDTH),
                                        y = this@BoxWithConstraints.maxHeight * (popup.y / GameEngine.BOARD_HEIGHT) - (popup.age * 1.5f).dp
                                     )
                                )
                            }
                        }
                    }
                }

                // Launcher ammo swap & powerups controller row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Next bubble sneak peek & swap button
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .clickable { gameEngine.swapProjectiles() }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("NEXT", fontSize = 8.sp, color = Color.White.copy(alpha = 0.5f))
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .background(
                                        Color(gameEngine.nextProjectileColor.value.hexColor),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (gameEngine.nextProjectilePowerUp.value != null) {
                                    Text(gameEngine.nextProjectilePowerUp.value!!.icon, fontSize = 10.sp)
                                }
                            }
                        }
                        Text(
                            text = "⇄",
                            fontSize = 24.sp,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }

                    // Powerups selections bar HUD
                    PowerUpSelect(
                        bombCount = bombCount,
                        fireCount = fireCount,
                        lightningCount = lightningCount,
                        rainbowCount = rainbowCount,
                        freezeCount = freezeCount,
                        colorSwapCount = colorSwapCount,
                        onPowerUpSelected = { onUsePowerUp(it) },
                        modifier = Modifier.weight(1f),
                        armedPowerUp = gameEngine.projectilePowerUp.value,
                        powerSurgeCharge = gameEngine.powerSurgeCharge.value
                    )
                }
            }

            // High Fidelity Overlay: Success Victory Modal Card!
            AnimatedVisibility(
                visible = isGameSuccess,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.8f))
                        .clickable { /* absorb taps */ },
                    contentAlignment = Alignment.Center
                ) {
                    com.example.ui.components.ThreeDCard(
                        containerColor = MaterialTheme.colorScheme.surface,
                        depthColor = Color.Black.copy(alpha = 0.5f),
                        borderColor = Color.White.copy(alpha = 0.15f),
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .testTag("win_overlay_card")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "🎉 LEVEL COMPLETE! 🎉",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF27AE60),
                                modifier = Modifier.testTag("win_overlay_title")
                            )
                            Text(
                                "Excellent shooting on Level ${gameEngine.levelId}!",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            // Stars award Row
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(vertical = 4.dp)
                            ) {
                                for (s in 1..3) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = "Star Reward",
                                        tint = if (s <= starsEarned) Color(0xFFF2C94C) else Color.White.copy(alpha = 0.15f),
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }

                            // Dynamic rewards stats
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("TOTAL SCORE", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${gameEngine.currentScore.value}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2D9CDB))
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("COINS REWARD", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("+$completedCoins 🪙", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF27AE60))
                                }
                            }

                            // Auto loading progress indicator
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            ) {
                                val progressVal = (autoLoadTimer.toFloat() / 4000f).coerceIn(0f, 1f)
                                LinearProgressIndicator(
                                    progress = progressVal,
                                    modifier = Modifier
                                        .fillMaxWidth(0.7f)
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = Color(0xFF27AE60),
                                    trackColor = Color.White.copy(alpha = 0.08f)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Auto-loading next board in ${(autoLoadTimer / 1000f).coerceAtLeast(0f).toInt() + 1}s...",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            com.example.ui.components.ThreeDButton(
                                onClick = onNextLevelClick,
                                containerColor = Color(0xFF27AE60),
                                depthColor = Color(0xFF1B733F),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .testTag("next_lvl_win_button")
                            ) {
                                Text("PROCEED NOW", fontWeight = FontWeight.Bold, color = Color.White)
                            }

                            TextButton(onClick = onBackClick) {
                                Text("Back to Title map")
                            }
                        }
                    }
                }
            }

            // High Fidelity Overlay: Game Over Fail Modal Card!
            AnimatedVisibility(
                visible = isGameOver,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.8f))
                        .clickable { /* absorb taps */ },
                    contentAlignment = Alignment.Center
                ) {
                    val isGridBreached = remember(isGameOver) {
                        gameEngine.grid.values.any { (it.color != null || it.powerUp != null) && it.row >= 9 }
                    }
                    com.example.ui.components.ThreeDCard(
                        containerColor = MaterialTheme.colorScheme.surface,
                        depthColor = Color.Black.copy(alpha = 0.5f),
                        borderColor = Color.White.copy(alpha = 0.15f),
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .widthIn(max = 480.dp)
                            .testTag("fail_overlay_card")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isGridBreached) "💥 GRID BREACHED! 💥" else "💥 OUT OF AMMO! 💥",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFFEB5757)
                            )
                            Text(
                                text = if (isGridBreached) 
                                    "The bubble grid reached the bottom limit lines. Re-strategize and clear them faster!" 
                                    else "You have run out of bubble projectiles. Plan your bounces or reload power-ups!",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = "Your Score: ${gameEngine.currentScore.value}",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            com.example.ui.components.ThreeDButton(
                                onClick = onWatchAdClick,
                                containerColor = Color(0xFFF2C94C),
                                depthColor = Color(0xFFB18F1F),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .testTag("revive_ad_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("💝", fontSize = 20.sp)
                                    Text("FREE REVIVE: GET +5 BUBBLES", fontWeight = FontWeight.Black, color = Color(0xFF140D22))
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            com.example.ui.components.ThreeDButton(
                                onClick = onRetryClick,
                                containerColor = Color(0xFFEB5757),
                                depthColor = Color(0xFF9E3C3C),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .testTag("retry_fail_button")
                            ) {
                                Text("RESTART MATCH", fontWeight = FontWeight.Bold, color = Color.White)
                            }

                            TextButton(onClick = onBackClick) {
                                Text("Back to Map")
                            }
                        }
                    }
                }
            }

            // High Fidelity Overlay: Pause Menu Modal Card!
            AnimatedVisibility(
                visible = isPaused.value,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.85f))
                        .clickable { /* absorb taps */ },
                    contentAlignment = Alignment.Center
                ) {
                    com.example.ui.components.ThreeDCard(
                        containerColor = MaterialTheme.colorScheme.surface,
                        depthColor = Color.Black.copy(alpha = 0.5f),
                        borderColor = Color.White.copy(alpha = 0.15f),
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .testTag("pause_overlay_card")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "⏸️ GAME PAUSED ⏸️",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF2F80ED)
                            )
                            
                            Text(
                                "Your progress has been auto-saved! You can close or refresh without losing your board configuration.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("CURRENT LEVEL", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("Level ${gameEngine.levelId}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2F80ED))
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("CURRENT SCORE", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${gameEngine.currentScore.value}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFCC00))
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            com.example.ui.components.ThreeDButton(
                                onClick = { isPaused.value = false },
                                containerColor = Color(0xFF27AE60),
                                depthColor = Color(0xFF1B733F),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .testTag("resume_paused_button")
                            ) {
                                Text("RESUME PLAY", fontWeight = FontWeight.Bold, color = Color.White)
                            }

                            com.example.ui.components.ThreeDButton(
                                onClick = {
                                    isPaused.value = false
                                    viewModel.clearSavedGameState() // reset state
                                    onRetryClick()
                                },
                                containerColor = Color(0xFFF2994A),
                                depthColor = Color(0xFFB87030),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .testTag("restart_paused_button")
                            ) {
                                Text("RESTART LEVEL", fontWeight = FontWeight.Bold, color = Color.White)
                            }

                            TextButton(
                                onClick = {
                                    isPaused.value = false
                                    viewModel.saveCurrentGameState() // save on exit!
                                    onBackClick()
                                }
                            ) {
                                Text("Exit to Main Map")
                            }
                        }
                    }
                }
            }

            // High Fidelity Overlay: Non-Intrusive, Semi-Transparent Onboarding/Tutorial Dialog
            AnimatedVisibility(
                visible = showTutorial,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.85f))
                        .clickable { 
                            showTutorial = false
                            sharedPrefs.edit().putBoolean("has_seen_tutorial", true).apply()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    com.example.ui.components.ThreeDCard(
                        containerColor = Color(0xFF13111C),
                        depthColor = Color.Black.copy(alpha = 0.6f),
                        borderColor = Color(0xFF9B51E0).copy(alpha = 0.4f),
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .padding(16.dp)
                            .clickable(enabled = false) { /* avoid parent click */ }
                            .testTag("tutorial_overlay_card")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        ) {
                            Text(
                                "🎮 BUBBLE BLASTER SCHOOL 🎮",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF9B51E0),
                                textAlign = TextAlign.Center
                            )

                            Text(
                                "Welcome, recruit! Master these two simple mechanics to defeat high scores.",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.8f),
                                textAlign = TextAlign.Center
                            )

                            androidx.compose.material3.HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                            // Mechanic 1: Aiming
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF2F80ED).copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("🏹", fontSize = 18.sp)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Drag-to-Aim Mechanics",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = Color.White
                                    )
                                    Text(
                                        "Hold and drag your finger below the ceiling line to adjust trajectory. Release to launch with perfect physics!",
                                        fontSize = 10.sp,
                                        color = Color.White.copy(alpha = 0.6f)
                                    )
                                }
                            }

                            // Mechanic 2: Matching
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF27AE60).copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("💥", fontSize = 18.sp)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Color-Matching Mechanics",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = Color.White
                                    )
                                    Text(
                                        "Collide matching bubble colors to pop them. Connect 3 or more to break barriers and trigger drops!",
                                        fontSize = 10.sp,
                                        color = Color.White.copy(alpha = 0.6f)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            com.example.ui.components.ThreeDButton(
                                onClick = {
                                    showTutorial = false
                                    sharedPrefs.edit().putBoolean("has_seen_tutorial", true).apply()
                                },
                                containerColor = Color(0xFF9B51E0),
                                depthColor = Color(0xFF6B2CA2),
                                modifier = Modifier
                                    .fillMaxWidth(0.8f)
                                    .height(44.dp)
                                    .testTag("dismiss_tutorial_button")
                            ) {
                                Text("LET'S BLAST! 🎯", fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
            }

            if (showInGameSettings) {
                com.example.ui.components.SettingsDialog(
                    onDismissRequest = { showInGameSettings = false }
                )
            }
        }
    }
}

// Draw individual bubble skins depending on the equipped customization theme with realistic 3D glossy specular style
fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSingleBubbleCell(
    themeId: String,
    color: BubbleColor?,
    powerUp: PowerUpType?,
    cx: Float,
    cy: Float,
    r: Float,
    alpha: Float,
    z: Float = 0f,
    rotationAngle: Float = 0f
) {
    if (r <= 0f) return

    val focalX = size.width / 2f
    val focalY = size.height / 2f
    val scaleFactor = (1.0f + z * 0.04f).coerceIn(0.1f, 3.5f)
    
    // Shadow the parameters to automatically project coordinates onto the perspective Z-plane
    val cxShadowed = focalX + (cx - focalX) * scaleFactor
    val cyShadowed = focalY + (cy - focalY) * scaleFactor
    val rShadowed = r * scaleFactor

    val paintColor = if (color != null) Color(color.hexColor) else Color(0xFFFF5555)

    // 1. Solid drop shadow for spatial depth (drawn under transformation)
    drawCircle(
        color = Color.Black.copy(alpha = alpha * 0.3f),
        radius = rShadowed * 1.05f,
        center = Offset(cxShadowed + rShadowed * 0.08f, cyShadowed + rShadowed * 0.12f)
    )

    withTransform({
        if (rotationAngle != 0f) {
            rotate(rotationAngle, Offset(cxShadowed, cyShadowed))
        }
    }) {
        val cx = cxShadowed
        val cy = cyShadowed
        val r = rShadowed

        // 2. Base bubble/planet body drawing depending on game theme active
        when (themeId) {
            "theme_neon" -> {
                // Neon glowing cyberbubble
                drawCircle(
                    color = paintColor.copy(alpha = alpha * 0.12f),
                    radius = r * 1.4f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = paintColor.copy(alpha = alpha),
                    radius = r * 0.95f,
                    center = Offset(cx, cy)
                )
                // Cyber concentric rings
                drawCircle(
                    color = Color.White.copy(alpha = alpha * 0.7f),
                    radius = r * 0.75f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.5f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = alpha),
                    radius = r * 0.35f,
                    center = Offset(cx, cy)
                )
            }
            "theme_cosmo" -> {
                // Cosmic Gala: Planets with deep 3D shading
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(paintColor.copy(alpha = alpha), paintColor.copy(alpha = alpha).copy(red = paintColor.red * 0.4f, green = paintColor.green * 0.4f, blue = paintColor.blue * 0.4f)),
                        center = Offset(cx - r * 0.2f, cy - r * 0.2f),
                        radius = r * 1.2f
                    ),
                    radius = r,
                    center = Offset(cx, cy)
                )
                // Draw planetary atmosphere ring line
                drawLine(
                    color = Color.White.copy(alpha = alpha * 0.75f),
                    start = Offset(cx - r * 1.35f, cy + r * 0.3f),
                    end = Offset(cx + r * 1.35f, cy - r * 0.3f),
                    strokeWidth = 3.5f
                )
                // Top specular shine
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = alpha * 0.85f), Color.White.copy(alpha = 0f)),
                        center = Offset(cx - r * 0.35f, cy - r * 0.35f),
                        radius = r * 0.45f
                    ),
                    radius = r * 0.45f,
                    center = Offset(cx - r * 0.35f, cy - r * 0.35f)
                )
            }
            "theme_candy" -> {
                // Sweet pastel candies
                drawCircle(
                    brush = Brush.verticalGradient(
                        colors = listOf(paintColor.copy(alpha = alpha), paintColor.copy(alpha = alpha).copy(red = paintColor.red * 0.7f, green = paintColor.green * 0.7f, blue = paintColor.blue * 0.7f))
                    ),
                    radius = r,
                    center = Offset(cx, cy)
                )
                // Candy circular swirls
                drawCircle(
                    color = Color.White.copy(alpha = alpha * 0.55f),
                    radius = r * 0.7f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 3f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = alpha * 0.8f),
                    radius = r * 0.35f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 3f)
                )
                // Lollipop reflective gloss highlight
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = alpha * 0.8f), Color.White.copy(alpha = 0f)),
                        center = Offset(cx - r * 0.32f, cy - r * 0.32f),
                        radius = r * 0.4f
                    ),
                    radius = r * 0.4f,
                    center = Offset(cx - r * 0.32f, cy - r * 0.32f)
                )
            }
            else -> {
                // High fidelity 3D Bubble Game Theme: Gorgeous glassy specular balls
                // A. Unified 3D sphere gradient base
                val brightCore = paintColor.copy(alpha = alpha).copy(
                    red = (paintColor.red + 0.35f).coerceIn(0f, 1f),
                    green = (paintColor.green + 0.35f).coerceIn(0f, 1f),
                    blue = (paintColor.blue + 0.35f).coerceIn(0f, 1f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            brightCore, // super bright core
                            paintColor.copy(alpha = alpha), // main color
                            paintColor.copy(alpha = alpha).copy(
                                red = paintColor.red * 0.45f,
                                green = paintColor.green * 0.45f,
                                blue = paintColor.blue * 0.45f
                            ) // deep 3D shadow
                        ),
                        center = Offset(cx - r * 0.25f, cy - r * 0.25f),
                        radius = r * 1.25f
                    ),
                    radius = r,
                    center = Offset(cx, cy)
                )

                // B. Crisp high-contrast specular hot spot (white gloss reflection)
                drawCircle(
                    color = Color.White.copy(alpha = alpha * 0.88f),
                    radius = r * 0.18f,
                    center = Offset(cx - r * 0.36f, cy - r * 0.36f)
                )

                // C. Secondary micro specular dot
                drawCircle(
                    color = Color.White.copy(alpha = alpha * 0.45f),
                    radius = r * 0.08f,
                    center = Offset(cx - r * 0.16f, cy - r * 0.46f)
                )

                // D. Bottom-right rim bounce glow (simulates glass body refraction)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = alpha * 0.38f), Color.Transparent),
                        center = Offset(cx + r * 0.38f, cy + r * 0.38f),
                        radius = r * 0.4f
                    ),
                    radius = r * 0.4f,
                    center = Offset(cx + r * 0.38f, cy + r * 0.38f)
                )
            }
        }

        // 3. Power-up glow halo & Symbol drawing
        if (powerUp != null) {
            val glowColor = when (powerUp) {
                PowerUpType.BOMB -> Color(0xFFFF4D4D)
                PowerUpType.FIRE -> Color(0xFFFF9900)
                PowerUpType.LIGHTNING -> Color(0xFFFFEB3B)
                PowerUpType.RAINBOW -> Color(0xFF00FFCC)
                PowerUpType.FREEZE -> Color(0xFF8BE2FF)
                PowerUpType.COLOR_SWAP -> Color(0xFFD479FF)
            }
            // energy visual pulses
            drawCircle(
                color = glowColor.copy(alpha = alpha * 0.28f),
                radius = r * 1.3f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = glowColor.copy(alpha = alpha * 0.75f),
                radius = r * 1.12f,
                center = Offset(cx, cy),
                style = Stroke(width = r * 0.12f)
            )

            // Draw centered power icon emoji with nice depth
            val textPaint = android.graphics.Paint().apply {
                textSize = r * 1.1f
                textAlign = android.graphics.Paint.Align.CENTER
                this.color = android.graphics.Color.WHITE
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            }
            drawContext.canvas.nativeCanvas.drawText(
                powerUp.icon,
                cx,
                cy + (r * 0.36f),
                textPaint
            )
        }
    }
}

// Drawing custom backdrop textures over the game board representation
fun androidx.compose.ui.graphics.drawscope.DrawScope.drawThemeBackgroundAesthetic(
    themeId: String,
    w: Float,
    h: Float,
    aimAngle: Float = -1.57f,
    timePhase: Float = 0f
) {
    if (w <= 0f || h <= 0f) return

    // Core parallax variables based on aim angle and scrolling continuous phase
    val angleFactor = cos(aimAngle)
    
    // Far layer parallax displacement (10% movement)
    val dxFar = angleFactor * 5f
    val dyFar = (timePhase % 100f) * 0.15f

    // Mid layer parallax displacement (30% movement)
    val dxMid = angleFactor * 16f
    val dyMid = (timePhase % 100f) * 0.5f

    // Near layer parallax displacement (70% movement)
    val dxNear = angleFactor * 35f
    val dyNear = (timePhase % 100f) * 1.2f

    when (themeId) {
        "theme_neon" -> {
            // Layer 1 (Far): Deep cyber vertical gradient
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF1E0E3B), Color(0xFF0B0518))
                ),
                size = size
            )

            // Layer 2 (Mid): Cyberpunk perspective grid lines offset by dxMid/dyMid
            val gridSpacing = 60f
            val gridOffsetX = (dxMid % gridSpacing)
            val gridOffsetY = (dyMid % gridSpacing)
            for (x in -gridSpacing.toInt()..w.toInt() + gridSpacing.toInt() step gridSpacing.toInt()) {
                drawLine(
                    color = Color(0xFFD624AE).copy(alpha = 0.04f),
                    start = Offset(x.toFloat() + gridOffsetX, 0f),
                    end = Offset(x.toFloat() + gridOffsetX, h),
                    strokeWidth = 1.5f
                )
            }
            for (y in -gridSpacing.toInt()..h.toInt() + gridSpacing.toInt() step gridSpacing.toInt()) {
                drawLine(
                    color = Color(0xFF24D6D6).copy(alpha = 0.04f),
                    start = Offset(0f, y.toFloat() + gridOffsetY),
                    end = Offset(w, y.toFloat() + gridOffsetY),
                    strokeWidth = 1.5f
                )
            }

            // Layer 3 (Near - 3D assets): Floating holographic wireframe hexagons that move rapidly in foreground
            val random = java.util.Random(404)
            for (i in 0 until 5) {
                val bx = (random.nextFloat() * w + dxNear) % w
                val by = (random.nextFloat() * h + dyNear) % h
                val sz = random.nextFloat() * 25f + 12f
                
                // Draw 3D wireframe outline box/hexagon
                drawRoundRect(
                    color = Color(0xFF24D6D6).copy(alpha = 0.15f),
                    topLeft = Offset(bx, by),
                    size = androidx.compose.ui.geometry.Size(sz, sz),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f),
                    style = Stroke(width = 2f)
                )
                drawRoundRect(
                    color = Color(0xFFD624AE).copy(alpha = 0.25f),
                    topLeft = Offset(bx + 4f, by + 4f),
                    size = androidx.compose.ui.geometry.Size(sz, sz),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f),
                    style = Stroke(width = 1f)
                )
            }
        }
        "theme_cosmo" -> {
            // Layer 1 (Far): Cosmic radial space gradient
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF121850), Color(0xFF04061A)),
                    center = Offset(w * 0.5f + dxFar, h * 0.3f + dyFar),
                    radius = h * 0.8f
                ),
                size = size
            )

            // Layer 2 (Mid - 3D assets): Multi-layered starfield and glowing distant colorful nebulae
            val random = java.util.Random(101)
            for (i in 0 until 35) {
                // Incorporate mid parallax displacement with wrapping
                val px = (random.nextFloat() * (w + 100f) + dxMid - 50f + w) % w
                val py = (random.nextFloat() * (h + 100f) + dyMid - 50f + h) % h
                val starSize = random.nextFloat() * 2.5f + 1f
                drawCircle(
                    color = Color.White.copy(alpha = random.nextFloat() * 0.5f + 0.2f),
                    radius = starSize,
                    center = Offset(px, py)
                )
            }

            // Draw a gigantic glowing moon/planet background asset with actual 3D shader grading to symbolize the boss world
            val sphereCX = (w * 0.75f + dxMid + w) % w
            val sphereCY = (h * 0.25f + dyMid + h) % h
            val sphereR = w * 0.16f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFF2C94C).copy(alpha = 0.45f), Color(0xFF9B51E0).copy(alpha = 0.05f)),
                    center = Offset(sphereCX - sphereR * 0.3f, sphereCY - sphereR * 0.3f),
                    radius = sphereR * 1.2f
                ),
                radius = sphereR,
                center = Offset(sphereCX, sphereCY)
            )

            // Layer 3 (Near - 3D assets): Fast, dazzling twinkling stars and passing cosmic meteors
            val randomNear = java.util.Random(303)
            for (i in 0 until 12) {
                val kx = (randomNear.nextFloat() * (w + 150f) + dxNear - 75f + w) % w
                val ky = (randomNear.nextFloat() * (h + 150f) + dyNear - 75f + h) % h
                val sparkleSize = randomNear.nextFloat() * 4.5f + 2f
                
                // Draw star flare highlight
                drawLine(
                    color = Color.White.copy(alpha = 0.7f),
                    start = Offset(kx - sparkleSize, ky),
                    end = Offset(kx + sparkleSize, ky),
                    strokeWidth = 1.5f
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.7f),
                    start = Offset(kx, ky - sparkleSize),
                    end = Offset(kx, ky + sparkleSize),
                    strokeWidth = 1.5f
                )
                drawCircle(
                    color = Color(0xFF56CCF2).copy(alpha = 0.5f),
                    radius = sparkleSize * 0.5f,
                    center = Offset(kx, ky)
                )
            }
        }
        "theme_candy" -> {
            // Layer 1 (Far): Warm colorful background vertical gradient
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFCCD5), Color(0xFFE8AEFF))
                ),
                size = size
            )

            // Layer 2 (Mid): Floating translucent candy bubbles
            val random = java.util.Random(202)
            for (i in 0 until 12) {
                val cxVal = (random.nextFloat() * (w + 100f) + dxMid - 50f + w) % w
                val cyVal = (random.nextFloat() * (h + 100f) + dyMid - 50f + h) % h
                val rVal = random.nextFloat() * 32f + 10f
                drawCircle(
                    color = Color.White.copy(alpha = 0.22f),
                    radius = rVal,
                    center = Offset(cxVal, cyVal),
                    style = Stroke(width = 2.0f)
                )
                // specular reflection inside bubbles
                drawCircle(
                    color = Color.White.copy(alpha = 0.15f),
                    radius = rVal * 0.35f,
                    center = Offset(cxVal - rVal * 0.3f, cyVal - rVal * 0.3f)
                )
            }

            // Layer 3 (Near): Floating candy hearts / sparkles moving quickly in front
            val randomNear = java.util.Random(505)
            for (i in 0 until 6) {
                val sx = (randomNear.nextFloat() * w + dxNear) % w
                val sy = (randomNear.nextFloat() * h + dyNear) % h
                val rs = randomNear.nextFloat() * 8f + 5f
                drawCircle(
                    color = Color(0xFFFF5E8C).copy(alpha = 0.35f),
                    radius = rs,
                    center = Offset(sx, sy)
                )
            }
        }
        else -> {
            // Premium Classic Theme High Level: Vertical Gradient
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF172554), Color(0xFF030712))
                ),
                size = size
            )

            // Layer 2 (Mid): Royal subtle grid highlighting with parallax shift
            val gridSpacing = 80f
            val gridOffsetX = (dxFar % gridSpacing)
            val gridOffsetY = (dyFar % gridSpacing)
            for (x in -gridSpacing.toInt()..w.toInt() + gridSpacing.toInt() step gridSpacing.toInt()) {
                drawLine(
                    color = Color.White.copy(alpha = 0.025f),
                    start = Offset(x.toFloat() + gridOffsetX, 0f),
                    end = Offset(x.toFloat() + gridOffsetX, h)
                )
            }
            for (y in -gridSpacing.toInt()..h.toInt() + gridSpacing.toInt() step gridSpacing.toInt()) {
                drawLine(
                    color = Color.White.copy(alpha = 0.025f),
                    start = Offset(0f, y.toFloat() + gridOffsetY),
                    end = Offset(w, y.toFloat() + gridOffsetY)
                )
            }

            // Layer 3 (Near): Subtle glowing floaters/dust that hover in the foreground
            val random = java.util.Random(909)
            for (i in 0 until 8) {
                val kx = (random.nextFloat() * w + dxNear) % w
                val ky = (random.nextFloat() * h + dyNear) % h
                val sz = random.nextFloat() * 4f + 2f
                drawCircle(
                    color = Color(0xFF56CCF2).copy(alpha = 0.18f),
                    radius = sz,
                    center = Offset(kx, ky)
                )
            }
        }
    }
}
