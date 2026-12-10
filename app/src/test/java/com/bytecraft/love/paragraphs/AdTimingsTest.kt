package com.bytecraft.love.paragraphs

import com.bytecraft.love.paragraphs.ads.AdTimings
import com.bytecraft.love.paragraphs.ads.AdTimings.Step
import org.junit.Assert.assertEquals
import org.junit.Test

class AdTimingsTest {

    // ---- "Ad is loading" dialog before an interstitial ----

    @Test
    fun `gate stays at least the minimum even when the ad is loaded`() {
        assertEquals(Step.WAIT, AdTimings.gate(elapsedMs = 0, adReady = true, adLoading = false))
        assertEquals(Step.WAIT, AdTimings.gate(elapsedMs = 699, adReady = true, adLoading = false))
        assertEquals(Step.SHOW_AD, AdTimings.gate(elapsedMs = 700, adReady = true, adLoading = false))
    }

    @Test
    fun `gate minimum is between half a second and one second`() {
        assert(AdTimings.GATE_MIN_MS in 500..1_000)
        assertEquals(6_000L, AdTimings.GATE_CAP_MS)
    }

    @Test
    fun `gate waits for a loading ad and shows it as soon as it arrives`() {
        assertEquals(Step.WAIT, AdTimings.gate(elapsedMs = 3_000, adReady = false, adLoading = true))
        assertEquals(Step.SHOW_AD, AdTimings.gate(elapsedMs = 3_100, adReady = true, adLoading = false))
    }

    @Test
    fun `gate gives up at six seconds`() {
        assertEquals(Step.WAIT, AdTimings.gate(elapsedMs = 5_999, adReady = false, adLoading = true))
        assertEquals(Step.CONTINUE, AdTimings.gate(elapsedMs = 6_000, adReady = false, adLoading = true))
        assertEquals(Step.CONTINUE, AdTimings.gate(elapsedMs = 60_000, adReady = false, adLoading = true))
    }

    @Test
    fun `gate continues at once after the minimum when the load failed`() {
        assertEquals(Step.WAIT, AdTimings.gate(elapsedMs = 100, adReady = false, adLoading = false))
        assertEquals(Step.CONTINUE, AdTimings.gate(elapsedMs = 700, adReady = false, adLoading = false))
    }

    @Test
    fun `gate cap never falls below the minimum`() {
        assertEquals(Step.WAIT, AdTimings.gate(elapsedMs = 300, adReady = false, adLoading = true, minMs = 700, capMs = 100))
        assertEquals(Step.CONTINUE, AdTimings.gate(elapsedMs = 700, adReady = false, adLoading = true, minMs = 700, capMs = 100))
    }

    // ---- Splash App Open ----

    private fun splash(
        elapsed: Long,
        consentDone: Boolean = true,
        formOpen: Boolean = false,
        allowed: Boolean = true,
        ready: Boolean = false,
        failed: Boolean = false
    ) = AdTimings.splash(elapsed, consentDone, formOpen, allowed, ready, failed)

    @Test
    fun `splash shows the app open ad as soon as it is loaded`() {
        assertEquals(Step.SHOW_AD, splash(elapsed = 1_500, ready = true))
        assertEquals(Step.WAIT, splash(elapsed = 1_500))
    }

    @Test
    fun `splash moves on at twelve seconds without an ad`() {
        assertEquals(Step.WAIT, splash(elapsed = 11_999))
        assertEquals(Step.CONTINUE, splash(elapsed = 12_000))
        assertEquals(Step.CONTINUE, splash(elapsed = 12_000, ready = true))
    }

    @Test
    fun `consent time counts inside the cap`() {
        assertEquals(Step.WAIT, splash(elapsed = 5_000, consentDone = false))
        assertEquals(Step.CONTINUE, splash(elapsed = 12_000, consentDone = false))
    }

    @Test
    fun `an open consent form is never cut off by the cap`() {
        assertEquals(Step.WAIT, splash(elapsed = 20_000, consentDone = false, formOpen = true))
        assertEquals(Step.CONTINUE, splash(elapsed = 20_000, consentDone = true, formOpen = false))
    }

    @Test
    fun `splash moves on at once without consent for ads or after a failed load`() {
        assertEquals(Step.CONTINUE, splash(elapsed = 800, allowed = false))
        assertEquals(Step.CONTINUE, splash(elapsed = 800, failed = true))
    }
}
