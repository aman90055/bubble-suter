package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.PowerUpType

@Composable
fun PowerUpSelect(
    bombCount: Int,
    fireCount: Int,
    lightningCount: Int,
    rainbowCount: Int,
    freezeCount: Int,
    colorSwapCount: Int,
    onPowerUpSelected: (PowerUpType) -> Unit,
    modifier: Modifier = Modifier,
    armedPowerUp: PowerUpType? = null,
    powerSurgeCharge: Float = 0f
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(4.dp)
            .testTag("power_up_panel"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Dynamic Header: Armed Power-Up tactical readout OR Power Surge Charge bar
            if (armedPowerUp != null) {
                val spec = armedPowerUp.spec
                val accentColor = Color(spec.primaryColorHex)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${armedPowerUp.icon} ${armedPowerUp.displayName.uppercase()} • ${spec.tagline}",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "TAP TO CANCEL",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "⚡ SURGE CHARGE",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFF2C94C)
                    )
                    LinearProgressIndicator(
                        progress = { (powerSurgeCharge / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                            .height(5.dp)
                            .clip(CircleShape),
                        color = Color(0xFF00FFCC),
                        trackColor = Color.White.copy(alpha = 0.12f)
                    )
                    Text(
                        text = "${powerSurgeCharge.toInt()}%",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF00FFCC)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val powerups = listOf(
                    Triple(PowerUpType.BOMB, bombCount, "💣"),
                    Triple(PowerUpType.FIRE, fireCount, "🔥"),
                    Triple(PowerUpType.LIGHTNING, lightningCount, "⚡"),
                    Triple(PowerUpType.RAINBOW, rainbowCount, "🌈"),
                    Triple(PowerUpType.FREEZE, freezeCount, "❄️"),
                    Triple(PowerUpType.COLOR_SWAP, colorSwapCount, "🔄")
                )

                for ((type, count, emoji) in powerups) {
                    val isArmed = armedPowerUp == type
                    val isUsable = count > 0 || isArmed
                    val typeAccent = Color(type.spec.primaryColorHex)

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = 52.dp)
                            .aspectRatio(0.95f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                when {
                                    isArmed -> typeAccent.copy(alpha = 0.28f)
                                    isUsable -> MaterialTheme.colorScheme.primaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                }
                            )
                            .then(
                                if (isArmed) {
                                    Modifier.border(1.5.dp, typeAccent, RoundedCornerShape(10.dp))
                                } else {
                                    Modifier
                                }
                            )
                            .clickable(enabled = isUsable) { onPowerUpSelected(type) }
                            .padding(2.dp)
                            .testTag("powerup_slot_${type.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(emoji, fontSize = 18.sp)
                            Text(
                                text = if (isArmed) "ARMED" else "x$count",
                                fontSize = if (isArmed) 8.sp else 10.sp,
                                fontWeight = FontWeight.Black,
                                color = when {
                                    isArmed -> typeAccent
                                    isUsable -> MaterialTheme.colorScheme.onPrimaryContainer
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
