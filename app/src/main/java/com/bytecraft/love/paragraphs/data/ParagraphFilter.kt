package com.bytecraft.love.paragraphs.data

/** Pure list logic shared by Home, Topic, Favourites and Reader (unit tested). */
object ParagraphFilter {

    /** Paragraphs of one audience + topic, in bundle order. */
    fun forTopic(all: List<Paragraph>, audience: Audience, topic: Topic): List<Paragraph> =
        all.filter { it.audience == audience && it.topic == topic }

    /** Favourites in bundle order (stable, independent of the order they were saved in). */
    fun favourites(all: List<Paragraph>, favouriteIds: Set<String>): List<Paragraph> =
        all.filter { it.id in favouriteIds }

    fun countsByTopic(all: List<Paragraph>, audience: Audience): Map<Topic, Int> =
        Topic.entries.associateWith { topic -> all.count { it.audience == audience && it.topic == topic } }

    /** Index of [id] in [list], or 0 when it is not there. */
    fun indexOf(list: List<Paragraph>, id: String?): Int =
        list.indexOfFirst { it.id == id }.coerceAtLeast(0)
}
