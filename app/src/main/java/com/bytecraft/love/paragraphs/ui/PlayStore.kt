package com.bytecraft.love.paragraphs.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri
import com.bytecraft.love.paragraphs.R
import com.bytecraft.love.paragraphs.config.OurAppsLinks

/** Opens another app's Play listing (used by the "More apps" section on Home and its full screen). */
object PlayStore {

    private const val PLAY_STORE = "com.android.vending"

    fun open(context: Context, packageName: String) {
        // Google Play first (Samsung would otherwise ask Galaxy Store vs Play), then any store, then the web page.
        val market = OurAppsLinks.marketUrl(packageName).toUri()
        val intents = listOf(
            Intent(Intent.ACTION_VIEW, market).setPackage(PLAY_STORE),
            Intent(Intent.ACTION_VIEW, market),
            Intent(Intent.ACTION_VIEW, OurAppsLinks.webUrl(packageName).toUri())
        )
        for (intent in intents) {
            try {
                context.startActivity(intent)
                return
            } catch (_: ActivityNotFoundException) {
                // try the next one
            }
        }
        Toast.makeText(context, R.string.no_app_found, Toast.LENGTH_SHORT).show()
    }
}
