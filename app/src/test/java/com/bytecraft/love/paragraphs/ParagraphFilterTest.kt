package com.bytecraft.love.paragraphs

import com.bytecraft.love.paragraphs.data.Audience
import com.bytecraft.love.paragraphs.data.LengthBadge
import com.bytecraft.love.paragraphs.data.Paragraph
import com.bytecraft.love.paragraphs.data.ParagraphFilter
import com.bytecraft.love.paragraphs.data.Topic
import org.junit.Assert.assertEquals
import org.junit.Test

class ParagraphFilterTest {

    private fun p(id: String, audience: Audience, topic: Topic, words: Int = 80) =
        Paragraph(id, audience, topic, List(words) { "w" }.joinToString(" "))

    private val all = listOf(
        p("h1", Audience.HER, Topic.GOODNIGHT),
        p("m1", Audience.HIM, Topic.GOODNIGHT),
        p("h2", Audience.HER, Topic.SORRY),
        p("h3", Audience.HER, Topic.GOODNIGHT),
        p("m2", Audience.HIM, Topic.ANNIVERSARY)
    )

    @Test
    fun `forTopic keeps only that audience and topic, in bundle order`() {
        assertEquals(listOf("h1", "h3"), ParagraphFilter.forTopic(all, Audience.HER, Topic.GOODNIGHT).map { it.id })
        assertEquals(listOf("m1"), ParagraphFilter.forTopic(all, Audience.HIM, Topic.GOODNIGHT).map { it.id })
        assertEquals(emptyList<String>(), ParagraphFilter.forTopic(all, Audience.HIM, Topic.SORRY).map { it.id })
    }

    @Test
    fun `favourites follow bundle order and ignore unknown ids`() {
        val favs = ParagraphFilter.favourites(all, setOf("m2", "h1", "gone"))
        assertEquals(listOf("h1", "m2"), favs.map { it.id })
    }

    @Test
    fun `counts by topic cover every topic`() {
        val counts = ParagraphFilter.countsByTopic(all, Audience.HER)
        assertEquals(Topic.entries.size, counts.size)
        assertEquals(2, counts[Topic.GOODNIGHT])
        assertEquals(1, counts[Topic.SORRY])
        assertEquals(0, counts[Topic.MISS_YOU])
    }

    @Test
    fun `indexOf falls back to the first item`() {
        val list = ParagraphFilter.forTopic(all, Audience.HER, Topic.GOODNIGHT)
        assertEquals(1, ParagraphFilter.indexOf(list, "h3"))
        assertEquals(0, ParagraphFilter.indexOf(list, "missing"))
        assertEquals(0, ParagraphFilter.indexOf(list, null))
    }

    @Test
    fun `word count and length badge bands`() {
        assertEquals(3, Paragraph.countWords("  one two\n\nthree "))
        assertEquals(0, Paragraph.countWords("   "))
        assertEquals(LengthBadge.SHORT, p("a", Audience.HER, Topic.SORRY, 100).badge)
        assertEquals(LengthBadge.MEDIUM, p("a", Audience.HER, Topic.SORRY, 101).badge)
        assertEquals(LengthBadge.MEDIUM, p("a", Audience.HER, Topic.SORRY, 170).badge)
        assertEquals(LengthBadge.LONG, p("a", Audience.HER, Topic.SORRY, 171).badge)
    }
}
