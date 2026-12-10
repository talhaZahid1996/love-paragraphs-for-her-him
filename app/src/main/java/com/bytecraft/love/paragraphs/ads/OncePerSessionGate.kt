package com.bytecraft.love.paragraphs.ads

/**
 * Lets one interstitial through per session (process lifetime). The For Her / For Him switch
 * interstitial has no other precondition.
 */
class OncePerSessionGate {
    var used: Boolean = false
        private set

    /** True exactly once: the first call of the session claims the slot. */
    fun tryClaim(): Boolean {
        if (used) return false
        used = true
        return true
    }
}
