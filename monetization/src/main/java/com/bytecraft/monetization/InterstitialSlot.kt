package com.bytecraft.monetization

import android.app.Activity
import android.util.Log
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAd
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdEventCallback

/**
 * One preloaded interstitial. The app decides *when* it may show (placement policy lives in the app);
 * this class only loads, reports readiness and shows. [show] returns false at once when no ad is
 * ready, so the caller continues its own action without waiting.
 */
class InterstitialSlot(private val adUnitId: String) {
    private var ad: InterstitialAd? = null
    private var loading = false
    private var showing = false

    val isReady: Boolean get() = ad != null && !showing
    val isShowing: Boolean get() = showing

    /** A request is in flight (it may still succeed). */
    val isLoading: Boolean get() = loading

    fun preload() {
        if (ad != null || loading || showing) return
        if (!AdsSdk.isReady) {
            loading = true
            AdsSdk.whenReady {
                loading = false
                preload()
            }
            return
        }
        loading = true
        try {
            InterstitialAd.load(
                AdRequest.Builder(adUnitId).build(),
                object : AdLoadCallback<InterstitialAd> {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        AdsSdk.postMain {
                            loading = false
                            this@InterstitialSlot.ad = ad
                        }
                    }

                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        AdsSdk.postMain {
                            Log.d(TAG, "interstitial failed: ${adError.code} ${adError.message}")
                            loading = false
                        }
                    }
                }
            )
        } catch (error: RuntimeException) {
            loading = false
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
        current.adEventCallback = object : InterstitialAdEventCallback {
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
        const val TAG = "InterstitialSlot"
    }
}
