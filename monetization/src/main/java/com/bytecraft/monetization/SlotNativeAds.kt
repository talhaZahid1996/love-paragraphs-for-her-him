package com.bytecraft.monetization

import android.util.Log
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoader
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoaderCallback
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdRequest
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdView

/**
 * Native ads for the numbered ad slots of one list screen. A slot asks for its ad when it is first
 * bound ([request]); the ad is kept for that slot until [destroy] (screen destroyed). A slot whose
 * load failed is not retried on this screen. At most [maxAds] ads are ever requested per screen.
 * Main thread only; SDK callbacks are moved to the main thread.
 */
class SlotNativeAds(
    private val adUnitId: String,
    private val maxAds: Int = 3,
    private val onSlotReady: (slot: Int) -> Unit
) {
    private val ads = HashMap<Int, NativeAd>()
    private val loading = HashSet<Int>()
    private val failed = HashSet<Int>()
    private var destroyed = false

    fun hasAd(slot: Int): Boolean = ads.containsKey(slot)

    fun request(slot: Int) {
        if (destroyed || slot in ads || slot in loading || slot in failed) return
        if (ads.size + loading.size + failed.size >= maxAds) return
        if (!AdsSdk.isReady) {
            AdsSdk.whenReady { request(slot) }
            return
        }
        loading += slot
        val callback = object : NativeAdLoaderCallback {
            override fun onNativeAdLoaded(nativeAd: NativeAd) {
                AdsSdk.postMain {
                    loading -= slot
                    if (destroyed) {
                        nativeAd.destroy()
                    } else {
                        ads[slot] = nativeAd
                        onSlotReady(slot)
                    }
                }
            }

            override fun onAdFailedToLoad(adError: LoadAdError) {
                AdsSdk.postMain {
                    Log.d(TAG, "native slot $slot failed: ${adError.code} ${adError.message}")
                    loading -= slot
                    failed += slot
                }
            }
        }
        try {
            NativeAdLoader.load(
                NativeAdRequest.Builder(adUnitId, listOf(NativeAd.NativeAdType.NATIVE)).build(),
                callback
            )
        } catch (error: RuntimeException) {
            loading -= slot
            failed += slot
        }
    }

    /** Binds the slot's ad into [host]; false (and nothing drawn) when the slot has no ad. */
    fun bind(slot: Int, host: NativeAdView, renderer: NativeAdRenderer): Boolean {
        val ad = ads[slot] ?: return false
        return try {
            renderer.render(
                host,
                NativeAdAssets(
                    headline = ad.headline,
                    body = ad.body,
                    callToAction = ad.callToAction,
                    advertiser = ad.advertiser,
                    icon = ad.icon?.drawable,
                    starRating = ad.starRating
                )
            )
            host.registerNativeAd(ad, renderer.mediaView(host))
            true
        } catch (error: RuntimeException) {
            false
        }
    }

    fun destroy() {
        destroyed = true
        ads.values.forEach { runCatching { it.destroy() } }
        ads.clear()
    }

    private companion object {
        const val TAG = "SlotNativeAds"
    }
}
