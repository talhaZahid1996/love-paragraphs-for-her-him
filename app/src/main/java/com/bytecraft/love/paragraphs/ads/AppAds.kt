package com.bytecraft.love.paragraphs.ads

import com.bytecraft.love.paragraphs.analytics.FirebaseConsentMode
import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import com.bytecraft.love.paragraphs.BuildConfig
import com.bytecraft.love.paragraphs.ui.AdGateDialog
import com.bytecraft.monetization.AdsSdk
import com.bytecraft.monetization.AppOpenSlot
import com.bytecraft.monetization.ConsentGate
import com.bytecraft.monetization.InterstitialSlot

/**
 * App-side ad facade: UMP consent + SDK start (once per process), the Splash App Open ad, and the
 * session's single interstitial on the For Her / For Him switch, behind the "Ad is loading" dialog.
 * Topic-list natives live in TopicActivity. There are no other placements.
 * Ad unit IDs come only from BuildConfig (defined once in app/build.gradle.kts).
 */
object AppAds {
    private const val POLL_MS = 100L

    val audienceSwitchGate = OncePerSessionGate()
    val audienceSwitchInterstitial by lazy { InterstitialSlot(BuildConfig.AD_UNIT_AUDIENCE_SWITCH_INTERSTITIAL) }
    val splashAppOpen by lazy { AppOpenSlot(BuildConfig.AD_UNIT_SPLASH_APP_OPEN) }

    private var consentStarted = false
    private val main = Handler(Looper.getMainLooper())

    /**
     * Runs UMP once per process (Splash, or Home after a process restore). Ads are initialised only
     * when UMP allows them; [listener] follows this call's progress.
     */
    fun start(activity: Activity, listener: ConsentGate.Listener = object : ConsentGate.Listener {}) {
        if (consentStarted) {
            listener.onComplete(ConsentGate.canRequestAds(activity))
            return
        }
        consentStarted = true
        val appContext = activity.applicationContext
        ConsentGate.gather(activity, object : ConsentGate.Listener {
            override fun onAdsAllowed() {
                FirebaseConsentMode.apply(appContext)
                AdsSdk.initializeOnce(appContext, BuildConfig.ADMOB_APP_ID, disableNativeValidator = BuildConfig.DEBUG)
                listener.onAdsAllowed()
            }

            override fun onFormRequired() = listener.onFormRequired()

            override fun onComplete(canRequestAds: Boolean) {
                FirebaseConsentMode.apply(appContext)
                listener.onComplete(canRequestAds)
            }
        })
    }

    /** Home: loads the switch interstitial early (once ads are allowed) unless this session already used it. */
    fun preloadAudienceSwitchInterstitial() {
        if (!audienceSwitchGate.used) audienceSwitchInterstitial.preload()
    }

    /**
     * After the For Her / For Him switch (already applied): the session's one interstitial. The full-screen
     * "Ad is loading" dialog opens first ([AdTimings.gate]: at least 0.7 s, at most 6 s); the ad shows once
     * loaded, otherwise the dialog closes without it. Never blocks: the switch itself is done before this.
     */
    /** True while a full-screen ad (interstitial or App Open) is on screen. Prompts never open over one. */
    val isFullscreenAdShowing: Boolean
        get() = audienceSwitchInterstitial.isShowing || splashAppOpen.isShowing

    fun onAudienceSwitched(activity: AppCompatActivity) {
        if (!ConsentGate.canRequestAds(activity) || AdGateDialog.isShowing(activity)) return
        if (!audienceSwitchGate.tryClaim()) return
        if (!AdGateDialog.show(activity)) return
        val slot = audienceSwitchInterstitial
        slot.preload()
        val startedAt = SystemClock.elapsedRealtime()
        var done = false
        fun finish() {
            if (done) return
            done = true
            AdGateDialog.dismiss(activity)
        }
        val tick = object : Runnable {
            override fun run() {
                if (done || activity.isDestroyed) return
                val step = AdTimings.gate(
                    elapsedMs = SystemClock.elapsedRealtime() - startedAt,
                    adReady = slot.isReady,
                    adLoading = slot.isLoading
                )
                when (step) {
                    AdTimings.Step.WAIT -> main.postDelayed(this, POLL_MS)
                    AdTimings.Step.SHOW_AD -> {
                        val resumed = activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
                        if (resumed && slot.show(activity) { finish() }) {
                            // The dialog closes behind the ad.
                            main.postDelayed({ AdGateDialog.dismiss(activity) }, POLL_MS * 3)
                        } else {
                            finish()
                        }
                    }
                    AdTimings.Step.CONTINUE -> finish()
                }
            }
        }
        main.post(tick)
    }
}
