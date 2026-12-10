package com.bytecraft.monetization

import android.app.Activity
import android.content.Context
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform

/**
 * Google UMP consent (GDPR form for UK/EEA, US state regulations message where configured in AdMob).
 * Ads may only be initialised or requested once UMP's `canRequestAds()` is true.
 */
object ConsentGate {

    /** Progress of one [gather] call, all on the main thread. */
    interface Listener {
        /** `canRequestAds()` became true (at most once per call). */
        fun onAdsAllowed() {}

        /** The info update said a form must be shown; it is loading or on screen now. */
        fun onFormRequired() {}

        /** UMP finished for this launch (form closed, not needed, or the update failed). */
        fun onComplete(canRequestAds: Boolean) {}
    }

    /**
     * `requestConsentInfoUpdate`, then `loadAndShowConsentFormIfRequired`. [Listener.onAdsAllowed] fires at
     * once when a previous launch already allows ads. A failed update never blocks the app.
     */
    fun gather(activity: Activity, listener: Listener) {
        val info = UserMessagingPlatform.getConsentInformation(activity)
        var allowedDelivered = false
        var completed = false
        fun deliverIfAllowed() {
            if (!allowedDelivered && info.canRequestAds()) {
                allowedDelivered = true
                listener.onAdsAllowed()
            }
        }
        fun complete() {
            deliverIfAllowed()
            if (!completed) {
                completed = true
                listener.onComplete(info.canRequestAds())
            }
        }
        deliverIfAllowed()
        val params = ConsentRequestParameters.Builder().build()
        info.requestConsentInfoUpdate(
            activity,
            params,
            {
                if (activity.isFinishing || activity.isDestroyed) {
                    complete()
                    return@requestConsentInfoUpdate
                }
                if (info.consentStatus == ConsentInformation.ConsentStatus.REQUIRED) listener.onFormRequired()
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { complete() }
            },
            { complete() }
        )
    }

    /** True when the Settings screen must offer "Privacy options" (UMP requirement). */
    fun isPrivacyOptionsRequired(context: Context): Boolean =
        runCatching {
            UserMessagingPlatform.getConsentInformation(context).privacyOptionsRequirementStatus ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        }.getOrDefault(false)

    fun canRequestAds(context: Context): Boolean =
        runCatching { UserMessagingPlatform.getConsentInformation(context).canRequestAds() }.getOrDefault(false)

    fun showPrivacyOptions(activity: Activity, onClosed: () -> Unit = {}) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { onClosed() }
    }
}
