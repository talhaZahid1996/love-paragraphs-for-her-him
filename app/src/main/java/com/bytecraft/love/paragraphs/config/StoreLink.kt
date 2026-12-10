package com.bytecraft.love.paragraphs.config

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri

/** Opens the config's store_url, or this app's Play page when it is empty or nothing can open it. */
object StoreLink {
    fun open(context: Context, storeUrl: String?) {
        val candidates = listOfNotNull(
            storeUrl?.takeIf { it.isNotBlank() },
            "market://details?id=${context.packageName}",
            "https://play.google.com/store/apps/details?id=${context.packageName}"
        )
        for (url in candidates) {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (_: ActivityNotFoundException) {
                // try the next one
            }
        }
    }
}
