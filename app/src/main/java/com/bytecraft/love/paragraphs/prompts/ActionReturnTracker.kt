package com.bytecraft.love.paragraphs.prompts

/**
 * Detects a "return after a copy or share" on one screen.
 * - Share: the next resume after the share sheet closes.
 * - Copy: the next resume after the user left the screen (to paste in a chat app). A copy without
 *   leaving is not a return yet.
 */
class ActionReturnTracker {
    private var copyPending = false
    private var sharePending = false
    private var leftAfterCopy = false

    fun onCopy() {
        copyPending = true
    }

    fun onShare() {
        sharePending = true
    }

    fun onStop() {
        if (copyPending) leftAfterCopy = true
    }

    /** True exactly once per return. */
    fun onResume(): Boolean {
        val isReturn = sharePending || (copyPending && leftAfterCopy)
        if (isReturn) {
            copyPending = false
            sharePending = false
            leftAfterCopy = false
        }
        return isReturn
    }
}
