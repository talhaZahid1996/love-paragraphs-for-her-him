package com.bytecraft.love.paragraphs.ads

import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import com.bytecraft.love.paragraphs.R
import com.bytecraft.monetization.NativeAdAssets
import com.bytecraft.monetization.NativeAdRenderer
import com.google.android.libraries.ads.mobile.sdk.nativead.MediaView
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdView

/** Binds a native ad into item_native_ad.xml (a preview-sized paper card, clearly labelled "Ad"). */
object ParagraphNativeRenderer : NativeAdRenderer {
    override fun render(host: NativeAdView, assets: NativeAdAssets) {
        val headline = host.findViewById<TextView>(R.id.adHeadline)
        val body = host.findViewById<TextView>(R.id.adBody)
        val cta = host.findViewById<Button>(R.id.adCallToAction)
        val icon = host.findViewById<ImageView>(R.id.adIcon)
        val advertiser = host.findViewById<TextView>(R.id.adAdvertiser)

        headline.text = assets.headline.orEmpty()
        body.text = assets.body.orEmpty()
        // Keep the second line even without a body so the card stays preview-sized.
        body.visibility = View.VISIBLE
        cta.text = assets.callToAction.orEmpty()
        cta.visibility = if (assets.callToAction.isNullOrBlank()) View.INVISIBLE else View.VISIBLE
        advertiser.text = assets.advertiser.orEmpty()
        advertiser.visibility = if (assets.advertiser.isNullOrBlank()) View.GONE else View.VISIBLE
        icon.setImageDrawable(assets.icon)
        icon.visibility = if (assets.icon == null) View.GONE else View.VISIBLE

        host.headlineView = headline
        host.bodyView = body
        host.callToActionView = cta
        host.iconView = icon
        host.advertiserView = advertiser
    }

    /** Preview-sized card: no media slot. */
    override fun mediaView(host: NativeAdView): MediaView? = null
}
