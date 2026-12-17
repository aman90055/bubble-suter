package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun LuckySpinDialog(
    onDismissRequest: () -> Unit,
    onSpinTrigger: () -> String
) {
    var isSpinning by remember { mutableStateOf(false) }
    var resultText by remember { mutableStateOf<String?>(null) }
    var currentRotation by remember { mutableFloatStateOf(0f) }

    val coroutineScope = rememberCoroutineScope()

    Dialog(onDismissRequest = { if (!isSpinning) onDismissRequest() }) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("lucky_spin_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "🎰 LUCKY SPIN 🎰",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Spin the wheel for premium powerups, coins or gems!",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                // The Fortune Wheel Canvas
                Box(
                    modifier = Modifier
                        .size(220.dp)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val angles = listOf(
                        0xFFFF4D4D, 0xFF2F80ED, 0xFF27AE60, 0xFFF2C94C,
                        0xFF9B51E0, 0xFFF2994A, 0xFF56CCF2, 0xFFEB5757
                    )
                    val contents = listOf(
                        "200\nCoins", "10\nGems", "1\nBomb", "1\nFire",
                        "1\nFreeze", "500\nCoins", "2\nLight", "FREE\nVIP"
                    )

                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .rotate(currentRotation)
                    ) {
                        val angleSize = 360f / angles.size
                        for (i in angles.indices) {
                            drawArc(
                                color = Color(angles[i]),
                                startAngle = i * angleSize,
                                sweepAngle = angleSize,
                                useCenter = true
                            )
                        }

                        // Draw borders and hub
                        drawCircle(
                            color = Color(0xFF1E1E2A),
                            radius = size.width / 2,
                            style = Stroke(width = 8f)
                        )

                        drawCircle(
                            color = Color.White,
                            radius = 24f
                        )
                    }

                    // Static Pointer at top
                    Canvas(
                        modifier = Modifier
                            .size(24.dp)
                            .align(Alignment.TopCenter)
                            .offset(y = (-10).dp)
                    ) {
                        val path = androidx.compose.ui.graphics.Path().apply {
                            moveTo(size.width / 2, size.height)
                            lineTo(0f, 0f)
                            lineTo(size.width, 0f)
                            close()
                        }
                        drawPath(path, Color(0xFFEB5757))
                    }

                    Text(
                        text = "💎",
                        fontSize = 18.sp,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Spin trigger button
                Button(
                    onClick = {
                        if (!isSpinning) {
                            isSpinning = true
                            resultText = null
                            coroutineScope.launch {
                                // Spin fast, then decelerate
                                val totalDegrees = 1440f + Random.nextInt(360)
                                val duration = 3000L
                                val startTime = System.currentTimeMillis()

                                while (System.currentTimeMillis() - startTime < duration) {
                                    val elapsed = System.currentTimeMillis() - startTime
                                    val progress = elapsed.toFloat() / duration
                                    // Ease-out rotation formula
                                    val eased = 1f - (1f - progress) * (1f - progress) * (1f - progress)
                                    currentRotation = eased * totalDegrees
                                    delay(16)
                                }

                                val finalPrize = onSpinTrigger()
                                resultText = "CONGRATS!\nYou won: $finalPrize"
                                isSpinning = false
                            }
                        }
                    },
                    enabled = !isSpinning,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("spin_now_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    )
                ) {
                    Text(
                        text = if (isSpinning) "SPINNING..." else "SPIN FOR 100 🪙",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                // Show reward trigger popup info
                resultText?.let { text ->
                    Spacer(modifier = Modifier.height(16.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shadowElevation = 4.dp,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                TextButton(
                    onClick = onDismissRequest,
                    enabled = !isSpinning,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Close")
                }
            }
        }
    }
}
