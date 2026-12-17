package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.Achievement

@Composable
fun AchievementsDialog(
    achievements: List<Achievement>,
    onDismissRequest: () -> Unit
) {
    Dialog(onDismissRequest = onDismissRequest) {
        ThreeDCard(
            containerColor = MaterialTheme.colorScheme.surface,
            depthColor = Color.Black.copy(alpha = 0.5f),
            borderColor = Color.White.copy(alpha = 0.15f),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .padding(16.dp)
                .testTag("achievements_dialog_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "🏆 MEDALS & ACHIEVEMENTS 🏆",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFA855F7),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Text(
                    text = "Earn badges by reaching high-fidelity gameplay milestones",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                // Dedicated scrollable list of earned badges
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(achievements) { ach ->
                        val isDone = ach.isCompleted || (ach.currentValue >= ach.targetValue)
                        val progressFraction = if (ach.targetValue > 0) {
                            (ach.currentValue.toFloat() / ach.targetValue.toFloat()).coerceIn(0f, 1f)
                        } else 0f

                        val badgeEmoji = when (ach.achievementId) {
                            "ach_first_win" -> "⚔️"
                            "ach_stars_10" -> "⭐"
                            "ach_pop_100" -> "🏹"
                            "ach_pop_500" -> "☄️"
                            "ach_pop_1000" -> "🪐"
                            "ach_clear_10" -> "👑"
                            "ach_lucky_spin" -> "🎰"
                            "ach_buy_power" -> "🛡️"
                            else -> "🏅"
                        }

                        val badgeColor = if (isDone) {
                            when (ach.achievementId) {
                                "ach_first_win" -> Color(0xFFE2B93B)
                                "ach_stars_10" -> Color(0xFFF2C94C)
                                "ach_pop_100" -> Color(0xFF56CCF2)
                                "ach_pop_500" -> Color(0xFFBB6BD9)
                                "ach_pop_1000" -> Color(0xFFEB5757)
                                "ach_clear_10" -> Color(0xFF27AE60)
                                else -> Color(0xFFE2B93B)
                            }
                        } else {
                            Color.Gray
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isDone) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.02f))
                                .border(
                                    width = 1.dp,
                                    color = if (isDone) badgeColor.copy(alpha = 0.3f) else Color.White.copy(alpha = 0.05f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // High Fidelity Badge Container
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(
                                        brush = Brush.radialGradient(
                                            colors = if (isDone) {
                                                listOf(badgeColor.copy(alpha = 0.35f), badgeColor.copy(alpha = 0.05f))
                                            } else {
                                                listOf(Color.White.copy(alpha = 0.08f), Color.Transparent)
                                            }
                                        )
                                    )
                                    .border(
                                        width = 1.5.dp,
                                        color = if (isDone) badgeColor else Color.White.copy(alpha = 0.15f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = badgeEmoji,
                                    fontSize = 24.sp,
                                    modifier = Modifier.testTag("badge_emoji_${ach.achievementId}")
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = ach.title,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (isDone) Color.White else Color.White.copy(alpha = 0.6f)
                                    )
                                    
                                    if (isDone) {
                                        Text(
                                            text = "EARNED",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = badgeColor,
                                            modifier = Modifier
                                                .background(badgeColor.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    } else {
                                        Text(
                                            text = "${ach.currentValue}/${ach.targetValue}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Text(
                                    text = ach.description,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                // Dynamic achievement Progress bar
                                LinearProgressIndicator(
                                    progress = progressFraction,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(CircleShape),
                                    color = badgeColor,
                                    trackColor = Color.White.copy(alpha = 0.08f)
                                )
                                
                                if (!isDone) {
                                    Text(
                                        text = "Reward: +${ach.rewardCoins}🪙",
                                        fontSize = 8.sp,
                                        color = Color(0xFF27AE60),
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                ThreeDButton(
                    onClick = onDismissRequest,
                    containerColor = Color(0xFFA855F7),
                    depthColor = Color(0xFF7E22CE),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("close_achievements_button")
                ) {
                    Text(
                        "DISMISS",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}
