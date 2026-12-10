package com.bytecraft.love.paragraphs.prompts

import android.content.Context
import androidx.core.content.edit

/** Persistent prompt state: copy/share returns so far, and whether each prompt was used. */
class PromptPrefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("prompts", Context.MODE_PRIVATE)

    var returnCount: Int
        get() = prefs.getInt(KEY_RETURNS, 0)
        set(value) = prefs.edit { putInt(KEY_RETURNS, value) }

    var reviewDone: Boolean
        get() = prefs.getBoolean(KEY_REVIEW, false)
        set(value) = prefs.edit { putBoolean(KEY_REVIEW, value) }

    var notificationsAsked: Boolean
        get() = prefs.getBoolean(KEY_NOTIFICATIONS, false)
        set(value) = prefs.edit { putBoolean(KEY_NOTIFICATIONS, value) }

    private companion object {
        const val KEY_RETURNS = "copy_share_returns"
        const val KEY_REVIEW = "review_done"
        const val KEY_NOTIFICATIONS = "notifications_asked"
    }
}
