package com.bytecraft.love.paragraphs.ui

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import com.bytecraft.love.paragraphs.BuildConfig
import com.bytecraft.love.paragraphs.ads.AdTimings
import com.bytecraft.love.paragraphs.ads.AppAds
import com.bytecraft.love.paragraphs.config.AppConfig
import com.bytecraft.love.paragraphs.config.ConfigDecision
import com.bytecraft.love.paragraphs.config.ConfigFetch
import com.bytecraft.love.paragraphs.config.StartupGate
import com.bytecraft.love.paragraphs.data.ContentRefresh
import com.bytecraft.love.paragraphs.databinding.ActivitySplashBinding
import com.bytecraft.monetization.ConsentGate

/**
 * Cold-start Splash: UMP consent first, then (only when UMP allows ads) the SDK and an App Open request.
 * The loader runs until the App Open ad is loaded and shown, at most 12 s in total, UMP time included
 * ([AdTimings.splash]); then Home opens with or without the ad.
 *
 * The remote config is fetched in parallel ([ConfigFetch]). Splash decides nothing until the fresh
 * response arrives or, after 3 s, from the cached last good response (no config at all = fail open).
 * Maintenance and a required update replace Home with [BlockingActivity] and never show the App Open ad;
 * an optional update is handed to Home, which shows the soft-update sheet.
 */
class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding
    private val main = Handler(Looper.getMainLooper())
    private var startedAt = 0L
    private var consentDone = false
    private var consentFormOpen = false
    private var adsAllowed = false
    private var showingAd = false
    private var leaving = false
    private lateinit var configFetch: ConfigFetch
    private var configHandled = false
    private var config: AppConfig? = null
    private var gate = StartupGate.NONE

    private val tick = object : Runnable {
        override fun run() {
            if (leaving || showingAd) return
            val elapsed = SystemClock.elapsedRealtime() - startedAt
            if (!configHandled) {
                if (!ConfigDecision.splashConfigReady(elapsed, configFetch.done, configFetch.cacheRead)) {
                    main.postDelayed(this, POLL_MS)
                    return
                }
                configHandled = true
                config = if (configFetch.done) configFetch.result else configFetch.fallback
                gate = ConfigDecision.decide(config, BuildConfig.VERSION_CODE)
            }
            if (gate == StartupGate.MAINTENANCE || gate == StartupGate.HARD_UPDATE) {
                // Never cut off an open consent form; no App Open ad on these screens.
                if (consentFormOpen && !consentDone) main.postDelayed(this, POLL_MS) else goBlocked()
                return
            }
            val slot = AppAds.splashAppOpen
            val step = AdTimings.splash(
                elapsedMs = elapsed,
                consentDone = consentDone,
                consentFormOpen = consentFormOpen,
                adsAllowed = adsAllowed,
                adReady = slot.isReady,
                adFailed = slot.hasFailed
            )
            when (step) {
                AdTimings.Step.WAIT -> main.postDelayed(this, POLL_MS)
                AdTimings.Step.CONTINUE -> goHome()
                AdTimings.Step.SHOW_AD -> {
                    if (!lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                        main.postDelayed(this, POLL_MS)
                        return
                    }
                    showingAd = slot.show(this@SplashActivity) { goHome() }
                    if (!showingAd) goHome()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(com.bytecraft.love.paragraphs.R.style.Theme_Paragraphs)
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.loading.show()
        // Back on Splash closes the app as usual; it never skips into Home past a pending ad.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                leaving = true
                main.removeCallbacksAndMessages(null)
                finish()
            }
        })
        startedAt = SystemClock.elapsedRealtime()
        configFetch = ConfigFetch(this).start()
        // Content refresh runs on its own; nothing waits for it (not part of the 12 s cap).
        ContentRefresh.startOnce(this)
        AppAds.start(this, object : ConsentGate.Listener {
            override fun onAdsAllowed() {
                adsAllowed = true
                AppAds.splashAppOpen.load()
            }

            override fun onFormRequired() {
                consentFormOpen = true
            }

            override fun onComplete(canRequestAds: Boolean) {
                consentDone = true
                consentFormOpen = false
                adsAllowed = canRequestAds
                if (canRequestAds) AppAds.splashAppOpen.load()
            }
        })
        main.post(tick)
    }

    override fun onDestroy() {
        main.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun goHome() {
        if (leaving) return
        leaving = true
        main.removeCallbacksAndMessages(null)
        val home = Intent(this, MainActivity::class.java)
        if (gate == StartupGate.SOFT_UPDATE) {
            home.putExtra(MainActivity.EXTRA_SOFT_UPDATE, true)
                .putExtra(MainActivity.EXTRA_UPDATE_MESSAGE, config?.updateMessage)
                .putExtra(MainActivity.EXTRA_STORE_URL, config?.storeUrl)
        }
        startActivity(home)
        finish()
    }

    private fun goBlocked() {
        if (leaving) return
        leaving = true
        main.removeCallbacksAndMessages(null)
        startActivity(BlockingActivity.intent(this, gate, config))
        finish()
    }

    private companion object {
        const val POLL_MS = 100L
    }
}
