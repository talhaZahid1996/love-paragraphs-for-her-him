package com.bytecraft.monetization

import android.graphics.drawable.Drawable
import com.google.android.libraries.ads.mobile.sdk.nativead.MediaView
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdView

/** Plain assets of a loaded native ad; the app's renderer never receives the SDK ad object. */
data class NativeAdAssets(
    val headline: String?,
    val body: String?,
    val callToAction: String?,
    val advertiser: String?,
    val icon: Drawable?,
    val starRating: Double?
)

/** App-owned layout binder: registers asset views on [host] and fills them from [assets]. */
interface NativeAdRenderer {
    fun render(host: NativeAdView, assets: NativeAdAssets)

    /** The layout's media slot, or null when the layout has none. */
    fun mediaView(host: NativeAdView): MediaView?
}
