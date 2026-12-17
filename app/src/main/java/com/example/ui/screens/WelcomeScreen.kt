package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import com.example.data.Achievement
import com.example.data.UserState
import com.example.ui.components.GameHeader
import kotlin.random.Random

@Composable
fun WelcomeScreen(
    userState: UserState?,
    achievements: List<Achievement>,
    coins: Int = userState?.coins ?: 0,
    gems: Int = userState?.gems ?: 0,
    equippedThemeId: String,
    onThemeSelect: (String) -> Unit,
    onPlayClassicClick: () -> Unit,
    onPlayEndlessClick: () -> Unit,
    onPlayDailyClick: () -> Unit,
    onDailyRewardClick: () -> Unit,
    onLuckySpinClick: () -> Unit,
    onShopClick: () -> Unit,
    onLeaderboardClick: () -> Unit,
    onProfileClick: () -> Unit,
    onAchievementsClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onWatchAdClick: () -> Unit
) {
    // Beautiful shifting color ambient background
    val infiniteTransition = rememberInfiniteTransition()
    val backgroundOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(15000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        )
    )

    // Animated bouncing logo
    val logoBounce by infiniteTransition.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        )
    )

    Scaffold(
        topBar = {
            GameHeader(
                userState = userState,
                onProfileClick = onProfileClick,
                coins = coins,
                gems = gems
            )
        },
        containerColor = Color.Transparent,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0F0E17),
                        Color(0xFF1B1A2F),
                        Color(0xFF2C1B4D)
                    )
                )
            )
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(16.dp))

                // Bouncing Game Title Bubble Logo
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.offset(y = logoBounce.dp)
                ) {
                    // Professional Layered 3D Glossy Bubble Launcher Logo
                    Box(
                        modifier = Modifier
                            .size(110.dp)
                            .background(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xFF2D1B4D), Color(0xFF0F0E17))
                                ),
                                shape = CircleShape
                            )
                            .border(3.dp, Brush.linearGradient(listOf(Color(0xFF56CCF2), Color(0xFFBB6BD9))), CircleShape)
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        // Outer rotating glowing ring (simulated by nice design layers)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .border(1.dp, Color.White.copy(alpha = 0.15f), CircleShape)
                        )

                        // Group of overlapping glassy balls
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            // Left Bubble (Cyan-Blue Glossy Sphere)
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .offset(x = (-22).dp, y = 14.dp)
                                    .background(
                                        brush = Brush.radialGradient(
                                            colors = listOf(Color(0xFF56CCF2), Color(0xFF2F80ED), Color(0xFF12437E))
                                        ),
                                        shape = CircleShape
                                    )
                            ) {
                                // Specular Highlight Dot
                                Box(
                                    modifier = Modifier
                                        .size(11.dp)
                                        .offset(x = 9.dp, y = 7.dp)
                                        .background(Color.White.copy(alpha = 0.9f), CircleShape)
                                )
                                // Double soft gleam
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .offset(x = 20.dp, y = 5.dp)
                                        .background(Color.White.copy(alpha = 0.5f), CircleShape)
                                )
                            }

                            // Right Bubble (Phlox-Pink-Red Glossy Sphere)
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .offset(x = 22.dp, y = 14.dp)
                                    .background(
                                        brush = Brush.radialGradient(
                                            colors = listOf(Color(0xFFFF8E8E), Color(0xFFEB5757), Color(0xFF8A1F1F))
                                        ),
                                        shape = CircleShape
                                    )
                            ) {
                                // Specular Highlight Dot
                                Box(
                                    modifier = Modifier
                                        .size(11.dp)
                                        .offset(x = 9.dp, y = 7.dp)
                                        .background(Color.White.copy(alpha = 0.9f), CircleShape)
                                )
                                // Double soft gleam
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .offset(x = 20.dp, y = 5.dp)
                                        .background(Color.White.copy(alpha = 0.5f), CircleShape)
                                )
                            }

                            // Center Bubble (Neon Cyber Purple Glossy Sphere - Top Center)
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .offset(y = (-14).dp)
                                    .background(
                                        brush = Brush.radialGradient(
                                            colors = listOf(Color(0xFFBB6BD9), Color(0xFF8A2BE2), Color(0xFF4B1187))
                                        ),
                                        shape = CircleShape
                                    )
                            ) {
                                // Specular Highlight Dot
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .offset(x = 11.dp, y = 9.dp)
                                        .background(Color.White.copy(alpha = 0.95f), CircleShape)
                                )
                                // Highlight secondary gleam
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .offset(x = 25.dp, y = 7.dp)
                                        .background(Color.White.copy(alpha = 0.5f), CircleShape)
                                )

                                // Star Emblem in the middle of Purple Bubble
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .align(Alignment.Center)
                                        .offset(y = 2.dp),
                                    tint = Color(0xFFFFD700)
                                )
                            }
                        }

                        // Glowing Overlay Aim Arrow
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowUp,
                            contentDescription = null,
                            modifier = Modifier
                                .size(36.dp)
                                .offset(y = (-4).dp),
                            tint = Color.White.copy(alpha = 0.9f)
                        )

                        // PRO Badge
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .offset(x = 6.dp, y = 6.dp)
                                .background(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(Color(0xFFF2994A), Color(0xFFEB5757))
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "PRO",
                                fontWeight = FontWeight.Black,
                                fontSize = 9.sp,
                                color = Color.White
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "BUBBLE SHOOTER PRO",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.headlineLarge
                    )

                    Text(
                        text = "Match-3 Physics Arcade",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF56CCF2),
                        letterSpacing = 2.sp
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            // Core Play Actions Box
            item {
                com.example.ui.components.ThreeDCard(
                    containerColor = Color.White.copy(alpha = 0.05f),
                    depthColor = Color.Black.copy(alpha = 0.35f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("core_actions_card")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Play Campaign
                        com.example.ui.components.ThreeDButton(
                            onClick = onPlayClassicClick,
                            containerColor = Color(0xFF2F80ED),
                            depthColor = Color(0xFF1B59AB),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .testTag("play_campaign_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Play Campaign",
                                modifier = Modifier.size(24.dp),
                                tint = Color.White
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                "PLAY CAMPAIGN (100 levels)",
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp,
                                color = Color.White
                            )
                        }

                        // Play Endless & Daily Boss in a magnificent 3D Row
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            com.example.ui.components.ThreeDButton(
                                onClick = onPlayEndlessClick,
                                containerColor = Color(0xFF27AE60),
                                depthColor = Color(0xFF1A7540),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(58.dp)
                                    .testTag("play_endless_button")
                            ) {
                                Text("ENDLESS", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                            }

                            com.example.ui.components.ThreeDButton(
                                onClick = onPlayDailyClick,
                                containerColor = Color(0xFFF2994A),
                                depthColor = Color(0xFFC2722C),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(58.dp)
                                    .testTag("play_daily_button")
                            ) {
                                Text("DAILY BOSS", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                            }
                        }
                    }
                }
            }

            // Quick Access Secondary Tools with individual physical 3D panels
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val items = listOf(
                        Quadruple("DAILY GIFT", "🎁", Color(0xFFEB5757), onDailyRewardClick),
                        Quadruple("SPIN WHEEL", "🎰", Color(0xFFF2C94C), onLuckySpinClick),
                        Quadruple("THEME SHOP", "🛒", Color(0xFFBB6BD9), onShopClick),
                        Quadruple("LEADERBOARD", "🏆", Color(0xFF56CCF2), onLeaderboardClick)
                    )

                    for ((label, emoji, color, action) in items) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                        ) {
                            com.example.ui.components.ThreeDButton(
                                onClick = action,
                                containerColor = Color.White.copy(alpha = 0.08f),
                                depthColor = Color.Black.copy(alpha = 0.45f),
                                cornerRadius = 14.dp,
                                depthHeight = 4.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .background(color.copy(alpha = 0.22f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(emoji, fontSize = 18.sp)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = label,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White.copy(alpha = 0.9f),
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Achievements & Settings Toggles Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Achievements button
                    Box(modifier = Modifier.weight(1f)) {
                        com.example.ui.components.ThreeDButton(
                            onClick = onAchievementsClick,
                            containerColor = Color(0xFFA855F7).copy(alpha = 0.2f),
                            depthColor = Color.Black.copy(alpha = 0.45f),
                            cornerRadius = 14.dp,
                            depthHeight = 4.dp,
                            modifier = Modifier.fillMaxWidth().testTag("achievements_button_menu")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("🏆", fontSize = 18.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("MY BADGES", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color.White)
                            }
                        }
                    }

                    // Settings button
                    Box(modifier = Modifier.weight(1f)) {
                        com.example.ui.components.ThreeDButton(
                            onClick = onSettingsClick,
                            containerColor = Color(0xFF4B5563).copy(alpha = 0.2f),
                            depthColor = Color.Black.copy(alpha = 0.45f),
                            cornerRadius = 14.dp,
                            depthHeight = 4.dp,
                            modifier = Modifier.fillMaxWidth().testTag("settings_button_menu")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("⚙️", fontSize = 18.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("SETTINGS", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color.White)
                            }
                        }
                    }
                }
            }

            // 📺 MobAD Sponsor Reward Station
            item {
                Spacer(modifier = Modifier.height(8.dp))
                com.example.ui.components.ThreeDCard(
                    containerColor = Color(0xFF1E1332),
                    depthColor = Color(0xFF0F071D),
                    borderColor = Color(0xFFF2C94C).copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth().testTag("mobad_sponsor_station_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onWatchAdClick() }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFF2C94C).copy(alpha = 0.15f))
                                .border(1.5.dp, Color(0xFFF2C94C), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("🎁", fontSize = 22.sp)
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "REWARD STATION",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFFF2C94C),
                                    letterSpacing = 1.sp
                                )
                                Box(
                                    modifier = Modifier
                                        .background(Color(0xFF27AE60).copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Text("+350🪙", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(0xFF27AE60))
                                }
                            }
                            Text(
                                text = "CLAIM FREE COINS",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Claim completely free coins anytime instantly with zero ads!",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.7f)
                            )
                        }
                        
                        Box(
                            modifier = Modifier
                                .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text("FREE 🍿", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFFBB6BD9))
                        }
                    }
                }
            }

            // Theme Management & Live Skin Switching
            item {
                Spacer(modifier = Modifier.height(8.dp))
                com.example.ui.components.ThreeDCard(
                    containerColor = Color.White.copy(alpha = 0.05f),
                    depthColor = Color.Black.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(2.dp)) {
                        Text(
                            text = "🎭 CHOOSE ACTIVE THEME & BUBBLE SKIN",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF56CCF2),
                            modifier = Modifier.padding(bottom = 10.dp)
                        )

                        val themesList = listOf(
                            Triple("theme_classic", "Classic Retro", "🔴 Classic Spheres | 🧱 Dark Brick Set"),
                            Triple("theme_neon", "Cyber Neon", "🌌 Radiant Laser Rings | 💎 Cyber Holograms"),
                            Triple("theme_cosmo", "Cosmic Gala", "🪐 Starry Nebulae Plan | 🚀 Parallax Shading"),
                            Triple("theme_candy", "Sweet Land", "🍬 Sweet Candies | 🧁 Dessert Clouds")
                        )

                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for ((id, name, desc) in themesList) {
                                val isSelected = id == equippedThemeId
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) Color(0xFF2F80ED).copy(alpha = 0.2f) else Color.White.copy(alpha = 0.04f))
                                        .border(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) Color(0xFF2F80ED) else Color.White.copy(alpha = 0.1f),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable { onThemeSelect(id) }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { onThemeSelect(id) },
                                        colors = RadioButtonDefaults.colors(
                                            selectedColor = Color(0xFF56CCF2),
                                            unselectedColor = Color.White.copy(alpha = 0.4f)
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = name.uppercase(),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = if (isSelected) Color(0xFF56CCF2) else Color.White
                                        )
                                        Text(
                                            text = desc,
                                            fontSize = 9.sp,
                                            color = Color.White.copy(alpha = 0.6f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Local Achievements List display section in 3D ledger frame
            item {
                Spacer(modifier = Modifier.height(8.dp))
                com.example.ui.components.ThreeDCard(
                    containerColor = Color.White.copy(alpha = 0.03f),
                    depthColor = Color.Black.copy(alpha = 0.4f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                ) {
                    Column {
                        Text(
                            text = "Achievements Progress",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFFBB6BD9),
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        achievements.forEach { ach ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ach.title,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = ach.description,
                                        fontSize = 10.sp,
                                        color = Color.White.copy(alpha = 0.6f)
                                    )
                                }

                                if (ach.isCompleted) {
                                    Surface(
                                        color = Color(0xFF27AE60).copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = "CLAIMED +${ach.rewardCoins} 🪙",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black,
                                            color = Color(0xFF27AE60),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                } else {
                                    val progress = (ach.currentValue.toFloat() / ach.targetValue).coerceIn(0f, 1f)
                                    Column(
                                        horizontalAlignment = Alignment.End,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        LinearProgressIndicator(
                                            progress = progress,
                                            color = Color(0xFF9B51E0),
                                            trackColor = Color.White.copy(alpha = 0.1f),
                                            modifier = Modifier
                                                .width(80.dp)
                                                .height(6.dp) // larger indicator height
                                                .clip(RoundedCornerShape(3.dp))
                                        )
                                        Text(
                                            text = "${ach.currentValue}/${ach.targetValue}",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White.copy(alpha = 0.7f)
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

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
