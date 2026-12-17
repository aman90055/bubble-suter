package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import com.example.game.AudioManager
import com.example.game.HapticManager
import com.example.game.AdMobManager
import android.app.Activity
import androidx.compose.ui.platform.LocalContext

@Composable
fun AdPlayerDialog(
    adRewardType: String = "coins", // "coins" or "revive"
    onDismissRequest: () -> Unit,
    onAdCompleted: () -> Unit
) {
    var countdownValue by remember { mutableStateOf(5) }
    var adFinished by remember { mutableStateOf(false) }
    var previewClicks by remember { mutableStateOf(0) }
    
    // Pick unique ad sponsorship content dynamically based on current time seconds scale
    val adChoice = remember { (1..3).random() }
    
    // Ad templates info
    val title = when (adChoice) {
        1 -> "🤖 GOOGLE AI STUDIO BUILD 🤖"
        2 -> "🎯 BUBBLE STORM ULTRA 3D 🎯"
        else -> "🚀 NEBULA EXTREME SPACE PILOT 🚀"
    }
    
    val subtitle = when (adChoice) {
        1 -> "Turn natural language prompts into stunning, ready-to-run Android apps instantly! Zero code, pure craft."
        2 -> "The legendary color matching shooter is back! 3D particle ripples, retro soundtracks & special weapon modes."
        else -> "Epic space physics! Fire lasers, dodge blackholes, and challenge giant boss ships across 100 galactic clusters."
    }
    
    val adGradient = when (adChoice) {
        1 -> listOf(Color(0xFF8A2387), Color(0xFFE94057), Color(0xFFF27121))
        2 -> listOf(Color(0xFF2193b0), Color(0xFF6dd5ed))
        else -> listOf(Color(0xFF0F2027), Color(0xFF203A43), Color(0xFF2C5364))
    }

    val emojiBanner = when (adChoice) {
        1 -> "💻💻💻"
        2 -> "🔴⚪🔵"
        else -> "🛸🪐⚔️"
    }

    // Countdown timer controller
    LaunchedEffect(Unit) {
        AudioManager.playPop()
        while (countdownValue > 0) {
            delay(1000)
            countdownValue--
        }
        HapticManager.vibrate(12)
        adFinished = true
    }

    Dialog(
        onDismissRequest = {
            if (adFinished) {
                onDismissRequest()
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = adFinished,
            dismissOnClickOutside = adFinished
        )
    ) {
        ThreeDCard(
            containerColor = Color(0xFF140D22),
            depthColor = Color(0xFF07040E),
            borderColor = Color(0xFFA855F7).copy(alpha = 0.4f),
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .testTag("ad_player_dialog_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header with simulated countdown status info
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "🎁 SPONSORED AD",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFFBB6BD9)
                        )
                    }

                    if (!adFinished) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CircularProgressIndicator(
                                progress = { countdownValue / 5f },
                                modifier = Modifier.size(16.dp),
                                color = Color(0xFFF2C94C),
                                strokeWidth = 2.dp,
                                trackColor = Color.White.copy(alpha = 0.1f)
                            )
                            Text(
                                text = "Reward in ${countdownValue}s",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF2C94C)
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .background(Color(0xFF27AE60).copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                                .border(1.dp, Color(0xFF27AE60), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "✅ REWARD EARNED",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF27AE60)
                            )
                        }
                    }
                }

                // Interactive Video AD Simulator Container
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.verticalGradient(adGradient))
                        .clickable {
                            if (!adFinished) {
                                previewClicks++
                                HapticManager.vibrate(12)
                                AudioManager.playBounce()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // Moving background details simulating game preview
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp)
                    ) {
                        Text(
                            text = emojiBanner,
                            fontSize = 32.sp,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        
                        Text(
                            text = title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = subtitle,
                            fontSize = 10.sp,
                            color = Color.White.copy(alpha = 0.82f),
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            lineHeight = 14.sp
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Interactive game test element
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(20.dp))
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (previewClicks == 0) "🕹️ TAP TO PLAY PREVIEW" else "⚡ BOOST: x$previewClicks!",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    // Simulated AD brand watermark overlay at bottom right
                    Text(
                        text = "Ads by MobAD Services",
                        fontSize = 7.sp,
                        color = Color.White.copy(alpha = 0.35f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    )
                }

                // Callouts and reward explanation info
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (adRewardType == "coins") {
                            "You will receive +350 Reward Coins!"
                        } else {
                            "Continue level immediately with +5 Extra Projectiles!"
                        },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Supporting advertisements allows us to keep the servers running completely free of charge.",
                        fontSize = 9.sp,
                        color = Color.White.copy(alpha = 0.45f),
                        textAlign = TextAlign.Center,
                        lineHeight = 11.sp,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Official Google AdMob Interstitial integration
                val localContext = LocalContext.current
                val currentActivity = localContext as? Activity
                if (currentActivity != null) {
                    ThreeDButton(
                        onClick = {
                            HapticManager.vibrate(25)
                            AdMobManager.showRewardedInterstitial(
                                activity = currentActivity,
                                onRewardEarned = {
                                    onAdCompleted()
                                },
                                onAdDismissed = {
                                    onDismissRequest()
                                }
                            )
                        },
                        containerColor = Color(0xFFF2C94C),
                        depthColor = Color(0xFFC79B1C),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("play_google_admob_ad_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (AdMobManager.isAdReady()) "🎬 WATCH GOOGLE INTERSTITIAL (READY)" else "🎬 WATCH GOOGLE INTERSTITIAL AD",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF140D22),
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Bottom Action buttons: skip / close or claim
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!adFinished) {
                        OutlinedButton(
                            onClick = {
                                // Forced close forfeits reward
                                HapticManager.vibrate(25)
                                onDismissRequest()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White.copy(alpha = 0.5f))
                        ) {
                            Text("FORFEIT & CLOSE", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        ThreeDButton(
                            onClick = {
                                HapticManager.vibrate(50)
                                onAdCompleted()
                            },
                            containerColor = Color(0xFF27AE60),
                            depthColor = Color(0xFF1B733F),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("claim_ad_reward_button")
                        ) {
                            Text(
                                text = "CLAIM REWARDS NOW! 🎁",
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
