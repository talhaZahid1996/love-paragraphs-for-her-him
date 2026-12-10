package com.bytecraft.monetization

import android.app.Activity
import android.util.Log
import com.google.android.libraries.ads.mobile.sdk.appopen.AppOpenAd
import com.google.android.libraries.ads.mobile.sdk.appopen.AppOpenAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.appopen.AppOpenAdRequest
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError

/**
 * One App Open ad for the Splash screen. Loads only after `MobileAds.initialize` has returned
 * ([AdsSdk.whenReady]): Next-Gen throws for an App Open load inside the call. Main thread only.
 */
class AppOpenSlot(private val adUnitId: String) {
    private var ad: AppOpenAd? = null
    private var loading = false
    private var failed = false
    private var showing = false

    val isReady: Boolean get() = ad != null && !showing
    val isShowing: Boolean get() = showing
    val isLoading: Boolean get() = loading

    /** The last request failed; no ad will come from it. */
    val hasFailed: Boolean get() = failed

    fun load() {
        if (ad != null || loading || showing) return
        if (!AdsSdk.isReady) {
            loading = true
            AdsSdk.whenReady {
                loading = false
                load()
            }
            return
        }
        loading = true
        failed = false
        try {
            AppOpenAd.load(
                AppOpenAdRequest.Builder(adUnitId).build(),
                object : AdLoadCallback<AppOpenAd> {
                    override fun onAdLoaded(ad: AppOpenAd) {
                        AdsSdk.postMain {
                            loading = false
                            this@AppOpenSlot.ad = ad
                        }
                    }

                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        AdsSdk.postMain {
                            Log.d(TAG, "app open failed: ${adError.code} ${adError.message}")
                            loading = false
                            failed = true
                        }
                    }
                }
            )
        } catch (error: RuntimeException) {
            loading = false
            failed = true
        }
    }

    /** Shows the ready ad; [onFinished] runs on the main thread after dismiss or a show failure. */
    fun show(activity: Activity, onFinished: () -> Unit): Boolean {
        val current = ad ?: return false
        if (showing) return false
        ad = null
        showing = true
        var finished = false
        fun finish() {
            if (finished) return
            finished = true
            showing = false
            onFinished()
        }
        current.adEventCallback = object : AppOpenAdEventCallback {
            override fun onAdDismissedFullScreenContent() {
                AdsSdk.postMain { finish() }
            }

            override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) {
                AdsSdk.postMain { finish() }
            }
        }
        return try {
            current.show(activity)
            true
        } catch (error: RuntimeException) {
            showing = false
            false
        }
    }

    private companion object {
        const val TAG = "AppOpenSlot"
    }
}
