package com.bytecraft.love.paragraphs.data

import android.content.Context
import androidx.core.content.edit
import androidx.core.util.AtomicFile
import java.io.File
import java.io.IOException

/**
 * The cached API response (files/content_api.json, written atomically) and its ETag. The ETag is
 * stored only after the file write finished, so a half-written cache is never paired with an ETag.
 */
class ContentStore(context: Context) {
    private val app = context.applicationContext
    private val file = AtomicFile(File(app.filesDir, FILE))
    private val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun readJson(): String? = try {
        file.readFully().toString(Charsets.UTF_8)
    } catch (_: IOException) {
        null
    }

    /** Sent as If-None-Match; only valid together with a readable cache. */
    fun etag(): String? = prefs.getString(KEY_ETAG, null)

    fun save(json: String, etag: String?): Boolean {
        val out = try {
            file.startWrite()
        } catch (_: IOException) {
            return false
        }
        return try {
            out.write(json.toByteArray(Charsets.UTF_8))
            file.finishWrite(out)
            prefs.edit(commit = true) { if (etag.isNullOrBlank()) remove(KEY_ETAG) else putString(KEY_ETAG, etag) }
            true
        } catch (_: IOException) {
            file.failWrite(out)
            false
        }
    }

    private companion object {
        const val FILE = "content_api.json"
        const val PREFS = "content_cache"
        const val KEY_ETAG = "etag"
    }
}
