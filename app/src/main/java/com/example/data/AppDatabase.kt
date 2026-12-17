package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.random.Random

@Database(
    entities = [
        UserState::class,
        LevelData::class,
        LeaderboardPlayer::class,
        Achievement::class,
        PurchasedTheme::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "bubble_shooter_pro_db"
                )
                .addCallback(DatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class DatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    populateDatabase(database.gameDao())
                }
            }
        }

        private suspend fun populateDatabase(dao: GameDao) {
            // 1. Initial User
            dao.insertUserState(UserState())

            // 2. Prepopulate 100 levels
            val levels = mutableListOf<LevelData>()
            val colorsList = listOf('R', 'B', 'G', 'Y', 'P', 'O')
            val random = Random(42) // Seeded for reproducibility

            for (i in 1..100) {
                val difficulty = when {
                    i % 10 == 0 -> "Boss"
                    i > 70 -> "Hard"
                    i > 30 -> "Medium"
                    else -> "Easy"
                }

                val rows = when (difficulty) {
                    "Easy" -> 4
                    "Medium" -> 5
                    "Hard" -> 6
                    "Boss" -> 7
                    else -> 4
                }

                val gridBuilder = StringBuilder()
                val activeColorsCount = when (difficulty) {
                    "Easy" -> 3
                    "Medium" -> 4
                    "Hard" -> 5
                    "Boss" -> 6
                    else -> 3
                }
                val availableColors = colorsList.take(activeColorsCount)

                // 8 columns wide, say 10 rows total capacity
                for (row in 0 until 10) {
                    for (col in 0 until 8) {
                        if (row < rows) {
                            // High level has more cluster patterns or randomly matching adjacents
                            // Introduce some powers at chance
                            val chance = random.nextFloat()
                            when {
                                chance < 0.04f && difficulty != "Easy" -> {
                                    val power = listOf('X', 'F', 'L').random(random)
                                    gridBuilder.append(power)
                                }
                                else -> {
                                    // Row-based color similarity pattern
                                    val colorIndex = (row + col / 2) % availableColors.size
                                    gridBuilder.append(availableColors[colorIndex])
                                }
                            }
                        } else {
                            gridBuilder.append('.')
                        }
                    }
                }

                val scoreReq = 500 + i * 250
                levels.add(
                    LevelData(
                        levelId = i,
                        difficulty = difficulty,
                        requiredScore = scoreReq,
                        stars = 0,
                        mapData = gridBuilder.toString(),
                        isUnlocked = i == 1,
                        isCompleted = false
                    )
                )
            }
            dao.insertLevels(levels)

            // 3. Prepopulate leaderboard player bots to make it engaging
            val bots = listOf(
                LeaderboardPlayer("bot_1", "BubblePopper99", 25400, false, 1),
                LeaderboardPlayer("bot_2", "PopKing_Pro", 21200, false, 2),
                LeaderboardPlayer("bot_3", "CandyShoter", 18900, false, 3),
                LeaderboardPlayer("bot_4", "LaserAimBot", 16500, false, 4),
                LeaderboardPlayer("bot_5", "FlameSpitter", 14300, false, 5),
                LeaderboardPlayer("bot_6", "RainbowSlinger", 12100, false, 6),
                LeaderboardPlayer("bot_7", "EchoSphere", 9800, false, 7),
                LeaderboardPlayer("bot_8", "PixelBlaster", 7600, false, 8),
                LeaderboardPlayer("bot_9", "NovaBurst", 5400, false, 9),
                LeaderboardPlayer("bot_10", "DrizzleBubble", 3200, false, 10)
            )
            dao.insertLeaderboardPlayers(bots)

            // 4. Prepopulate achievements
            val initialAchievements = listOf(
                Achievement("ach_first_win", "First Victory", "Complete Level 1", 100, false, 0, 1),
                Achievement("ach_stars_10", "Star Collector", "Earn 10 stars total", 250, false, 0, 10),
                Achievement("ach_pop_100", "Bubble Slayer", "Pop 100 bubbles total", 150, false, 0, 100),
                Achievement("ach_pop_500", "Grand Popmaster", "Pop 500 bubbles total", 500, false, 0, 500),
                Achievement("ach_lucky_spin", "Fortune Wheel", "Spin the Lucky Wheel 3 times", 100, false, 0, 3),
                Achievement("ach_buy_power", "Armory Trader", "Purchase any powerup from the Shop", 150, false, 0, 1)
            )
            dao.insertAchievements(initialAchievements)

            // 5. Themes default
            val defaultThemes = listOf(
                PurchasedTheme("theme_classic", "Classic Retro", true),
                PurchasedTheme("theme_neon", "Neon Cyberpunk", false),
                PurchasedTheme("theme_cosmo", "Cosmic Gala", false),
                PurchasedTheme("theme_candy", "Sweet Land", false)
            )
            for (t in defaultThemes) {
                dao.insertTheme(t)
            }
        }
    }
}
