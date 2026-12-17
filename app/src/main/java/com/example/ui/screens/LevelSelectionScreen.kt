package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LevelData
import kotlinx.coroutines.launch
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LevelSelectionScreen(
    levels: List<LevelData>,
    onBackClick: () -> Unit,
    onLevelSelected: (Int) -> Unit
) {
    val scrollState = rememberScrollState()
    val density = LocalDensity.current

    // Automatically locate first non-completed/unlocked level or highest unlocked
    val activeLevel = levels.find { !it.isCompleted && it.isUnlocked }?.levelId
        ?: levels.filter { it.isUnlocked }.maxOfOrNull { it.levelId }
        ?: 1

    // Convert spacing values
    val nodeHeightDp = 115.dp
    val topPaddingDp = 100.dp

    // Scroll to the active level on load
    LaunchedEffect(levels) {
        if (levels.isNotEmpty()) {
            val levelIndex = activeLevel
            // Calculate scroll target (placing active level in the center viewport)
            val levelYPositionDp = (100 - levelIndex) * 115f + 100f
            val screenHeightApprox = 600f
            val targetScrollDp = (levelYPositionDp - screenHeightApprox / 2f).coerceAtLeast(0f)
            
            val targetScrollPx = with(density) { targetScrollDp.dp.toPx() }
            scrollState.animateScrollTo(targetScrollPx.toInt())
        }
    }

    // Floating dashed stroke animation offset for the snake line flowing stream
    val infiniteTransition = rememberInfiniteTransition(label = "RoadmapFlow")
    val flowOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -120f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "FlowPattern"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "3D CAMPAIGN ROADMAP",
                        fontWeight = FontWeight.Black,
                        fontSize = 17.sp,
                        color = Color.White,
                        letterSpacing = 1.5.sp
                    )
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
                        Color(0xFF08070E),
                        Color(0xFF0E0E1B),
                        Color(0xFF1E1035)
                    )
                )
            )
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val containerWidthDp = maxWidth
            val containerWidthPx = with(density) { maxWidth.toPx() }
            val centerX = containerWidthPx / 2f

            // Total scrollable height mapping 100 levels
            val totalHeightDp = (100 * 115).dp + 200.dp

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
            ) {
                // Layer 1: Background flowing snake connector path Canvas
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(totalHeightDp)
                ) {
                    val roadPath = Path()
                    val backgroundGlowPath = Path()

                    val topPaddingPx = topPaddingDp.toPx()
                    val stepHeightPx = nodeHeightDp.toPx()
                    val waveAmpPx = minOf(95.dp, containerWidthDp * 0.28f).toPx()

                    // Built a smooth curve connecting node 1 up to node 100
                    for (i in 1..100) {
                        val x = centerX + sin(i * 0.75f) * waveAmpPx
                        val y = (100 - i) * stepHeightPx + topPaddingPx
                        if (i == 1) {
                            roadPath.moveTo(x, y)
                            backgroundGlowPath.moveTo(x, y)
                        } else {
                            val prevI = i - 1
                            val prevX = centerX + sin(prevI * 0.75f) * waveAmpPx
                            val prevY = (100 - prevI) * stepHeightPx + topPaddingPx

                            val midX = (prevX + x) / 2f
                            val midY = (prevY + y) / 2f

                            roadPath.quadraticTo(prevX, prevY, midX, midY)
                            backgroundGlowPath.quadraticTo(prevX, prevY, midX, midY)
                        }
                    }

                    // 1. Solid wider outer glow
                    drawPath(
                        path = backgroundGlowPath,
                        color = Color(0xFFA855F7).copy(alpha = 0.22f),
                        style = Stroke(width = 24.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // 2. Translucent medium glow
                    drawPath(
                        path = roadPath,
                        color = Color(0xFF6366F1).copy(alpha = 0.5f),
                        style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // 3. Central animated neon dashing current
                    drawPath(
                        path = roadPath,
                        color = Color(0xFF38BDF8),
                        style = Stroke(
                            width = 5.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(
                                intervals = floatArrayOf(25f, 20f),
                                phase = flowOffset
                            )
                        )
                    )
                }

                // Layer 2: Interactive 3D Orbit Node Buttons arranged on the exact curve
                levels.forEach { lvl ->
                    val waveAmp = minOf(95.dp, containerWidthDp * 0.28f)
                    val rawSin = sin(lvl.levelId * 0.75f).toFloat()
                    val xOffsetDp = (containerWidthDp / 2) + (waveAmp * rawSin)
                    val yOffsetDp = ((100 - lvl.levelId) * 115f).dp + topPaddingDp

                    val isUnlocked = lvl.isUnlocked
                    val isBoss = lvl.difficulty == "Boss"

                    val isCompleted = lvl.isCompleted
                    val isActive = lvl.levelId == activeLevel

                    val primaryColor = when {
                        !isUnlocked -> Color(0xFF232135)
                        isBoss -> Color(0xFFEF4444)
                        isActive -> Color(0xFFA855F7)
                        isCompleted -> Color(0xFF10B981)
                        else -> Color(0xFF3B82F6)
                    }

                    val depthColor = when {
                        !isUnlocked -> Color(0xFF13111E)
                        isBoss -> Color(0xFF991B1B)
                        isActive -> Color(0xFF6B21A8)
                        isCompleted -> Color(0xFF065F46)
                        else -> Color(0xFF1E40AF)
                    }

                    Box(
                        modifier = Modifier
                            .offset(
                                x = xOffsetDp - 34.dp,
                                y = yOffsetDp - 34.dp
                            )
                            .size(68.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        // Unlocked Active pulsating halo ring
                        if (isActive && isUnlocked) {
                            val pulseScale by infiniteTransition.animateFloat(
                                initialValue = 1.0f,
                                targetValue = 1.25f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(1000, easing = FastOutSlowInEasing),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "PulseHalo"
                            )
                            val pulseAlpha by infiniteTransition.animateFloat(
                                initialValue = 0.6f,
                                targetValue = 0.0f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(1000, easing = FastOutSlowInEasing),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "PulseAlpha"
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .alpha(pulseAlpha)
                                    .background(
                                        brush = Brush.radialGradient(
                                            colors = listOf(primaryColor, Color.Transparent)
                                        ),
                                        shape = CircleShape
                                    )
                                    .padding(((68f * (pulseScale - 1f))).dp)
                            )
                        }

                        // Orbit Button
                        com.example.ui.components.ThreeDButton(
                            onClick = { if (isUnlocked) onLevelSelected(lvl.levelId) },
                            containerColor = primaryColor,
                            depthColor = depthColor,
                            cornerRadius = 999.dp, // True circular 3D spheroid orb
                            depthHeight = 6.dp,
                            enabled = isUnlocked,
                            modifier = Modifier
                                .fillMaxSize()
                                .shadow(
                                    elevation = if (isActive) 12.dp else 4.dp,
                                    shape = CircleShape,
                                    ambientColor = primaryColor,
                                    spotColor = primaryColor
                                )
                                .testTag("level_cell_${lvl.levelId}")
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                // Glossy glass overlays (Draw 3D Specular reflective dots)
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(4.dp)
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.White.copy(alpha = 0.25f),
                                                    Color.Transparent
                                                )
                                            ),
                                            shape = CircleShape
                                        )
                                )

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    if (!isUnlocked) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = "Locked",
                                            tint = Color.White.copy(alpha = 0.35f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else {
                                        if (isBoss) {
                                            Text(
                                                text = "🔥",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                        Text(
                                            text = lvl.levelId.toString(),
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Black,
                                            color = Color.White,
                                            textAlign = TextAlign.Center
                                        )
                                        if (isBoss) {
                                            Text(
                                                text = "BOSS",
                                                fontSize = 7.sp,
                                                fontWeight = FontWeight.Black,
                                                color = Color(0xFFFFD700),
                                                letterSpacing = 0.5.sp
                                            )
                                        }

                                        // Stars indicator
                                        Row(
                                            modifier = Modifier.padding(top = 1.dp),
                                            horizontalArrangement = Arrangement.spacedBy(0.5.dp)
                                        ) {
                                            for (s in 1..3) {
                                                Icon(
                                                    imageVector = Icons.Default.Star,
                                                    contentDescription = "Star",
                                                    tint = if (s <= lvl.stars) Color(0xFFFFD700) else Color.White.copy(alpha = 0.2f),
                                                    modifier = Modifier.size(8.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
