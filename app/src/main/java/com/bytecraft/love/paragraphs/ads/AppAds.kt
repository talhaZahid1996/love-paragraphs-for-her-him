package com.bytecraft.love.paragraphs.ads

import android.app.Activity
import com.bytecraft.love.paragraphs.BuildConfig
import com.bytecraft.monetization.AdsSdk
import com.bytecraft.monetization.ConsentGate
import com.bytecraft.monetization.InterstitialSlot

/**
 * App-side ad facade: consent + SDK start, and the session's Reader-exit interstitial.
 * Ad unit IDs come only from BuildConfig (defined once in app/build.gradle.kts).
 */
object AppAds {
    val readerExitPolicy = ReaderExitInterstitialPolicy()
    val readerExitInterstitial by lazy { InterstitialSlot(BuildConfig.AD_UNIT_READER_EXIT_INTERSTITIAL) }

    /** Called from the launcher screen; never blocks it. */
    fun start(activity: Activity) {
        ConsentGate.gather(activity) {
            AdsSdk.initializeOnce(
                context = activity.applicationContext,
                adMobAppId = BuildConfig.ADMOB_APP_ID,
                disableNativeValidator = BuildConfig.DEBUG
            )
        }
    }

    fun onCopyOrShare() {
        readerExitPolicy.onCopyOrShare()
        if (readerExitPolicy.shouldPreload()) readerExitInterstitial.preload()
    }

    /**
     * Leaving the Reader: shows the interstitial when the policy allows and an ad is ready, then
     * runs [leave]; otherwise runs [leave] at once.
     */
    fun leaveReader(activity: Activity, returningToTopicList: Boolean, leave: () -> Unit) {
        if (readerExitPolicy.shouldShowOnExit(returningToTopicList) && readerExitInterstitial.isReady) {
            val shown = readerExitInterstitial.show(activity) { leave() }
            if (shown) {
                readerExitPolicy.onShown()
                return
            }
        }
        leave()
    }
}
