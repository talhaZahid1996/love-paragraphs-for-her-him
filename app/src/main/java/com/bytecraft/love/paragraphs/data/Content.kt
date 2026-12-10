package com.bytecraft.love.paragraphs.data

/** One complete content set: the API's (cached) or the bundled JSON. */
data class Content(
    val source: Source,
    val version: Int,
    /** In display order. */
    val topics: List<Topic>,
    /** In display order within each topic. */
    val paragraphs: List<Paragraph>
) {
    enum class Source { API_CACHE, BUNDLED }

    fun topic(key: String?): Topic? = topics.firstOrNull { it.key == key }
}
