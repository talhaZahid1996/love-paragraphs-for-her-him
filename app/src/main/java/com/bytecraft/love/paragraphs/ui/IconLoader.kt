package com.bytecraft.love.paragraphs.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import android.widget.ImageView
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.Executors

/**
 * A small icon loader for the "More apps" screen (a few 128 px Play icons, so no image library). Memory cache, then
 * a disk cache in cacheDir (kept between starts, so icons show offline after the first view), then the network.
 * A failed load leaves the placeholder. The view's tag guards against a late result landing on a reused view.
 */
object IconLoader {

    private const val MAX_BYTES = 512 * 1024
    private const val TIMEOUT_MS = 6_000

    private val memory = LruCache<String, Bitmap>(24)
    private val pool = Executors.newFixedThreadPool(2)
    private val main = Handler(Looper.getMainLooper())

    fun load(view: ImageView, url: String?, placeholder: Int) {
        view.tag = url
        if (url == null) {
            view.setImageResource(placeholder)
            return
        }
        memory.get(url)?.let { view.setImageBitmap(it); return }
        view.setImageResource(placeholder)
        val dir = File(view.context.applicationContext.cacheDir, "our_apps_icons")
        pool.execute {
            val bitmap = runCatching { fromDisk(dir, url) ?: download(dir, url) }.getOrNull() ?: return@execute
            memory.put(url, bitmap)
            main.post { if (view.tag == url) view.setImageBitmap(bitmap) }
        }
    }

    private fun fromDisk(dir: File, url: String): Bitmap? {
        val file = File(dir, key(url))
        return if (file.isFile) BitmapFactory.decodeFile(file.path) else null
    }

    private fun download(dir: File, url: String): Bitmap? {
        val connection = URL(url).openConnection() as HttpURLConnection
        val bytes = try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            if (connection.responseCode !in 200..299) return null
            connection.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8 * 1024)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    out.write(buffer, 0, n)
                    if (out.size() > MAX_BYTES) return null
                }
                out.toByteArray()
            }
        } finally {
            connection.disconnect()
        }
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        runCatching {
            dir.mkdirs()
            val tmp = File(dir, key(url) + ".tmp")
            tmp.writeBytes(bytes)
            tmp.renameTo(File(dir, key(url)))
        }
        return bitmap
    }

    private fun key(url: String): String =
        MessageDigest.getInstance("SHA-256").digest(url.toByteArray()).joinToString("") { "%02x".format(it) }
}
