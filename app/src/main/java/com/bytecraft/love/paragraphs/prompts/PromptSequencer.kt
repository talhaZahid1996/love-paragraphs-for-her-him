package com.bytecraft.love.paragraphs.prompts

enum class Prompt { NONE, REVIEW, NOTIFICATIONS }

/**
 * Which prompt (at most one) a copy/share return gets. The in-app review comes first (from the 1st
 * return), the notification explainer from the 2nd return on, each once for good. A return that
 * happens while an ad or the "Ad is loading" dialog (or another prompt) is on screen gets nothing; the
 * prompt then moves to a later return.
 */
object PromptSequencer {
    const val NOTIFICATION_MIN_SDK = 33

    fun next(
        returnCount: Int,
        reviewDone: Boolean,
        notificationsAsked: Boolean,
        sdkInt: Int,
        notificationsGranted: Boolean,
        blockedByOverlay: Boolean
    ): Prompt = when {
        blockedByOverlay || returnCount < 1 -> Prompt.NONE
        !reviewDone -> Prompt.REVIEW
        returnCount >= 2 && !notificationsAsked && sdkInt >= NOTIFICATION_MIN_SDK && !notificationsGranted ->
            Prompt.NOTIFICATIONS
        else -> Prompt.NONE
    }
}
