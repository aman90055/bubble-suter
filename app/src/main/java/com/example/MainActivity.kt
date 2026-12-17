package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.PurchasedTheme
import com.example.ui.GameScreen
import com.example.ui.GameViewModel
import com.example.ui.components.*
import com.example.ui.screens.GamePlayScreen
import com.example.ui.screens.LevelSelectionScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.game.AudioManager
import com.example.game.HapticManager
import com.example.game.AdMobManager
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize tactile physical haptics and sync saved audio preferences
        HapticManager.init(applicationContext)
        val sharedPrefs = getSharedPreferences("bubble_shooter_prefs", MODE_PRIVATE)
        AudioManager.isBgmEnabled = sharedPrefs.getBoolean("bgm_enabled", false)
        AudioManager.isSfxEnabled = sharedPrefs.getBoolean("sfx_enabled", true)

        setContent {
            MyApplicationTheme {
                val viewModel: GameViewModel = viewModel()

                // Dialog and trigger states
                var showDailyDialog by remember { mutableStateOf(false) }
                var showSpinDialog by remember { mutableStateOf(false) }
                var showShopDialog by remember { mutableStateOf(false) }

                // Check and award daily first launch gift of the day
                val todayStr = remember {
                    val cal = java.util.Calendar.getInstance()
                    "${cal.get(java.util.Calendar.YEAR)}-${cal.get(java.util.Calendar.MONTH)}-${cal.get(java.util.Calendar.DAY_OF_MONTH)}"
                }
                LaunchedEffect(Unit) {
                    val lastLoginDate = sharedPrefs.getString("last_login_date", "")
                    if (lastLoginDate != todayStr) {
                        showDailyDialog = true
                        viewModel.grantDailyFirstLaunchGift()
                        sharedPrefs.edit().putString("last_login_date", todayStr).apply()
                    }
                }
                var showLeaderDialog by remember { mutableStateOf(false) }
                var showProfileDialog by remember { mutableStateOf(false) }
                var showAchievementsDialog by remember { mutableStateOf(false) }
                var showSettingsDialog by remember { mutableStateOf(false) }

                // Simulated MobAD dialog trigger state variables
                var showAdPlayerDialog by remember { mutableStateOf(false) }
                var adRewardType by remember { mutableStateOf("coins") }

                // Database states
                val userState by viewModel.userState.collectAsStateWithLifecycle()
                val levels by viewModel.levels.collectAsStateWithLifecycle()
                val leaderboardPlayers by viewModel.leaderboard.collectAsStateWithLifecycle()
                val achievements by viewModel.achievements.collectAsStateWithLifecycle()
                val purchasedThemes by viewModel.purchasedThemes.collectAsStateWithLifecycle()

                // Sourced from centralized BalanceProvider
                val balanceCoins by viewModel.balanceCoins.collectAsStateWithLifecycle()
                val balanceGems by viewModel.balanceGems.collectAsStateWithLifecycle()

                // Setup Active Customization theme
                val equippedThemeId = viewModel.equippedThemeId.value

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        Crossfade(
                            targetState = viewModel.currentScreen.value,
                            modifier = Modifier.fillMaxSize(),
                            label = "screen_navigation"
                        ) { screen ->
                            when (screen) {
                                 GameScreen.WELCOME -> {
                                     WelcomeScreen(
                                         userState = userState,
                                         achievements = achievements,
                                         coins = balanceCoins,
                                         gems = balanceGems,
                                         equippedThemeId = equippedThemeId,
                                         onThemeSelect = { themeId -> viewModel.selectTheme(themeId) },
                                         onPlayClassicClick = { viewModel.currentScreen.value = GameScreen.LEVEL_SELECTION },
                                         onPlayEndlessClick = { viewModel.startEndless() },
                                         onPlayDailyClick = { viewModel.startDailyChallenge() },
                                         onDailyRewardClick = { showDailyDialog = true },
                                         onLuckySpinClick = { showSpinDialog = true },
                                         onShopClick = { showShopDialog = true },
                                         onLeaderboardClick = { showLeaderDialog = true },
                                         onProfileClick = { showProfileDialog = true },
                                         onAchievementsClick = { showAchievementsDialog = true },
                                         onSettingsClick = { showSettingsDialog = true },
                                         onWatchAdClick = {
                                             viewModel.watchAdGrantCoins()
                                         }
                                     )
                                 }
                                GameScreen.LEVEL_SELECTION -> {
                                    LevelSelectionScreen(
                                        levels = levels,
                                        onBackClick = { viewModel.currentScreen.value = GameScreen.WELCOME },
                                        onLevelSelected = { levelId -> viewModel.startLevel(levelId) }
                                    )
                                }
                                GameScreen.GAME_PLAY -> {
                                    val engine = viewModel.activeGameEngine.value
                                    if (engine != null) {
                                        GamePlayScreen(
                                            gameEngine = engine,
                                            equippedThemeId = equippedThemeId,
                                            bombCount = viewModel.bombPowerUps.value,
                                            fireCount = viewModel.firePowerUps.value,
                                            lightningCount = viewModel.lightningPowerUps.value,
                                            rainbowCount = viewModel.rainbowPowerUps.value,
                                            freezeCount = viewModel.freezePowerUps.value,
                                            colorSwapCount = viewModel.colorSwapPowerUps.value,
                                            highScore = viewModel.activeLevelHighScore.value,
                                            isGameOver = viewModel.isGameOver.value,
                                            isGameSuccess = viewModel.isGameSuccess.value,
                                            starsEarned = viewModel.starsEarned.value,
                                            completedCoins = viewModel.gameCompletedCoins.value,
                                            onBackClick = { viewModel.currentScreen.value = GameScreen.WELCOME },
                                            onUsePowerUp = { power -> viewModel.usePowerUpInGame(power) },
                                            onNextLevelClick = {
                                                val nextId = viewModel.selectedLevelId.value + 1
                                                if (nextId <= 100) {
                                                    viewModel.startLevel(nextId)
                                                } else {
                                                    viewModel.currentScreen.value = GameScreen.WELCOME
                                                }
                                            },
                                            onRetryClick = {
                                                viewModel.restartCurrentMatch()
                                            },
                                            onWatchAdClick = {
                                                viewModel.watchAdGrantProjectiles()
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Achievement completed banner overlay with smooth floating transitions
                        val alert = viewModel.activeCompletionAlert.value
                        androidx.compose.animation.AnimatedVisibility(
                            visible = alert != null,
                            enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.slideInVertically(
                                initialOffsetY = { -it }
                            ),
                            exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.slideOutVertically(
                                targetOffsetY = { -it }
                            ),
                            modifier = Modifier.align(Alignment.TopCenter)
                        ) {
                            if (alert != null) {
                                LaunchedEffect(alert) {
                                    com.example.game.AudioManager.playGameComplete()
                                    delay(4000)
                                    viewModel.activeCompletionAlert.value = null
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    contentAlignment = androidx.compose.ui.Alignment.TopCenter
                                ) {
                                    com.example.ui.components.ThreeDCard(
                                        containerColor = Color(0xFF1E1332),
                                        depthColor = Color(0xFF0F071D),
                                        borderColor = Color(0xFFA855F7).copy(alpha = 0.5f),
                                        modifier = Modifier
                                            .fillMaxWidth(0.94f)
                                            .clickable { viewModel.activeCompletionAlert.value = null }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                                    .background(Color(0xFFF2C94C).copy(alpha = 0.15f))
                                                    .border(1.5.dp, Color(0xFFF2C94C), androidx.compose.foundation.shape.CircleShape),
                                                contentAlignment = androidx.compose.ui.Alignment.Center
                                            ) {
                                                Text("🏆", fontSize = 22.sp)
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "ACHIEVEMENT UNLOCKED!",
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = Color(0xFFBB6BD9),
                                                    letterSpacing = 1.sp
                                                )
                                                Text(
                                                    text = alert.title,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                                Text(
                                                    text = alert.description,
                                                    fontSize = 11.sp,
                                                    color = Color.White.copy(alpha = 0.7f)
                                                )
                                            }
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center,
                                                modifier = Modifier
                                                    .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(8.dp))
                                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                            ) {
                                                Text("GIFTS", fontSize = 8.sp, color = Color.White.copy(alpha = 0.5f), fontWeight = FontWeight.Bold)
                                                Text("+${alert.rewardCoins}🪙", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFF27AE60))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Dialog overlays rendering
                 if (showDailyDialog) {
                     DailyRewardsDialog(
                         userState = userState,
                         onDismissRequest = { showDailyDialog = false },
                         onClaimClick = { onClaimResult ->
                             viewModel.claimDailyReward { success, msg ->
                                 onClaimResult(success, msg)
                             }
                         }
                     )
                 }

                if (showSpinDialog) {
                    LuckySpinDialog(
                        onDismissRequest = { showSpinDialog = false },
                        onSpinTrigger = { viewModel.spinWheel() }
                    )
                }

                if (showShopDialog) {
                    val purchasedIds = purchasedThemes.map { it.themeId }
                    ShopDialog(
                        userState = userState,
                        purchasedThemeIds = purchasedIds,
                        onDismissRequest = { showShopDialog = false },
                        onPurchasePowerUp = { power -> viewModel.purchasePowerUp(power) },
                        onBuyTheme = { id, cost -> viewModel.buyTheme(id, cost) },
                        onUpgradePremium = { viewModel.upgradeToPremium() },
                        coins = balanceCoins,
                        gems = balanceGems
                    )
                }

                if (showLeaderDialog) {
                    LeaderboardSheet(
                        leaderboardPlayers = leaderboardPlayers,
                        onDismissRequest = { showLeaderDialog = false }
                    )
                }

                if (showProfileDialog) {
                    ProfileSheet(
                        userState = userState,
                        onDismissRequest = { showProfileDialog = false },
                        onSaveProfile = { name, avatar ->
                            viewModel.updateProfile(name, avatar)
                            showProfileDialog = false
                        }
                    )
                }

                if (showAchievementsDialog) {
                    AchievementsDialog(
                        achievements = achievements,
                        onDismissRequest = { showAchievementsDialog = false }
                    )
                }

                if (showSettingsDialog) {
                    SettingsDialog(
                        onDismissRequest = { showSettingsDialog = false }
                    )
                }

                if (showAdPlayerDialog) {
                    com.example.ui.components.AdPlayerDialog(
                        adRewardType = adRewardType,
                        onDismissRequest = { showAdPlayerDialog = false },
                        onAdCompleted = {
                            showAdPlayerDialog = false
                            if (adRewardType == "coins") {
                                viewModel.watchAdGrantCoins()
                            } else {
                                viewModel.watchAdGrantProjectiles()
                            }
                        }
                    )
                }
            }
        }
    }
}
