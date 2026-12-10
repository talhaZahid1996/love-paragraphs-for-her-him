package com.bytecraft.love.paragraphs

import com.bytecraft.love.paragraphs.prompts.ActionReturnTracker
import com.bytecraft.love.paragraphs.prompts.Prompt
import com.bytecraft.love.paragraphs.prompts.PromptSequencer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptSequencingTest {

    private fun next(
        returns: Int, review: Boolean = false, asked: Boolean = false, sdk: Int = 34,
        granted: Boolean = false, blocked: Boolean = false
    ) = PromptSequencer.next(returns, review, asked, sdk, granted, blocked)

    @Test fun noReturnNoPrompt() = assertEquals(Prompt.NONE, next(0))

    @Test fun firstReturnGetsReviewOnly() = assertEquals(Prompt.REVIEW, next(1))

    @Test fun secondReturnGetsNotificationSheet() =
        assertEquals(Prompt.NOTIFICATIONS, next(2, review = true))

    @Test fun neverBothInOneReturn() {
        // Review not used yet on the 2nd return (1st was blocked): review now, notifications later.
        assertEquals(Prompt.REVIEW, next(2, review = false))
        assertEquals(Prompt.NOTIFICATIONS, next(3, review = true))
    }

    @Test fun eachPromptOnlyOnce() {
        assertEquals(Prompt.NONE, next(2, review = true, asked = true))
        assertEquals(Prompt.NONE, next(9, review = true, asked = true))
    }

    @Test fun notificationSheetOnlyOnAndroid13AndWhenNotGranted() {
        assertEquals(Prompt.NONE, next(2, review = true, sdk = 32))
        assertEquals(Prompt.NONE, next(2, review = true, granted = true))
        assertEquals(Prompt.NOTIFICATIONS, next(2, review = true, sdk = 33))
    }

    @Test fun nothingOverAnAdOrTheLoadingDialog() {
        assertEquals(Prompt.NONE, next(1, blocked = true))
        assertEquals(Prompt.NONE, next(2, review = true, blocked = true))
    }

    @Test fun shareReturnsOnNextResume() {
        val t = ActionReturnTracker()
        t.onShare()
        assertTrue(t.onResume())
        assertFalse(t.onResume())
    }

    @Test fun copyNeedsLeavingTheScreen() {
        val t = ActionReturnTracker()
        t.onCopy()
        assertFalse(t.onResume())
        t.onStop()
        assertTrue(t.onResume())
        assertFalse(t.onResume())
    }

    @Test fun leavingWithoutActionIsNoReturn() {
        val t = ActionReturnTracker()
        t.onStop()
        assertFalse(t.onResume())
    }
}
