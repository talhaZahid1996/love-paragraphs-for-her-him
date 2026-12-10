package com.bytecraft.love.paragraphs.data

import android.content.Context

/**
 * The content for this process: the cached API response if there is a valid one, else the bundled
 * assets/paragraphs.json. Loaded once (never waits on the network) and kept in memory; a newer API
 * document saved by [ContentRefresh] is used from the next start.
 */
object ParagraphRepository {
    private const val ASSET = "paragraphs.json"

    @Volatile
    private var cache: Content? = null

    fun content(context: Context): Content {
        cache?.let { return it }
        synchronized(this) {
            cache?.let { return it }
            val app = context.applicationContext
            val content = ContentRules.choose(ContentStore(app).readJson()) { bundled(app) }
            if (content.source == Content.Source.API_CACHE) migrateFavourites(app, content)
            cache = content
            return content
        }
    }

    fun all(context: Context): List<Paragraph> = content(context).paragraphs

    /** Warms the cache off the main thread. */
    fun preload(context: Context, onLoaded: (Content) -> Unit = {}) {
        val app = context.applicationContext
        Thread({ onLoaded(content(app)) }, "content-load").start()
    }

    private fun bundled(context: Context): Content {
        val json = context.assets.open(ASSET).bufferedReader().use { it.readText() }
        val topics = KnownTopic.entries.map { Topic(it.key, context.getString(it.title), context.getString(it.blurb)) }
        return ParagraphParser.parse(json, topics)
    }

    /** Favourites saved against bundled ids that the API no longer uses get the API item's id. */
    private fun migrateFavourites(context: Context, content: Content) {
        val prefs = UserPrefs(context)
        val saved = prefs.favouriteIds
        val ids = content.paragraphs.map { it.id }.toSet()
        if (saved.all { it in ids }) return
        val migrated = ContentRules.migrateFavourites(saved, bundled(context).paragraphs, content.paragraphs)
        if (migrated != saved) prefs.replaceFavourites(migrated)
    }
}
