package com.example.ui

import android.app.Application
import android.content.Context
import com.example.game.BubbleColor
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.game.GameEngine
import com.example.game.PowerUpInventoryState
import com.example.game.PowerUpType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class GameScreen {
    WELCOME,
    LEVEL_SELECTION,
    GAME_PLAY
}

enum class GameMode {
    CLASSIC,
    ENDLESS,
    DAILY_CHALLENGE
}

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application, viewModelScope)
    val repository = GameRepository(database.gameDao())
    val balanceProvider = com.example.lib.providers.BalanceProvider.getInstance(repository, viewModelScope)

    val balanceCoins: StateFlow<Int> = balanceProvider.coins
    val balanceGems: StateFlow<Int> = balanceProvider.gems

    // App state
    var currentScreen = mutableStateOf(GameScreen.WELCOME)
    var activeMode = mutableStateOf(GameMode.CLASSIC)
    var selectedLevelId = mutableStateOf(1)

    // Reactive database states
    val userState: StateFlow<UserState?> = repository.userState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val levels: StateFlow<List<LevelData>> = repository.allLevels
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val leaderboard: StateFlow<List<LeaderboardPlayer>> = repository.leaderboard
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val achievements: StateFlow<List<Achievement>> = repository.achievements
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val purchasedThemes: StateFlow<List<PurchasedTheme>> = repository.purchasedThemes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active theme name
    var equippedThemeId = mutableStateOf("theme_classic")

    // Local Powerup Inventory backed by PowerUpInventoryState and persisted to SharedPreferences
    var powerUpInventory = mutableStateOf(PowerUpInventoryState())
    var bombPowerUps = mutableStateOf(3)
    var firePowerUps = mutableStateOf(2)
    var lightningPowerUps = mutableStateOf(1)
    var rainbowPowerUps = mutableStateOf(3)
    var freezePowerUps = mutableStateOf(2)
    var colorSwapPowerUps = mutableStateOf(2)

    // Game Engine instance
    var activeGameEngine = mutableStateOf<GameEngine?>(null)
    var activeLevelHighScore = mutableStateOf(0)
    var isGameOver = mutableStateOf(false)
    var isGameSuccess = mutableStateOf(false)
    var starsEarned = mutableStateOf(0)
    var gameCompletedCoins = mutableStateOf(0)

    // Newly earned achievement overlay notification state
    var activeCompletionAlert = mutableStateOf<Achievement?>(null)

    init {
        loadPowerUpInventory()

        // Try restoring saved game immediately on startup
        viewModelScope.launch(Dispatchers.Main) {
            checkAndLoadSavedGame()
        }

        // Observe themes to detect fitted one
        viewModelScope.launch {
            purchasedThemes.collect { themes ->
                val active = themes.find { it.isEquipped }
                if (active != null) {
                    equippedThemeId.value = active.themeId
                }
            }
        }

        // Check and insert new achievements if missing
        viewModelScope.launch(Dispatchers.IO) {
            ensureNewAchievementsAdded()
        }

        // Background loop to simulate live leaderboard updates and bots
        viewModelScope.launch(Dispatchers.IO) {
            // First time initializer sync
            FirestoreLeaderboardManager.initialize(application)
            if (FirestoreLeaderboardManager.isFirestoreEnabled) {
                val remotePlayers = FirestoreLeaderboardManager.fetchTopScores()
                if (remotePlayers.isNotEmpty()) {
                    repository.replaceLeaderboard(remotePlayers)
                }
            } else {
                // If offline, populate standard bots if empty
                fluctuateLeaderboardBots()
            }

            while (true) {
                delay(30000) // update every 30 seconds
                if (FirestoreLeaderboardManager.isFirestoreEnabled) {
                    val remotePlayers = FirestoreLeaderboardManager.fetchTopScores()
                    if (remotePlayers.isNotEmpty()) {
                        repository.replaceLeaderboard(remotePlayers)
                    }
                } else {
                    fluctuateLeaderboardBots()
                }
            }
        }
    }

    fun restartCurrentMatch() {
        when (activeMode.value) {
            GameMode.CLASSIC -> startLevel(selectedLevelId.value)
            GameMode.ENDLESS -> startEndless()
            GameMode.DAILY_CHALLENGE -> startDailyChallenge()
        }
    }

    fun startLevel(levelId: Int) {
        selectedLevelId.value = levelId
        activeMode.value = GameMode.CLASSIC
        viewModelScope.launch {
            val lvl = repository.getLevel(levelId)
            if (lvl != null) {
                activeLevelHighScore.value = lvl.highscore
                setupGameEngine(lvl.requiredScore, lvl.mapData)
                currentScreen.value = GameScreen.GAME_PLAY
            }
        }
    }

    fun startEndless() {
        activeMode.value = GameMode.ENDLESS
        val sharedPref = getApplication<Application>().getSharedPreferences("bubble_shooter_save", Context.MODE_PRIVATE)
        activeLevelHighScore.value = sharedPref.getInt("endless_high_score", 0)
        // Endless maps are dynamically generated with fully stocked rows
        val colorsStr = "RBGPOY"
        val endlessGrid = StringBuilder()
        for (row in 0 until 10) {
            val colsCount = if (row % 2 == 0) 8 else 7
            for (col in 0 until colsCount) {
                if (row < 5) {
                    endlessGrid.append(colorsStr.random())
                } else {
                    endlessGrid.append('.')
                }
            }
        }
        setupGameEngine(requiredScore = Int.MAX_VALUE, mapData = endlessGrid.toString())
        currentScreen.value = GameScreen.GAME_PLAY
    }

    fun startDailyChallenge() {
        activeMode.value = GameMode.DAILY_CHALLENGE
        val sharedPref = getApplication<Application>().getSharedPreferences("bubble_shooter_save", Context.MODE_PRIVATE)
        activeLevelHighScore.value = sharedPref.getInt("daily_high_score", 0)
        
        // Generate a deterministic daily board unique to each 24-hour cycle
        val calendar = java.util.Calendar.getInstance()
        val year = calendar.get(java.util.Calendar.YEAR)
        val dayOfYear = calendar.get(java.util.Calendar.DAY_OF_YEAR)
        val seed = (year * 1000 + dayOfYear).toLong()
        val dailyRandom = kotlin.random.Random(seed)
        
        val colors = listOf('R', 'B', 'G', 'Y', 'P', 'O')
        val powerups = listOf('X', 'F', 'L', 'W', 'I', 'S')
        val sb = java.lang.StringBuilder()
        for (row in 0 until 10) {
            val colsCount = if (row % 2 == 0) 8 else 7
            for (col in 0 until colsCount) {
                if (row < 5) {
                    val rand = dailyRandom.nextFloat()
                    val code = if (rand < 0.12f) {
                        powerups[dailyRandom.nextInt(powerups.size)]
                    } else {
                        colors[dailyRandom.nextInt(colors.size)]
                    }
                    sb.append(code)
                } else {
                    sb.append('.')
                }
            }
        }
        val dailyMap = sb.toString()
        setupGameEngine(requiredScore = 5000, mapData = dailyMap)
        currentScreen.value = GameScreen.GAME_PLAY
    }

    private fun setupGameEngine(requiredScore: Int, mapData: String) {
        isGameOver.value = false
        isGameSuccess.value = false
        starsEarned.value = 0
        gameCompletedCoins.value = 0

        val currentLvlId = selectedLevelId.value
        val computedDifficulty = when {
            currentLvlId % 10 == 0 -> "Boss"
            currentLvlId > 70 -> "Hard"
            currentLvlId > 30 -> "Medium"
            else -> "Easy"
        }

        activeGameEngine.value = GameEngine(
            gameId = "game_${System.currentTimeMillis()}",
            requiredScore = requiredScore,
            initialMap = mapData,
            onGameCompleted = { finalScore, stars, coins ->
                 звездыHandle(finalScore, stars, coins)
            },
            onGameOver = { finalScore ->
                gameLostHandle(finalScore)
            },
            levelId = currentLvlId,
            difficulty = computedDifficulty,
            onPowerUpEarned = { earnedType ->
                grantPowerUp(earnedType, 1)
            }
        )
    }

    private fun звездыHandle(score: Int, stars: Int, coins: Int) {
        starsEarned.value = stars
        gameCompletedCoins.value = coins
        isGameSuccess.value = true

        viewModelScope.launch {
            val state = repository.getUserStateDirect() ?: return@launch

            // 1. Credit rewards
            var newCoins = state.coins + coins
            val newStars = state.stars + stars

            // Unlock next level if classic mode
            var nextLvl = state.currentLevel
            if (activeMode.value == GameMode.CLASSIC) {
                val lvlId = selectedLevelId.value
                val lvl = repository.getLevel(lvlId)
                if (lvl != null) {
                    val newHigh = score.coerceAtLeast(lvl.highscore)
                    activeLevelHighScore.value = newHigh
                    repository.updateLevel(
                        lvl.copy(
                            isCompleted = true,
                            stars = stars.coerceAtLeast(lvl.stars),
                            highscore = newHigh
                        )
                    )
                }

                // Unlock next
                val nextLvlId = lvlId + 1
                val nextLvlData = repository.getLevel(nextLvlId)
                if (nextLvlData != null) {
                    repository.updateLevel(nextLvlData.copy(isUnlocked = true))
                    if (lvlId == state.currentLevel) {
                        nextLvl = nextLvlId
                    }
                }
            } else if (activeMode.value == GameMode.DAILY_CHALLENGE) {
                // Double rewards for daily challenge
                newCoins += 100
                triggerAchievementProgress("ach_lucky_spin", 1) // count as bonus
                val sharedPref = getApplication<Application>().getSharedPreferences("bubble_shooter_save", Context.MODE_PRIVATE)
                val currentHigh = sharedPref.getInt("daily_high_score", 0)
                if (score > currentHigh) {
                    sharedPref.edit().putInt("daily_high_score", score).apply()
                    activeLevelHighScore.value = score
                }
            }

            repository.saveUserState(
                state.copy(
                    coins = newCoins,
                    stars = newStars,
                    currentLevel = nextLvl
                )
            )

            // 2. Refresh leaderboard
            updatePlayerLeaderboardScore(score)

            // 3. Achievements checking
            val sessionPops = activeGameEngine.value?.bubblesPoppedInSession?.value ?: (score / 50)
            triggerAchievementProgress("ach_first_win", 1)
            triggerAchievementProgress("ach_stars_10", stars)
            triggerAchievementProgress("ach_pop_100", sessionPops)
            triggerAchievementProgress("ach_pop_500", sessionPops)
            triggerAchievementProgress("ach_pop_1000", sessionPops)
            triggerAchievementProgress("ach_clear_10", 1)
        }
    }

    private fun gameLostHandle(score: Int) {
        isGameOver.value = true
        val mode = activeMode.value
        if (mode == GameMode.ENDLESS || mode == GameMode.DAILY_CHALLENGE) {
            val key = if (mode == GameMode.ENDLESS) "endless_high_score" else "daily_high_score"
            val sharedPref = getApplication<Application>().getSharedPreferences("bubble_shooter_save", Context.MODE_PRIVATE)
            val currentHigh = sharedPref.getInt(key, 0)
            if (score > currentHigh) {
                sharedPref.edit().putInt(key, score).apply()
                activeLevelHighScore.value = score
            }
        } else if (mode == GameMode.CLASSIC) {
            viewModelScope.launch {
                val lvlId = selectedLevelId.value
                val lvl = repository.getLevel(lvlId)
                if (lvl != null && score > lvl.highscore) {
                    activeLevelHighScore.value = score
                    repository.updateLevel(lvl.copy(highscore = score))
                }
            }
        }
        viewModelScope.launch {
            updatePlayerLeaderboardScore(score)
        }
    }

    private suspend fun updatePlayerLeaderboardScore(score: Int) {
        val state = repository.getUserStateDirect() ?: return
        
        // 1. Maintain local Room database state first for fast offline operations
        val localRecord = LeaderboardPlayer(
            id = FirestoreLeaderboardManager.uniqueUserId,
            username = state.username,
            score = score,
            isPlayer = true
        )
        repository.saveLeaderboardPlayer(localRecord)

        // 2. Upload score to Firestore database if configured
        if (FirestoreLeaderboardManager.isFirestoreEnabled) {
            FirestoreLeaderboardManager.uploadScore(state.username, score)
            val remotePlayers = FirestoreLeaderboardManager.fetchTopScores()
            if (remotePlayers.isNotEmpty()) {
                repository.replaceLeaderboard(remotePlayers)
            }
        }
    }

    private fun syncPowerUpStatesFromInventory(inv: PowerUpInventoryState) {
        powerUpInventory.value = inv
        bombPowerUps.value = inv.bombCount
        firePowerUps.value = inv.fireCount
        lightningPowerUps.value = inv.lightningCount
        rainbowPowerUps.value = inv.rainbowCount
        freezePowerUps.value = inv.freezeCount
        colorSwapPowerUps.value = inv.colorSwapCount
    }

    private fun loadPowerUpInventory() {
        val sharedPref = getApplication<Application>().getSharedPreferences("bubble_shooter_save", Context.MODE_PRIVATE)
        val inv = PowerUpInventoryState(
            bombCount = sharedPref.getInt("inv_bomb", 3),
            fireCount = sharedPref.getInt("inv_fire", 2),
            lightningCount = sharedPref.getInt("inv_lightning", 1),
            rainbowCount = sharedPref.getInt("inv_rainbow", 3),
            freezeCount = sharedPref.getInt("inv_freeze", 2),
            colorSwapCount = sharedPref.getInt("inv_color_swap", 2)
        )
        syncPowerUpStatesFromInventory(inv)
    }

    private fun persistPowerUpInventory(inv: PowerUpInventoryState) {
        syncPowerUpStatesFromInventory(inv)
        val sharedPref = getApplication<Application>().getSharedPreferences("bubble_shooter_save", Context.MODE_PRIVATE)
        sharedPref.edit()
            .putInt("inv_bomb", inv.bombCount)
            .putInt("inv_fire", inv.fireCount)
            .putInt("inv_lightning", inv.lightningCount)
            .putInt("inv_rainbow", inv.rainbowCount)
            .putInt("inv_freeze", inv.freezeCount)
            .putInt("inv_color_swap", inv.colorSwapCount)
            .apply()
    }

    fun grantPowerUp(powerUpType: PowerUpType, count: Int = 1) {
        if (count <= 0) return
        val updated = powerUpInventory.value.withDelta(powerUpType, count)
        persistPowerUpInventory(updated)
    }

    // Spend local coins on powerups
    fun purchasePowerUp(powerUpType: PowerUpType) {
        viewModelScope.launch {
            val state = repository.getUserStateDirect() ?: return@launch
            if (state.coins >= powerUpType.costCoins) {
                repository.saveUserState(state.copy(coins = state.coins - powerUpType.costCoins))
                grantPowerUp(powerUpType, 1)
                triggerAchievementProgress("ach_buy_power", 1)
            }
        }
    }

    // Equipping or toggling powerups on launcher firing bubble
    fun usePowerUpInGame(powerUpType: PowerUpType): Boolean {
        val engine = activeGameEngine.value ?: return false
        if (engine.isBallFlying.value) return false

        val currentlyEquipped = engine.projectilePowerUp.value
        // If tapping the already-armed powerup, unequip it and refund to inventory
        if (currentlyEquipped == powerUpType) {
            engine.clearEquippedPowerUp()
            grantPowerUp(powerUpType, 1)
            return true
        }

        val currentInv = powerUpInventory.value
        if (!currentInv.hasAvailable(powerUpType)) {
            return false
        }

        // Refund previously armed powerup if switching directly between two powerups
        var updatedInv = if (currentlyEquipped != null) {
            currentInv.withDelta(currentlyEquipped, 1)
        } else {
            currentInv
        }

        updatedInv = updatedInv.withDelta(powerUpType, -1)
        persistPowerUpInventory(updatedInv)
        engine.equipPowerUp(powerUpType)
        return true
    }

    // Daily login claim with a precise result callback to show popup rewards and items
    fun claimDailyReward(onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val state = repository.getUserStateDirect() ?: return@launch
            val now = System.currentTimeMillis()
            val dayDiff = if (state.lastDailyRewardTime == 0L) 0L else (now - state.lastDailyRewardTime) / (1000 * 60 * 60 * 24)

            if (state.lastDailyRewardTime == 0L || dayDiff >= 1) {
                // If the elapsed day difference is < 2, the user has consecutively logged in (e.g. within 24-48 hrs of last claim)
                val nextStreak = if (dayDiff < 2 && state.lastDailyRewardTime != 0L) state.consecutiveDailyRewards + 1 else 1
                val streakMod = (nextStreak - 1) % 7 + 1

                val coinsReward = when (streakMod) {
                    1 -> 150
                    2 -> 250
                    3 -> 400
                    4 -> 600
                    5 -> 800
                    6 -> 1000
                    else -> 1500
                }
                val gemsReward = if (streakMod == 7) 50 else 5

                // Free Powerups reward based on consecutive daily milestone play
                var powerupBonusMsg = ""
                when (streakMod) {
                    5 -> {
                        grantPowerUp(PowerUpType.BOMB, 1)
                        powerupBonusMsg = " + 1 Bomb Bubble 💣"
                    }
                    6 -> {
                        grantPowerUp(PowerUpType.FIRE, 1)
                        powerupBonusMsg = " + 1 Fire Ball 🔥"
                    }
                    7 -> {
                        grantPowerUp(PowerUpType.RAINBOW, 1)
                        powerupBonusMsg = " + 1 Rainbow 🌈"
                    }
                }

                repository.saveUserState(
                    state.copy(
                        coins = state.coins + coinsReward,
                        gems = state.gems + gemsReward,
                        lastDailyRewardTime = now,
                        consecutiveDailyRewards = nextStreak
                    )
                )
                onResult(true, "Day $streakMod Claimed consecutive reward:+ $coinsReward 🪙, + $gemsReward 💎$powerupBonusMsg!")
            } else {
                onResult(false, "Check back tomorrow for the next consecutive login gift! 🎁")
            }
        }
    }

    // Free Lucky Wheel Spin
    fun spinWheel(): String {
        val prizes = listOf("200 Coins", "10 Gems", "1 Bomb Bubble", "1 Fire Bubble", "1 Freeze", "500 Coins", "2 Lightning", "FREE VIP theme")
        val luckyIdx = Random.nextInt(prizes.size)
        val selectedPrize = prizes[luckyIdx]

        viewModelScope.launch {
            val state = repository.getUserStateDirect() ?: return@launch
            var coinsAdd = 0
            var gemsAdd = 0
            when (luckyIdx) {
                0 -> coinsAdd = 200
                1 -> gemsAdd = 10
                2 -> grantPowerUp(PowerUpType.BOMB, 1)
                3 -> grantPowerUp(PowerUpType.FIRE, 1)
                4 -> grantPowerUp(PowerUpType.FREEZE, 1)
                5 -> coinsAdd = 500
                6 -> grantPowerUp(PowerUpType.LIGHTNING, 2)
                7 -> repository.purchaseTheme(PurchasedTheme("theme_neon", "Neon Cyberpunk", false))
            }

            repository.saveUserState(
                state.copy(
                    coins = state.coins + coinsAdd,
                    gems = state.gems + gemsAdd,
                    lastSpinTime = System.currentTimeMillis()
                )
            )

            triggerAchievementProgress("ach_lucky_spin", 1)
        }
        return selectedPrize
    }

    // Buy Themes
    fun buyTheme(themeId: String, costCoins: Int) {
        viewModelScope.launch {
            val state = repository.getUserStateDirect() ?: return@launch
            if (state.coins >= costCoins) {
                repository.saveUserState(state.copy(coins = state.coins - costCoins))
                repository.purchaseTheme(
                    PurchasedTheme(
                        themeId = themeId,
                        name = when (themeId) {
                            "theme_neon" -> "Neon Cyberpunk"
                            "theme_cosmo" -> "Cosmic Gala"
                            "theme_candy" -> "Sweet Land"
                            else -> "Purchased Theme"
                        },
                        isEquipped = false
                    )
                )
            }
        }
    }

    fun selectTheme(themeId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val allThemes = listOf("theme_classic", "theme_neon", "theme_cosmo", "theme_candy")
            for (id in allThemes) {
                val t = PurchasedTheme(
                    themeId = id,
                    name = when (id) {
                        "theme_neon" -> "Neon Cyberpunk"
                        "theme_cosmo" -> "Cosmic Gala"
                        "theme_candy" -> "Sweet Land"
                        else -> "Classic Retro"
                    },
                    isEquipped = id == themeId
                )
                repository.purchaseTheme(t)
            }
            equippedThemeId.value = themeId
        }
    }

    fun upgradeToPremium() {
        viewModelScope.launch {
            val state = repository.getUserStateDirect() ?: return@launch
            repository.saveUserState(
                state.copy(
                    isPremium = true,
                    coins = state.coins + 5000,
                    gems = state.gems + 500
                )
            )
        }
    }

    // Trigger update of user profile
    fun updateProfile(newName: String, newAvatar: String) {
        viewModelScope.launch {
            val state = repository.getUserStateDirect() ?: return@launch
            repository.saveUserState(state.copy(username = newName, avatar = newAvatar))
        }
    }

    // Fluctuating leaderboards for bots to make them active
    private suspend fun fluctuateLeaderboardBots() {
        val bots = listOf(
            LeaderboardPlayer("bot_1", "BubblePopper99", 25400 + Random.nextInt(-500, 1000)),
            LeaderboardPlayer("bot_2", "PopKing_Pro", 21200 + Random.nextInt(-400, 1200)),
            LeaderboardPlayer("bot_3", "CandyShoter", 18900 + Random.nextInt(-200, 800)),
            LeaderboardPlayer("bot_4", "LaserAimBot", 16500 + Random.nextInt(-300, 900)),
            LeaderboardPlayer("bot_5", "FlameSpitter", 14300 + Random.nextInt(-200, 600)),
            LeaderboardPlayer("bot_6", "RainbowSlinger", 12100 + Random.nextInt(100, 700)),
            LeaderboardPlayer("bot_7", "EchoSphere", 9800 + Random.nextInt(-50, 500)),
            LeaderboardPlayer("bot_8", "PixelBlaster", 7600 + Random.nextInt(-200, 400)),
            LeaderboardPlayer("bot_9", "NovaBurst", 5400 + Random.nextInt(100, 300)),
            LeaderboardPlayer("bot_10", "DrizzleBubble", 3200 + Random.nextInt(-100, 200))
        )
        database.gameDao().insertLeaderboardPlayers(bots)
    }

    private suspend fun ensureNewAchievementsAdded() {
        try {
            val dao = database.gameDao()
            val existing = dao.getAllAchievementsFlow().first()
            val ids = existing.map { it.achievementId }
            val toAdd = mutableListOf<Achievement>()
            if ("ach_pop_1000" !in ids) {
                toAdd.add(Achievement("ach_pop_1000", "Bubble Overlord", "Pop 1000 bubbles total", 1000, false, 0, 1000))
            }
            if ("ach_clear_10" !in ids) {
                toAdd.add(Achievement("ach_clear_10", "Elite Conqueror", "Clear 10 levels", 800, false, 0, 10))
            }
            if ("ach_combo_5" !in ids) {
                toAdd.add(Achievement("ach_combo_5", "Combo Slinger", "Achieve a 5-combo streak in match", 200, false, 0, 5))
            }
            if (toAdd.isNotEmpty()) {
                dao.insertAchievements(toAdd)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun triggerAchievementProgress(achievementId: String, increment: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val dao = database.gameDao()
                val existing = dao.getAllAchievementsFlow().first()
                val target = existing.find { it.achievementId == achievementId }
                if (target != null) {
                    if (target.isCompleted) return@launch
                    val newValue = target.currentValue + increment
                    val nowCompleted = newValue >= target.targetValue
                    val updated = target.copy(
                        currentValue = newValue,
                        isCompleted = nowCompleted
                    )
                    dao.updateAchievement(updated)
                    if (nowCompleted) {
                        viewModelScope.launch(Dispatchers.Main) {
                            activeCompletionAlert.value = updated
                        }
                        val state = dao.getUserState()
                        if (state != null) {
                            dao.insertUserState(state.copy(coins = state.coins + target.rewardCoins))
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun grantDailyFirstLaunchGift() {
        viewModelScope.launch {
            delay(1000)
            val state = repository.getUserStateDirect()
            if (state != null) {
                repository.saveUserState(state.copy(coins = state.coins + 500))
            }
            // Reward bonus powerups on daily first launch
            grantPowerUp(PowerUpType.BOMB, 1)
            grantPowerUp(PowerUpType.RAINBOW, 1)
        }
    }

    fun watchAdGrantCoins() {
        viewModelScope.launch {
            val state = repository.getUserStateDirect()
            if (state != null) {
                repository.saveUserState(state.copy(coins = state.coins + 350))
            }
        }
    }

    fun watchAdGrantProjectiles() {
        viewModelScope.launch {
            val engine = activeGameEngine.value ?: return@launch
            engine.remainingBalls.value += 5
            isGameOver.value = false
        }
    }

    fun saveCurrentGameState() {
        val engine = activeGameEngine.value ?: return
        if (isGameOver.value || isGameSuccess.value) {
            clearSavedGameState()
            return
        }
        val sharedPref = getApplication<Application>().getSharedPreferences("bubble_shooter_save", Context.MODE_PRIVATE)
        sharedPref.edit().apply {
            putBoolean("contains_saved_game", true)
            putString("game_id", engine.gameId)
            putInt("required_score", engine.requiredScore)
            putInt("level_id", engine.levelId)
            putString("difficulty", engine.difficulty)
            putString("mode", activeMode.value.name)
            putInt("score", engine.currentScore.value)
            putInt("remaining_balls", engine.remainingBalls.value)
            putString("grid_data", engine.serializeGrid())
            putString("projectile_color", engine.projectileColor.value?.name ?: "")
            putString("projectile_powerup", engine.projectilePowerUp.value?.name ?: "")
            putString("next_projectile_color", engine.nextProjectileColor.value.name)
            putString("next_projectile_powerup", engine.nextProjectilePowerUp.value?.name ?: "")
            putFloat("descent_timer", engine.descentTimerMillis.value)
            apply()
        }
    }

    fun clearSavedGameState() {
        val sharedPref = getApplication<Application>().getSharedPreferences("bubble_shooter_save", Context.MODE_PRIVATE)
        sharedPref.edit().apply {
            putBoolean("contains_saved_game", false)
            remove("game_id")
            remove("required_score")
            remove("level_id")
            remove("difficulty")
            remove("mode")
            remove("score")
            remove("remaining_balls")
            remove("grid_data")
            remove("projectile_color")
            remove("projectile_powerup")
            remove("next_projectile_color")
            remove("next_projectile_powerup")
            remove("descent_timer")
            apply()
        }
    }

    fun checkAndLoadSavedGame(): Boolean {
        val sharedPref = getApplication<Application>().getSharedPreferences("bubble_shooter_save", Context.MODE_PRIVATE)
        if (!sharedPref.getBoolean("contains_saved_game", false)) {
            return false
        }
        try {
            val gameId = sharedPref.getString("game_id", "game_restored") ?: "game_restored"
            val requiredScore = sharedPref.getInt("required_score", 1000)
            val levelId = sharedPref.getInt("level_id", 1)
            val difficulty = sharedPref.getString("difficulty", "Easy") ?: "Easy"
            val modeStr = sharedPref.getString("mode", GameMode.CLASSIC.name) ?: GameMode.CLASSIC.name
            val mode = GameMode.valueOf(modeStr)
            val score = sharedPref.getInt("score", 0)
            val remainingBalls = sharedPref.getInt("remaining_balls", 30)
            val gridData = sharedPref.getString("grid_data", "") ?: ""
            
            val projColorStr = sharedPref.getString("projectile_color", "") ?: ""
            val projPowerStr = sharedPref.getString("projectile_powerup", "") ?: ""
            val nextProjColorStr = sharedPref.getString("next_projectile_color", "") ?: ""
            val nextProjPowerStr = sharedPref.getString("next_projectile_powerup", "") ?: ""
            val descentTimer = sharedPref.getFloat("descent_timer", 0f)

            selectedLevelId.value = levelId
            activeMode.value = mode
            
            isGameOver.value = false
            isGameSuccess.value = false
            starsEarned.value = 0
            gameCompletedCoins.value = 0

            val engine = GameEngine(
                gameId = gameId,
                requiredScore = requiredScore,
                initialMap = "", // We will populate grid below manually
                onGameCompleted = { finalScore, stars, coins ->
                     звездыHandle(finalScore, stars, coins)
                },
                onGameOver = { finalScore ->
                    gameLostHandle(finalScore)
                },
                levelId = levelId,
                difficulty = difficulty,
                onPowerUpEarned = { earnedType ->
                    grantPowerUp(earnedType, 1)
                }
            )
            
            // Re-populate the exact saved grid
            engine.grid.clear()
            var charIdx = 0
            for (row in 0 until GameEngine.MAX_ROWS) {
                val colsCount = if (row % 2 == 0) 8 else 7
                for (col in 0 until colsCount) {
                    if (charIdx < gridData.length) {
                        val code = gridData[charIdx]
                        val bubbleCell = com.example.game.BubbleCell(row, col)
                        val color = BubbleColor.fromChar(code)
                        if (color != null) {
                            bubbleCell.color = color
                        } else {
                            val power = PowerUpType.fromChar(code)
                            if (power != null) {
                                bubbleCell.powerUp = power
                            }
                        }
                        engine.grid["${row}_${col}"] = bubbleCell
                        charIdx++
                    }
                }
            }

            // Restore states in engine
            engine.currentScore.value = score
            engine.remainingBalls.value = remainingBalls
            engine.projectileColor.value = if (projColorStr.isNotEmpty()) BubbleColor.valueOf(projColorStr) else null
            engine.projectilePowerUp.value = if (projPowerStr.isNotEmpty()) PowerUpType.valueOf(projPowerStr) else null
            engine.nextProjectileColor.value = if (nextProjColorStr.isNotEmpty()) BubbleColor.valueOf(nextProjColorStr) else BubbleColor.random()
            engine.nextProjectilePowerUp.value = if (nextProjPowerStr.isNotEmpty()) PowerUpType.valueOf(nextProjPowerStr) else null
            engine.descentTimerMillis.value = descentTimer
            engine.descentProgressFraction.value = (1f - (descentTimer / engine.maxDescentCooldownMillis)).coerceIn(0f, 1f)
            
            engine.recalculatePrediction()

            activeGameEngine.value = engine
            currentScreen.value = GameScreen.GAME_PLAY
            return true
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }
}
