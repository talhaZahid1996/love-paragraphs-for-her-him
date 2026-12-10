package com.bytecraft.love.paragraphs.data

import android.content.Context
import androidx.core.content.edit

/** Small local settings: last audience, the optional name, favourites. */
class UserPrefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("user_prefs", Context.MODE_PRIVATE)

    var audience: Audience
        get() = Audience.fromKey(prefs.getString(KEY_AUDIENCE, null))
        set(value) = prefs.edit { putString(KEY_AUDIENCE, value.key) }

    var partnerName: String
        get() = prefs.getString(KEY_NAME, "").orEmpty()
        set(value) = prefs.edit { putString(KEY_NAME, value) }

    val favouriteIds: Set<String>
        get() = prefs.getStringSet(KEY_FAVOURITES, emptySet()).orEmpty().toSet()

    fun isFavourite(id: String): Boolean = id in favouriteIds

    fun replaceFavourites(ids: Set<String>) = prefs.edit { putStringSet(KEY_FAVOURITES, ids.toSet()) }

    /** Returns the new state. */
    fun toggleFavourite(id: String): Boolean {
        val current = favouriteIds.toMutableSet()
        val nowFavourite = if (current.remove(id)) false else current.add(id)
        prefs.edit { putStringSet(KEY_FAVOURITES, current) }
        return nowFavourite
    }

    private companion object {
        const val KEY_AUDIENCE = "audience"
        const val KEY_NAME = "partner_name"
        const val KEY_FAVOURITES = "favourites"
    }
}
