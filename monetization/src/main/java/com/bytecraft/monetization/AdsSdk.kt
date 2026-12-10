package com.bytecraft.monetization

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig

/**
 * The single owner of `MobileAds.initialize` (GMA Next-Gen). Initialization runs once per process on
 * a background thread (the first call does disk work) and only after [ConsentGate] says ads may be
 * requested. Ad loads wait in [whenReady]; nothing in the app ever waits on ads.
 */
object AdsSdk {
    private val main = Handler(Looper.getMainLooper())
    private val lock = Any()
    private var started = false
    private val waiting = mutableListOf<() -> Unit>()

    @Volatile
    var isReady: Boolean = false
        private set

    fun initializeOnce(context: Context, adMobAppId: String, disableNativeValidator: Boolean) {
        synchronized(lock) {
            if (started) return
            started = true
        }
        val appContext = context.applicationContext
        Thread({
            runCatching {
                val config = InitializationConfig.Builder(adMobAppId)
                    .apply { if (disableNativeValidator) setNativeValidatorDisabled() }
                    .build()
                MobileAds.initialize(appContext, config) { }
            }
            val actions = synchronized(lock) {
                isReady = true
                waiting.toList().also { waiting.clear() }
            }
            main.post { actions.forEach { runCatching(it) } }
        }, "ads-init").start()
    }

    /** Runs [action] on the main thread once the SDK may take requests; never if consent forbids ads. */
    fun whenReady(action: () -> Unit) {
        val runNow = synchronized(lock) {
            if (isReady) true else {
                waiting += action
                false
            }
        }
        if (runNow) main.post { runCatching(action) }
    }

    internal fun postMain(action: () -> Unit) {
        main.post { runCatching(action) }
    }
}
