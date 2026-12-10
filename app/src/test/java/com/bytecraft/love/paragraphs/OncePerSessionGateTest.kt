package com.bytecraft.love.paragraphs

import com.bytecraft.love.paragraphs.ads.OncePerSessionGate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OncePerSessionGateTest {

    @Test
    fun `first switch of the session claims the interstitial, later switches do not`() {
        val gate = OncePerSessionGate()
        assertFalse(gate.used)
        assertTrue(gate.tryClaim())
        assertTrue(gate.used)
        assertFalse(gate.tryClaim())
        assertFalse(gate.tryClaim())
    }

    @Test
    fun `a new session (new process) starts unused`() {
        OncePerSessionGate().tryClaim()
        assertTrue(OncePerSessionGate().tryClaim())
    }
}
