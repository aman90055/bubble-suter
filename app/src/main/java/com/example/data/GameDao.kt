package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    // User State
    @Query("SELECT * FROM user_state WHERE uid = :uid LIMIT 1")
    fun getUserStateFlow(uid: String = "local_player"): Flow<UserState?>

    @Query("SELECT * FROM user_state WHERE uid = :uid LIMIT 1")
    suspend fun getUserState(uid: String = "local_player"): UserState?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserState(userState: UserState)

    // Levels
    @Query("SELECT * FROM level_data ORDER BY levelId ASC")
    fun getAllLevelsFlow(): Flow<List<LevelData>>

    @Query("SELECT * FROM level_data WHERE levelId = :levelId LIMIT 1")
    suspend fun getLevel(levelId: Int): LevelData?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLevels(levels: List<LevelData>)

    @Update
    suspend fun updateLevel(level: LevelData)

    // Leaderboard
    @Query("SELECT * FROM leaderboard_player ORDER BY score DESC")
    fun getLeaderboardFlow(): Flow<List<LeaderboardPlayer>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLeaderboardPlayers(players: List<LeaderboardPlayer>)

    @Query("DELETE FROM leaderboard_player")
    suspend fun clearLeaderboard()

    // Achievements
    @Query("SELECT * FROM achievements ORDER BY achievementId ASC")
    fun getAllAchievementsFlow(): Flow<List<Achievement>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAchievements(achievements: List<Achievement>)

    @Update
    suspend fun updateAchievement(achievement: Achievement)

    // Purchased Themes
    @Query("SELECT * FROM purchased_themes")
    fun getPurchasedThemesFlow(): Flow<List<PurchasedTheme>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTheme(theme: PurchasedTheme)

    @Update
    suspend fun updateTheme(theme: PurchasedTheme)
}
