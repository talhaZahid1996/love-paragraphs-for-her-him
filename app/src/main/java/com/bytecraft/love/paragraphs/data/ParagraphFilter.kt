package com.bytecraft.love.paragraphs.data

/** Pure list logic shared by Home, Topic, Favourites and Reader (unit tested). */
object ParagraphFilter {

    /** Paragraphs of one audience + topic, in content order. */
    fun forTopic(all: List<Paragraph>, audience: Audience, topic: String): List<Paragraph> =
        all.filter { it.audience == audience && it.topic == topic }

    /** Favourites in content order (stable, independent of the order they were saved in). */
    fun favourites(all: List<Paragraph>, favouriteIds: Set<String>): List<Paragraph> =
        all.filter { it.id in favouriteIds }

    fun countsByTopic(all: List<Paragraph>, audience: Audience): Map<String, Int> =
        all.filter { it.audience == audience }.groupingBy { it.topic }.eachCount()

    /** Home's topics for one audience: content order, topics without paragraphs for it hidden. */
    fun visibleTopics(content: Content, audience: Audience): List<Topic> {
        val counts = countsByTopic(content.paragraphs, audience)
        return content.topics.filter { (counts[it.key] ?: 0) > 0 }
    }

    /** Index of [id] in [list], or 0 when it is not there. */
    fun indexOf(list: List<Paragraph>, id: String?): Int =
        list.indexOfFirst { it.id == id }.coerceAtLeast(0)
}
