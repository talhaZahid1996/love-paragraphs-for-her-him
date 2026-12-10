package com.bytecraft.love.paragraphs.data

import android.content.Context
import com.bytecraft.love.paragraphs.BuildConfig
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

/**
 * Background content refresh, started by Splash once per process. Nothing waits for it: a new
 * document is saved for the next load (next app start), never swapped under the open screens.
 * `If-None-Match` with the saved ETag → 304 keeps the cache; 200 is validated before it is saved;
 * 404, errors and timeouts keep what we have.
 */
object ContentRefresh {
    private const val TIMEOUT_MS = 8_000
    private val started = AtomicBoolean(false)

    fun startOnce(context: Context) {
        if (!started.compareAndSet(false, true)) return
        val store = ContentStore(context)
        thread(name = "content-refresh", isDaemon = true) {
            runCatching {
                val etag = if (store.readJson() != null) store.etag() else null
                val url = URL(BuildConfig.CONFIG_BASE_URL + "apps/" + BuildConfig.CONFIG_APP_SLUG + "/content")
                val connection = url.openConnection() as HttpURLConnection
                try {
                    connection.connectTimeout = TIMEOUT_MS
                    connection.readTimeout = TIMEOUT_MS
                    connection.setRequestProperty("Accept", "application/json")
                    if (etag != null) connection.setRequestProperty("If-None-Match", etag)
                    val code = connection.responseCode
                    val body = if (code == 200) connection.inputStream.bufferedReader().use { it.readText() } else null
                    val decision = ContentRules.onResponse(code, body, connection.getHeaderField("ETag"))
                    if (decision is ContentRules.Refresh.Save) store.save(decision.body, decision.etag)
                } finally {
                    connection.disconnect()
                }
            }
        }
    }
}
