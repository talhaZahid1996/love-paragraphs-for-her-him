package com.bytecraft.love.paragraphs.ui

import com.bytecraft.love.paragraphs.analytics.FirebaseConsentMode
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bytecraft.love.paragraphs.BuildConfig
import com.bytecraft.love.paragraphs.R
import com.bytecraft.love.paragraphs.databinding.ActivitySettingsBinding
import com.bytecraft.love.paragraphs.databinding.ItemSettingBinding
import com.bytecraft.monetization.ConsentGate

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.toolbar.setNavigationOnClickListener { finish() }

        row(getString(R.string.settings_our_apps), getString(R.string.settings_our_apps_summary)) {
            startActivity(Intent(this, OurAppsActivity::class.java))
        }
        row(getString(R.string.settings_rate), getString(R.string.settings_rate_summary)) { rate() }
        row(getString(R.string.settings_share), getString(R.string.settings_share_summary)) { shareApp() }
        row(getString(R.string.settings_privacy_policy), null) { open(BuildConfig.PRIVACY_POLICY_URL.toUri()) }
        if (ConsentGate.isPrivacyOptionsRequired(this)) {
            row(getString(R.string.settings_privacy_options), getString(R.string.settings_privacy_options_summary)) {
                ConsentGate.showPrivacyOptions(this) { FirebaseConsentMode.apply(this) }
            }
        }
        row(getString(R.string.settings_version, BuildConfig.VERSION_NAME), null, onClick = null)
    }

    private fun row(title: String, summary: String?, onClick: (() -> Unit)?) {
        val b = ItemSettingBinding.inflate(layoutInflater, binding.rows, false)
        b.settingTitle.text = title
        b.settingSummary.text = summary.orEmpty()
        b.settingSummary.visibility = if (summary == null) View.GONE else View.VISIBLE
        if (onClick != null) b.root.setOnClickListener { onClick() } else b.root.isClickable = false
        binding.rows.addView(b.root)
    }

    private fun storeUrl() = "https://play.google.com/store/apps/details?id=$packageName"

    private fun rate() {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, "market://details?id=$packageName".toUri()))
        } catch (_: ActivityNotFoundException) {
            open(storeUrl().toUri())
        }
    }

    private fun shareApp() {
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, getString(R.string.share_app_text, storeUrl()))
        startActivity(Intent.createChooser(send, getString(R.string.settings_share)))
    }

    private fun open(uri: Uri) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_app_found, Toast.LENGTH_SHORT).show()
        }
    }
}
