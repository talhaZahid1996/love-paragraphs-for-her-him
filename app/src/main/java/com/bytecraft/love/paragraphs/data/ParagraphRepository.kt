package com.bytecraft.love.paragraphs.data

import android.content.Context

/** Bundled, offline content. Parsed once per process (~240 items) and kept in memory. */
object ParagraphRepository {
    private const val ASSET = "paragraphs.json"

    @Volatile
    private var cache: List<Paragraph>? = null

    fun all(context: Context): List<Paragraph> {
        cache?.let { return it }
        synchronized(this) {
            cache?.let { return it }
            val json = context.applicationContext.assets.open(ASSET).bufferedReader().use { it.readText() }
            return ParagraphParser.parse(json).also { cache = it }
        }
    }

    /** Warms the cache off the main thread. */
    fun preload(context: Context, onLoaded: (List<Paragraph>) -> Unit = {}) {
        val app = context.applicationContext
        Thread({ onLoaded(all(app)) }, "content-load").start()
    }
}
