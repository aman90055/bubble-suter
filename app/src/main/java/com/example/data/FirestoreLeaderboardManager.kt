package com.example.data

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Manages real-time global high scores with Google Firebase Cloud Firestore.
 * Automatically falls back to local database persistence if no google-services.json is configured.
 */
object FirestoreLeaderboardManager {
    private const val TAG = "FirestoreLeaderboard"
    var isFirestoreEnabled = false
        private set
    private var db: FirebaseFirestore? = null
    var uniqueUserId: String = "local_player_score"
        private set

    fun initialize(context: Context) {
        try {
            val sharedPrefs = context.applicationContext.getSharedPreferences("bubble_shooter_prefs", Context.MODE_PRIVATE)
            var uid = sharedPrefs.getString("user_leaderboard_uid", null)
            if (uid == null) {
                uid = "player_" + java.util.UUID.randomUUID().toString().take(8)
                sharedPrefs.edit().putString("user_leaderboard_uid", uid).apply()
            }
            uniqueUserId = uid

            // Check if Firebase is initialized. In typical packaging, FirebaseInitProvider
            // handles this. If google-services.json is missing, getApps() is empty or throws.
            val apps = FirebaseApp.getApps(context)
            if (apps.isNotEmpty()) {
                db = FirebaseFirestore.getInstance()
                isFirestoreEnabled = true
                Log.i(TAG, "Firestore Leaderboard initialized successfully inside application environment.")
            } else {
                Log.w(TAG, "Firebase is not initialized. Running in local SQLite offline mode.")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize Firestore: ${e.message}. Running in local SQLite offline mode.")
        }
    }

    suspend fun uploadScore(username: String, score: Int) = withContext(Dispatchers.IO) {
        if (!isFirestoreEnabled || db == null) {
            Log.d(TAG, "Firestore is disabled. Local Room DB active.")
            return@withContext
        }

        try {
            val playerRef = db!!.collection("leaderboard").document(uniqueUserId)
            val data = mapOf(
                "username" to username,
                "score" to score,
                "timestamp" to System.currentTimeMillis()
            )
            playerRef.set(data).await()
            Log.i(TAG, "Uploaded top score ($score) successfully to Firestore cloud database under ID: $uniqueUserId.")
        } catch (e: Exception) {
            Log.e(TAG, "Error uploading score to Firestore: ${e.message}")
        }
    }

    suspend fun fetchTopScores(): List<LeaderboardPlayer> = withContext(Dispatchers.IO) {
        if (!isFirestoreEnabled || db == null) {
            Log.d(TAG, "Firestore is disabled. Local Room DB active.")
            return@withContext emptyList()
        }

        try {
            Log.d(TAG, "Fetching top 10 scores from Firestore leaderboard...")
            val snapshot = db!!.collection("leaderboard")
                .orderBy("score", Query.Direction.DESCENDING)
                .limit(10)
                .get()
                .await()

            val list = mutableListOf<LeaderboardPlayer>()
            var positionIdx = 1
            for (doc in snapshot.documents) {
                val name = doc.getString("username") ?: "Pro Player"
                val sc = doc.getLong("score")?.toInt() ?: 0
                val id = doc.id
                list.add(
                    LeaderboardPlayer(
                        id = id,
                        username = name,
                        score = sc,
                        isPlayer = id == uniqueUserId,
                        rank = positionIdx++
                    )
                )
            }
            return@withContext list
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching scores from Firestore: ${e.message}")
            return@withContext emptyList()
        }
    }
}
