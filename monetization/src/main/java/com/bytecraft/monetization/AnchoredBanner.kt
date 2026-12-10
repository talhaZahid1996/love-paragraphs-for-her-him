package com.bytecraft.monetization

import android.content.Context
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import com.google.android.libraries.ads.mobile.sdk.banner.AdSize
import com.google.android.libraries.ads.mobile.sdk.banner.AdView
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAd
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRequest
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError

/**
 * One anchored adaptive banner in [container]. The container stays GONE until an ad has loaded, so
 * a missing ad never leaves a blank strip. Call [destroy] from the owning screen's onDestroy.
 */
class AnchoredBanner(
    private val context: Context,
    private val container: FrameLayout,
    private val adUnitId: String
) {
    private var adView: AdView? = null
    private var destroyed = false

    fun load() {
        if (destroyed || adView != null) return
        if (!AdsSdk.isReady) {
            AdsSdk.whenReady { load() }
            return
        }
        try {
            val metrics = context.resources.displayMetrics
            val widthDp = (metrics.widthPixels / metrics.density).toInt()
            @Suppress("DEPRECATION")
            val size = AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp)
            val view = AdView(context)
            adView = view
            container.visibility = View.GONE
            container.removeAllViews()
            container.addView(
                view,
                FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            )
            view.loadAd(
                BannerAdRequest.Builder(adUnitId, size).build(),
                object : AdLoadCallback<BannerAd> {
                    override fun onAdLoaded(ad: BannerAd) {
                        AdsSdk.postMain { if (!destroyed) container.visibility = View.VISIBLE }
                    }

                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        AdsSdk.postMain {
                            Log.d(TAG, "banner failed: ${adError.code} ${adError.message}")
                            container.visibility = View.GONE
                        }
                    }
                }
            )
        } catch (error: RuntimeException) {
            container.visibility = View.GONE
        }
    }

    fun destroy() {
        destroyed = true
        adView?.let { runCatching { it.destroy() } }
        adView = null
        container.removeAllViews()
        container.visibility = View.GONE
    }

    private companion object {
        const val TAG = "AnchoredBanner"
    }
}
