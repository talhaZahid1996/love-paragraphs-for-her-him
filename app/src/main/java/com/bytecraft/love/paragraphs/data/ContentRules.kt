package com.bytecraft.love.paragraphs.data

/** Pure rules for content loading, refresh and favourites (unit-tested). */
object ContentRules {

    /** Load order: the cached API response if it is still valid, else the bundled JSON. */
    fun choose(cachedApiJson: String?, bundled: () -> Content): Content =
        ApiContentParser.parse(cachedApiJson) ?: bundled()

    sealed interface Refresh {
        /** Keep the cache (and its ETag) as it is. */
        data object Keep : Refresh

        /** Replace the cache with [body] and remember [etag]; used from the next load. */
        data class Save(val body: String, val etag: String?) : Refresh
    }

    /** 200 with a valid document → save; 304, 404, any error or invalid JSON → keep what we have. */
    fun onResponse(code: Int, body: String?, etag: String?): Refresh =
        if (code == 200 && body != null && ApiContentParser.parse(body) != null) Refresh.Save(body, etag)
        else Refresh.Keep

    /**
     * Favourites are keyed by the paragraph id (the API item id). A saved id missing from [current] is
     * mapped to the current paragraph with the same text as the old one in [previous] (same audience and
     * topic first). Ids that cannot be mapped are kept, so a paragraph that comes back keeps its heart.
     */
    fun migrateFavourites(saved: Set<String>, previous: List<Paragraph>, current: List<Paragraph>): Set<String> {
        val currentIds = current.map { it.id }.toSet()
        if (saved.all { it in currentIds }) return saved
        val previousById = previous.associateBy { it.id }
        val result = LinkedHashSet<String>()
        for (id in saved) {
            if (id in currentIds) {
                result += id
                continue
            }
            val old = previousById[id]
            val match = old?.let { o ->
                val text = normalize(o.text)
                current.firstOrNull { it.audience == o.audience && it.topic == o.topic && normalize(it.text) == text }
                    ?: current.firstOrNull { normalize(it.text) == text }
            }
            result += match?.id ?: id
        }
        return result
    }

    private val SPACES = Regex("\\s+")
    private fun normalize(text: String) = text.trim().replace(SPACES, " ")
}
