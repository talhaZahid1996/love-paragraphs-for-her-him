package com.bytecraft.love.paragraphs.ui

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import com.bytecraft.love.paragraphs.ads.AdTimings
import com.bytecraft.love.paragraphs.ads.AppAds
import com.bytecraft.love.paragraphs.databinding.ActivitySplashBinding
import com.bytecraft.monetization.ConsentGate

/**
 * Cold-start Splash: UMP consent first, then (only when UMP allows ads) the SDK and an App Open request.
 * The loader runs until the App Open ad is loaded and shown, at most 12 s in total, UMP time included
 * ([AdTimings.splash]); then Home opens with or without the ad.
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

    private val tick = object : Runnable {
        override fun run() {
            if (leaving || showingAd) return
            val slot = AppAds.splashAppOpen
            val step = AdTimings.splash(
                elapsedMs = SystemClock.elapsedRealtime() - startedAt,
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
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private companion object {
        const val POLL_MS = 100L
    }
}
