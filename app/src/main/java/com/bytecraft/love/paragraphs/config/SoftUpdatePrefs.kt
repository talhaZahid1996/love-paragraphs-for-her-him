package com.bytecraft.love.paragraphs.config

import android.content.Context
import androidx.core.content.edit

/** When the user last tapped "Later" on the soft-update sheet. */
class SoftUpdatePrefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("soft_update", Context.MODE_PRIVATE)

    var laterAtMs: Long
        get() = prefs.getLong(KEY_LATER_AT, 0L)
        set(value) = prefs.edit { putLong(KEY_LATER_AT, value) }

    private companion object {
        const val KEY_LATER_AT = "later_at"
    }
}
