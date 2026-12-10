package com.bytecraft.love.paragraphs.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.bytecraft.love.paragraphs.BuildConfig
import com.bytecraft.love.paragraphs.R
import com.bytecraft.love.paragraphs.config.AppConfig
import com.bytecraft.love.paragraphs.config.ConfigDecision
import com.bytecraft.love.paragraphs.config.ConfigFetch
import com.bytecraft.love.paragraphs.config.StartupGate
import com.bytecraft.love.paragraphs.config.StoreLink
import com.bytecraft.love.paragraphs.databinding.ActivityBlockingBinding

/**
 * Full-screen maintenance or required-update screen. There is no way past it: back closes the app.
 * Maintenance has "Try again" (fetches the config again; when the server no longer blocks, the app
 * starts again through Splash). The required update has only "Update", which opens the store.
 */
class BlockingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBlockingBinding
    private var gate = StartupGate.MAINTENANCE
    private var message: String = ""
    private var storeUrl: String = ""
    private var retrying = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBlockingBinding.inflate(layoutInflater)
        setContentView(binding.root)
        gate = runCatching { StartupGate.valueOf(intent.getStringExtra(EXTRA_GATE).orEmpty()) }
            .getOrDefault(StartupGate.MAINTENANCE)
        message = intent.getStringExtra(EXTRA_MESSAGE).orEmpty()
        storeUrl = intent.getStringExtra(EXTRA_STORE_URL).orEmpty()
        binding.blockAction.setOnClickListener { onAction() }
        render()
    }

    private fun render() {
        if (gate == StartupGate.HARD_UPDATE) {
            binding.blockTitle.setText(R.string.hard_update_title)
            binding.blockMessage.text = message.ifBlank { getString(R.string.hard_update_default_message) }
            binding.blockAction.setText(R.string.update_action)
        } else {
            binding.blockTitle.setText(R.string.maintenance_title)
            binding.blockMessage.text = message.ifBlank { getString(R.string.maintenance_default_message) }
            binding.blockAction.setText(R.string.maintenance_retry)
        }
    }

    private fun onAction() {
        if (gate == StartupGate.HARD_UPDATE) {
            StoreLink.open(this, storeUrl)
            return
        }
        if (retrying) return
        retrying = true
        binding.blockAction.isEnabled = false
        binding.blockLoading.visibility = View.VISIBLE
        binding.blockLoading.show()
        ConfigFetch(this).start { config -> onRetryResult(config) }
    }

    private fun onRetryResult(config: AppConfig?) {
        if (isFinishing || isDestroyed) return
        retrying = false
        binding.blockAction.isEnabled = true
        binding.blockLoading.visibility = View.GONE
        when (val next = ConfigDecision.decide(config, BuildConfig.VERSION_CODE)) {
            StartupGate.MAINTENANCE, StartupGate.HARD_UPDATE -> {
                gate = next
                message = if (next == StartupGate.HARD_UPDATE) config?.updateMessage.orEmpty()
                else config?.maintenanceMessage.orEmpty()
                storeUrl = config?.storeUrl.orEmpty()
                render()
            }
            else -> {
                startActivity(Intent(this, SplashActivity::class.java))
                finish()
            }
        }
    }

    companion object {
        private const val EXTRA_GATE = "gate"
        private const val EXTRA_MESSAGE = "message"
        private const val EXTRA_STORE_URL = "store_url"

        fun intent(context: Context, gate: StartupGate, config: AppConfig?): Intent =
            Intent(context, BlockingActivity::class.java)
                .putExtra(EXTRA_GATE, gate.name)
                .putExtra(
                    EXTRA_MESSAGE,
                    if (gate == StartupGate.HARD_UPDATE) config?.updateMessage else config?.maintenanceMessage
                )
                .putExtra(EXTRA_STORE_URL, config?.storeUrl)
    }
}
