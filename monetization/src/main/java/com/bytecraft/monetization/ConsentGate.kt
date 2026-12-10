package com.bytecraft.monetization

import android.app.Activity
import android.content.Context
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform

/**
 * Google UMP consent (required for UK/EEA users, US state privacy messages where configured in AdMob).
 * [gather] calls [onAdsAllowed] at most once, as soon as UMP's `canRequestAds()` is true: at once
 * when a previous launch already collected consent, otherwise after the form closes.
 * A failed update never blocks the app; ads simply stay off for that launch.
 */
object ConsentGate {

    fun gather(activity: Activity, onAdsAllowed: () -> Unit) {
        val info = UserMessagingPlatform.getConsentInformation(activity)
        var delivered = false
        fun deliverIfAllowed() {
            if (!delivered && info.canRequestAds()) {
                delivered = true
                onAdsAllowed()
            }
        }
        deliverIfAllowed()
        val params = ConsentRequestParameters.Builder().build()
        info.requestConsentInfoUpdate(
            activity,
            params,
            {
                if (activity.isFinishing || activity.isDestroyed) {
                    deliverIfAllowed()
                    return@requestConsentInfoUpdate
                }
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { deliverIfAllowed() }
            },
            { deliverIfAllowed() }
        )
    }

    /** True when the Settings screen must offer "Privacy options" (UMP requirement). */
    fun isPrivacyOptionsRequired(context: Context): Boolean =
        runCatching {
            UserMessagingPlatform.getConsentInformation(context).privacyOptionsRequirementStatus ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        }.getOrDefault(false)

    fun showPrivacyOptions(activity: Activity, onClosed: () -> Unit = {}) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { onClosed() }
    }
}
