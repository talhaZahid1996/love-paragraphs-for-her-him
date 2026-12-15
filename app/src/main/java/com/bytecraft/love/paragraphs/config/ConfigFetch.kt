package com.bytecraft.love.paragraphs.config

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.core.content.edit
import com.bytecraft.love.paragraphs.BuildConfig
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

/**
 * One background fetch of the remote config. It first reads the cached last good response (and the debug
 * override) into [fallback], then asks the server with short timeouts. A good response replaces the cache.
 * [result] is the fresh config, or the cache when the request failed. Nothing here ever throws to the UI.
 */
class ConfigFetch(context: Context) {

    private val app = context.applicationContext

    @Volatile var fallback: AppConfig? = null
        private set
    @Volatile var cacheRead = false
        private set
    @Volatile var result: AppConfig? = null
        private set
    @Volatile var done = false
        private set

    /** [onDone] runs on the main thread with [result]. */
    fun start(onDone: ((AppConfig?) -> Unit)? = null): ConfigFetch {
        thread(name = "config-fetch", isDaemon = true) {
            val override = debugOverride()
            val cached = AppConfigParser.parse(prefs().getString(KEY_CACHE, null))
            fallback = ConfigDecision.applyDebugOverride(cached, override, BuildConfig.VERSION_CODE)
            cacheRead = true

            val body = runCatching { download() }.getOrNull()
            val fresh = AppConfigParser.parse(body)
            if (fresh != null) prefs().edit { putString(KEY_CACHE, body) }
            result = ConfigDecision.applyDebugOverride(fresh ?: cached, override, BuildConfig.VERSION_CODE)
            done = true
            if (onDone != null) Handler(Looper.getMainLooper()).post { onDone(result) }
        }
        return this
    }

    private fun download(): String? {
        val url = URL(BuildConfig.CONFIG_BASE_URL + "apps/" + BuildConfig.CONFIG_APP_SLUG + "/config")
        val connection = url.openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.setRequestProperty("Accept", "application/json")
            if (connection.responseCode !in 200..299) return null
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun prefs() = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** `adb shell setprop debug.lp.config maintenance|hard|soft` (debug builds only). */
    private fun debugOverride(): String? {
        if (!BuildConfig.DEBUG) return null
        return runCatching {
            val process = ProcessBuilder("getprop", "debug.lp.config").start()
            process.inputStream.bufferedReader().use { it.readText() }.trim().ifEmpty { null }
        }.getOrNull()
    }

    companion object {
        /** The last good config this device received (no debug override, no network). Reads prefs. */
        fun cached(context: Context): AppConfig? = AppConfigParser.parse(
            context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_CACHE, null)
        )

        private const val PREFS = "remote_config"
        const val KEY_CACHE = "last_good_response"
        const val TIMEOUT_MS = 3_000
    }
}
