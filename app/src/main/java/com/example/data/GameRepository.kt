package com.example.data

import kotlinx.coroutines.flow.Flow

class GameRepository(private val gameDao: GameDao) {

    // User state flows
    val userState: Flow<UserState?> = gameDao.getUserStateFlow()

    suspend fun getUserStateDirect(): UserState? = gameDao.getUserState()

    suspend fun saveUserState(userState: UserState) = gameDao.insertUserState(userState)

    // Levels
    val allLevels: Flow<List<LevelData>> = gameDao.getAllLevelsFlow()

    suspend fun getLevel(levelId: Int): LevelData? = gameDao.getLevel(levelId)

    suspend fun updateLevel(level: LevelData) = gameDao.updateLevel(level)

    // Leaderboards
    val leaderboard: Flow<List<LeaderboardPlayer>> = gameDao.getLeaderboardFlow()

    suspend fun replaceLeaderboard(players: List<LeaderboardPlayer>) {
        gameDao.clearLeaderboard()
        gameDao.insertLeaderboardPlayers(players)
    }

    suspend fun saveLeaderboardPlayer(player: LeaderboardPlayer) {
        val players = listOf(player)
        gameDao.insertLeaderboardPlayers(players)
    }

    // Achievements
    val achievements: Flow<List<Achievement>> = gameDao.getAllAchievementsFlow()

    suspend fun updateAchievement(achievement: Achievement) = gameDao.updateAchievement(achievement)

    suspend fun incrementAchievementProgress(id: String, inc: Int) {
        val list = mutableListOf<Achievement>()
        // To be updated directly inside ViewModel where scope is available
    }

    // Themes
    val purchasedThemes: Flow<List<PurchasedTheme>> = gameDao.getPurchasedThemesFlow()

    suspend fun purchaseTheme(theme: PurchasedTheme) = gameDao.insertTheme(theme)

    suspend fun equipTheme(themeId: String) {
        // Will be updated directly inside ViewModel
    }
}
