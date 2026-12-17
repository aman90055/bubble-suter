package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_state")
data class UserState(
    @PrimaryKey val uid: String = "local_player",
    val username: String = "BubbleXMaster",
    val avatar: String = "avatar_1",
    val coins: Int = 1000,
    val gems: Int = 100,
    val currentLevel: Int = 1,
    val stars: Int = 0,
    val isPremium: Boolean = false,
    val lastSpinTime: Long = 0,
    val lastDailyRewardTime: Long = 0,
    val consecutiveDailyRewards: Int = 0
)

@Entity(tableName = "level_data")
data class LevelData(
    @PrimaryKey val levelId: Int,
    val difficulty: String, // "Easy", "Medium", "Hard", "Boss"
    val requiredScore: Int,
    val stars: Int, // 0 to 3
    val mapData: String, // HexGrid representation (colors and initial powerups)
    val isUnlocked: Boolean,
    val isCompleted: Boolean,
    val highscore: Int = 0
)

@Entity(tableName = "leaderboard_player")
data class LeaderboardPlayer(
    @PrimaryKey val id: String,
    val username: String,
    val score: Int,
    val isPlayer: Boolean = false,
    val rank: Int = 0
)

@Entity(tableName = "achievements")
data class Achievement(
    @PrimaryKey val achievementId: String,
    val title: String,
    val description: String,
    val rewardCoins: Int,
    val isCompleted: Boolean = false,
    val currentValue: Int = 0,
    val targetValue: Int = 1
)

@Entity(tableName = "purchased_themes")
data class PurchasedTheme(
    @PrimaryKey val themeId: String,
    val name: String,
    val isEquipped: Boolean = false
)
