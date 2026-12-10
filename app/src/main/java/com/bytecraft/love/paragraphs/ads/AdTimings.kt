package com.bytecraft.love.paragraphs.ads

/**
 * Pure timing rules for the two waiting screens (unit tested). Elapsed times are measured by the caller
 * from the moment the screen appeared.
 */
object AdTimings {
    /** Splash waits at most this long in total, UMP consent included. */
    const val SPLASH_CAP_MS = 12_000L

    /** The "Ad is loading" dialog stays at least this long, even when the ad is already loaded. */
    const val GATE_MIN_MS = 700L

    /** The "Ad is loading" dialog gives up after this long and the user moves on without the ad. */
    const val GATE_CAP_MS = 6_000L

    enum class Step { WAIT, SHOW_AD, CONTINUE }

    /**
     * Splash: show the App Open ad as soon as it is loaded; move on when consent ends without ads, when the
     * request failed, or at the cap. A consent form still on screen at the cap is never cut off: the caller
     * keeps waiting for it ([consentFormOpen]) and then moves on without the ad.
     */
    fun splash(
        elapsedMs: Long,
        consentDone: Boolean,
        consentFormOpen: Boolean,
        adsAllowed: Boolean,
        adReady: Boolean,
        adFailed: Boolean,
        capMs: Long = SPLASH_CAP_MS
    ): Step = when {
        adReady && elapsedMs < capMs -> Step.SHOW_AD
        consentFormOpen && !consentDone -> Step.WAIT
        elapsedMs >= capMs -> Step.CONTINUE
        consentDone && !adsAllowed -> Step.CONTINUE
        adFailed -> Step.CONTINUE
        else -> Step.WAIT
    }

    /**
     * "Ad is loading" dialog before an interstitial: at least [minMs] on screen; the ad shows once it is
     * loaded; with no load in flight (it failed) or at [capMs] the dialog closes and the action goes on.
     */
    fun gate(
        elapsedMs: Long,
        adReady: Boolean,
        adLoading: Boolean,
        minMs: Long = GATE_MIN_MS,
        capMs: Long = GATE_CAP_MS
    ): Step {
        val cap = capMs.coerceAtLeast(minMs)
        return when {
            elapsedMs < minMs -> Step.WAIT
            adReady -> Step.SHOW_AD
            elapsedMs >= cap -> Step.CONTINUE
            !adLoading -> Step.CONTINUE
            else -> Step.WAIT
        }
    }
}
