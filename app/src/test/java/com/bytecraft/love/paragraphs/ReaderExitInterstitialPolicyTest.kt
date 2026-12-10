package com.bytecraft.love.paragraphs

import com.bytecraft.love.paragraphs.ads.ReaderExitInterstitialPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderExitInterstitialPolicyTest {

    @Test
    fun `no interstitial before a copy or share`() {
        val policy = ReaderExitInterstitialPolicy()
        assertFalse(policy.shouldShowOnExit(returningToTopicList = true))
        assertFalse(policy.shouldPreload())
    }

    @Test
    fun `shown once per session after a copy or share, only back to a topic list`() {
        val policy = ReaderExitInterstitialPolicy()
        policy.onCopyOrShare()
        assertTrue(policy.shouldPreload())
        assertFalse(policy.shouldShowOnExit(returningToTopicList = false))
        assertTrue(policy.shouldShowOnExit(returningToTopicList = true))
        policy.onShown()
        policy.onCopyOrShare()
        assertFalse(policy.shouldShowOnExit(returningToTopicList = true))
        assertFalse(policy.shouldPreload())
    }
}
