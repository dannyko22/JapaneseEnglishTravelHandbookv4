package com.japaneseenglishtravelhandbook.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.japaneseenglishtravelhandbook.R

/**
 * Policy-compliant interstitial manager: never shows on app launch/splash,
 * only at natural transition points after a cooldown of [showEveryNTransitions].
 */
class InterstitialAdManager(
    context: Context,
    private val showEveryNTransitions: Int = 5
) {
    private val appContext = context.applicationContext
    private val adUnitId = appContext.getString(R.string.admob_interstitial_unit_id)
    private var interstitialAd: InterstitialAd? = null
    private var isLoading = false
    private var transitionCount = 0

    fun preload() {
        if (adUnitId.isBlank() || isLoading || interstitialAd != null) return
        isLoading = true
        val request = AdRequest.Builder().build()
        InterstitialAd.load(
            appContext,
            adUnitId,
            request,
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialAd = ad
                    isLoading = false
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitialAd = null
                    isLoading = false
                }
            }
        )
    }

    fun onNaturalTransition(activity: Activity) {
        transitionCount++
        if (transitionCount < showEveryNTransitions) {
            preload()
            return
        }
        val ad = interstitialAd
        if (ad == null) {
            preload()
            return
        }
        transitionCount = 0
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                preload()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                interstitialAd = null
                preload()
            }
        }
        ad.show(activity)
    }
}
