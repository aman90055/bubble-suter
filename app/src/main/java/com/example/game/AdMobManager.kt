package com.example.game

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback

object AdMobManager {
    private const val TAG = "AdMobManager"
    
    // AdMob configuration from user specifications
    const val REWARDED_INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-4830449684268109/6491141329"

    private var rewardedInterstitialAd: RewardedInterstitialAd? = null
    var isInitialized = false
        private set

    fun initialize(context: Context) {
        if (isInitialized) return
        try {
            MobileAds.initialize(context) { status ->
                isInitialized = true
                Log.d(TAG, "AdMob successfully initialized.")
                loadRewardedInterstitial(context)
            }
        } catch (e: Exception) {
            Log.e(TAG, "AdMob failed to initialize: ${e.message}")
        }
    }

    fun loadRewardedInterstitial(context: Context) {
        val adRequest = AdRequest.Builder().build()
        try {
            RewardedInterstitialAd.load(
                context,
                REWARDED_INTERSTITIAL_AD_UNIT_ID,
                adRequest,
                object : RewardedInterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedInterstitialAd) {
                        rewardedInterstitialAd = ad
                        Log.d(TAG, "Rewarded interstitial ad loaded successfully.")
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        rewardedInterstitialAd = null
                        Log.e(TAG, "Rewarded interstitial ad failed to load: Code=${error.code}, Msg=${error.message}")
                    }
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Exception loading ad: ${e.message}")
        }
    }

    fun showRewardedInterstitial(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onAdDismissed: () -> Unit
    ) {
        val ad = rewardedInterstitialAd
        if (ad != null) {
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    Log.d(TAG, "Ad dismissed.")
                    rewardedInterstitialAd = null
                    // Preload next ad
                    loadRewardedInterstitial(activity)
                    onAdDismissed()
                }

                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    Log.e(TAG, "Ad failed to show: ${error.message}")
                    rewardedInterstitialAd = null
                    loadRewardedInterstitial(activity)
                    onAdDismissed() // Fail-safe fallback to allow dialog closure
                }
            }
            ad.show(activity) { rewardItem ->
                Log.d(TAG, "Ad reward claimed: ${rewardItem.amount} ${rewardItem.type}")
                onRewardEarned()
            }
        } else {
            Log.w(TAG, "Ad was not preloaded yet. Initializing safe simulated fallback.")
            loadRewardedInterstitial(activity)
            // Call onRewardEarned and onAdDismissed as safe fallback for test run sandbox
            onRewardEarned()
            onAdDismissed()
        }
    }
    
    fun isAdReady(): Boolean = rewardedInterstitialAd != null
}
