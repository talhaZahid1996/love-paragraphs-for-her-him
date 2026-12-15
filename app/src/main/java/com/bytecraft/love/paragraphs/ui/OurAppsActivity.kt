package com.bytecraft.love.paragraphs.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.net.toUri
import com.bytecraft.love.paragraphs.R
import com.bytecraft.love.paragraphs.config.OurApp
import com.bytecraft.love.paragraphs.config.OurAppsLinks
import com.bytecraft.love.paragraphs.config.OurAppsSource
import com.bytecraft.love.paragraphs.databinding.ActivityOurAppsBinding
import com.bytecraft.love.paragraphs.databinding.ItemOurAppBinding
import kotlin.concurrent.thread

/** "More apps from us": our other apps (from the remote config, else the bundled list), each opening Google Play. */
class OurAppsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOurAppsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOurAppsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.rows.visibility = View.INVISIBLE

        thread(name = "our-apps", isDaemon = true) {
            val apps = runCatching { OurAppsSource.load(applicationContext) }.getOrDefault(emptyList())
            Handler(Looper.getMainLooper()).post { if (!isDestroyed) show(apps) }
        }
    }

    private fun show(apps: List<OurApp>) {
        if (apps.isEmpty()) {
            finish()
            return
        }
        for (app in apps) {
            val row = ItemOurAppBinding.inflate(layoutInflater, binding.rows, false)
            row.appName.text = app.name
            row.appDescription.text = app.description
            row.appDescription.visibility = if (app.description.isEmpty()) View.GONE else View.VISIBLE
            row.root.contentDescription = getString(R.string.our_apps_open, app.name)
            IconLoader.load(row.appIcon, app.iconUrl, R.drawable.bg_our_app_placeholder)
            row.root.setOnClickListener { openPlay(app.packageName) }
            binding.rows.addView(row.root)
        }
        binding.rows.visibility = View.VISIBLE
    }

    private fun openPlay(packageName: String) {
        // Google Play first (Samsung would otherwise ask Galaxy Store vs Play), then any store, then the web page.
        val market = OurAppsLinks.marketUrl(packageName).toUri()
        val intents = listOf(
            Intent(Intent.ACTION_VIEW, market).setPackage(PLAY_STORE),
            Intent(Intent.ACTION_VIEW, market),
            Intent(Intent.ACTION_VIEW, OurAppsLinks.webUrl(packageName).toUri())
        )
        for (intent in intents) {
            try {
                startActivity(intent)
                return
            } catch (_: ActivityNotFoundException) {
                // try the web link
            }
        }
        Toast.makeText(this, R.string.no_app_found, Toast.LENGTH_SHORT).show()
    }

    private companion object {
        const val PLAY_STORE = "com.android.vending"
    }
}
