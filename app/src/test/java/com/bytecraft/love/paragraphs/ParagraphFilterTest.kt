package com.bytecraft.love.paragraphs

import com.bytecraft.love.paragraphs.data.Audience
import com.bytecraft.love.paragraphs.data.LengthBadge
import com.bytecraft.love.paragraphs.data.Paragraph
import com.bytecraft.love.paragraphs.data.ParagraphFilter
import com.bytecraft.love.paragraphs.data.Content
import com.bytecraft.love.paragraphs.data.Topic
import org.junit.Assert.assertEquals
import org.junit.Test

class ParagraphFilterTest {

    private fun p(id: String, audience: Audience, topic: String, words: Int = 80) =
        Paragraph(id, audience, topic, List(words) { "w" }.joinToString(" "))

    private val all = listOf(
        p("h1", Audience.HER, "goodnight"),
        p("m1", Audience.HIM, "goodnight"),
        p("h2", Audience.HER, "sorry"),
        p("h3", Audience.HER, "goodnight"),
        p("m2", Audience.HIM, "anniversary")
    )

    @Test
    fun `forTopic keeps only that audience and topic, in bundle order`() {
        assertEquals(listOf("h1", "h3"), ParagraphFilter.forTopic(all, Audience.HER, "goodnight").map { it.id })
        assertEquals(listOf("m1"), ParagraphFilter.forTopic(all, Audience.HIM, "goodnight").map { it.id })
        assertEquals(emptyList<String>(), ParagraphFilter.forTopic(all, Audience.HIM, "sorry").map { it.id })
    }

    @Test
    fun `favourites follow bundle order and ignore unknown ids`() {
        val favs = ParagraphFilter.favourites(all, setOf("m2", "h1", "gone"))
        assertEquals(listOf("h1", "m2"), favs.map { it.id })
    }

    @Test
    fun `counts by topic`() {
        val counts = ParagraphFilter.countsByTopic(all, Audience.HER)
        assertEquals(2, counts["goodnight"])
        assertEquals(1, counts["sorry"])
        assertEquals(null, counts["miss_you"])
    }

    @Test
    fun `topics without paragraphs for the audience are hidden, order kept`() {
        val topics = listOf("anniversary", "sorry", "goodnight", "miss_you").map { Topic(it, it, "") }
        val content = Content(Content.Source.API_CACHE, 1, topics, all)
        assertEquals(listOf("sorry", "goodnight"), ParagraphFilter.visibleTopics(content, Audience.HER).map { it.key })
        assertEquals(listOf("anniversary", "goodnight"), ParagraphFilter.visibleTopics(content, Audience.HIM).map { it.key })
    }

    @Test
    fun `indexOf falls back to the first item`() {
        val list = ParagraphFilter.forTopic(all, Audience.HER, "goodnight")
        assertEquals(1, ParagraphFilter.indexOf(list, "h3"))
        assertEquals(0, ParagraphFilter.indexOf(list, "missing"))
        assertEquals(0, ParagraphFilter.indexOf(list, null))
    }

    @Test
    fun `word count and length badge bands`() {
        assertEquals(3, Paragraph.countWords("  one two\n\nthree "))
        assertEquals(0, Paragraph.countWords("   "))
        assertEquals(LengthBadge.SHORT, p("a", Audience.HER, "sorry", 100).badge)
        assertEquals(LengthBadge.MEDIUM, p("a", Audience.HER, "sorry", 101).badge)
        assertEquals(LengthBadge.MEDIUM, p("a", Audience.HER, "sorry", 170).badge)
        assertEquals(LengthBadge.LONG, p("a", Audience.HER, "sorry", 171).badge)
    }
}
