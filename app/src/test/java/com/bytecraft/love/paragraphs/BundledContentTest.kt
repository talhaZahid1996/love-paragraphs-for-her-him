package com.bytecraft.love.paragraphs

import com.bytecraft.love.paragraphs.data.Audience
import com.bytecraft.love.paragraphs.data.ParagraphFilter
import com.bytecraft.love.paragraphs.data.ParagraphParser
import com.bytecraft.love.paragraphs.data.KnownTopic
import com.bytecraft.love.paragraphs.data.Topic
import com.bytecraft.love.paragraphs.text.NameInserter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Checks the shipped assets/paragraphs.json (unit tests run with the module as working directory). */
class BundledContentTest {

    private val all by lazy {
        val topics = KnownTopic.entries.map { Topic(it.key, it.key, "") }
        ParagraphParser.parse(File("src/main/assets/paragraphs.json").readText(), topics).paragraphs
    }

    @Test
    fun `every audience and topic has 15 paragraphs`() {
        assertEquals(240, all.size)
        for (audience in Audience.entries) for (topic in KnownTopic.entries) {
            assertEquals("$audience/$topic", 15, ParagraphFilter.forTopic(all, audience, topic.key).size)
        }
        assertEquals(all.size, all.map { it.id }.toSet().size)
    }

    @Test
    fun `lengths stay within 60 to 250 words`() {
        all.forEach { assertTrue("${it.id}: ${it.wordCount}", it.wordCount in 60..250) }
    }

    @Test
    fun `every paragraph takes a name and none leaves a placeholder`() {
        all.forEach { p ->
            assertTrue(p.id, p.text.contains(NameInserter.TOKEN))
            assertFalse(p.id, NameInserter.apply(p.text, "").contains("{"))
            assertFalse(p.id, NameInserter.apply(p.text, "Taylor").contains("{"))
        }
    }
}
