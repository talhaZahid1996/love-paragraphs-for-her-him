package com.bytecraft.love.paragraphs

import com.bytecraft.love.paragraphs.data.ApiContentParser
import com.bytecraft.love.paragraphs.data.Audience
import com.bytecraft.love.paragraphs.data.Content
import com.bytecraft.love.paragraphs.data.ContentRules
import com.bytecraft.love.paragraphs.data.KnownTopic
import com.bytecraft.love.paragraphs.data.Paragraph
import com.bytecraft.love.paragraphs.data.ParagraphParser
import com.bytecraft.love.paragraphs.data.Topic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ApiContentTest {

    /** The contract's example (backend docs/API_CONTRACT.md, `love-paragraphs`), plus unknown keys. */
    private val example = """
        {
          "app": "love-paragraphs",
          "version": 3,
          "updated_at": "2026-12-10T16:38:49+00:00",
          "new_top_level_key": {"x": 1},
          "categories": [
            {"id": "long_love", "name": "Long Love Paragraphs", "subtitle": "The big, heartfelt ones", "translations": {}, "sort": 0},
            {"id": "goodnight", "name": "Goodnight", "subtitle": null, "translations": {}, "sort": 1, "colour": "red"}
          ],
          "items": [
            {"id": "her_long_love_01", "category": "long_love",
             "text": "Out of nowhere today I tried to pin down when exactly I fell for you, {name}.",
             "attributes": {"audience": "her", "mood": "soft"}, "sort": 0}
          ]
        }
    """.trimIndent()

    /** The live response saved on 2026-12-10 (version 3, 240 items). */
    private val live by lazy { File("src/test/resources/api_content_love_paragraphs_v3.json").readText() }

    private val bundled by lazy {
        val topics = KnownTopic.entries.map { Topic(it.key, it.key, "") }
        ParagraphParser.parse(File("src/main/assets/paragraphs.json").readText(), topics)
    }

    @Test fun parsesTheContractExample() {
        val c = ApiContentParser.parse(example)!!
        assertEquals(Content.Source.API_CACHE, c.source)
        assertEquals(3, c.version)
        assertEquals(listOf("long_love", "goodnight"), c.topics.map { it.key })
        assertEquals("Long Love Paragraphs", c.topics[0].title)
        assertEquals("", c.topics[1].blurb) // null subtitle
        val p = c.paragraphs.single()
        assertEquals("her_long_love_01", p.id)
        assertEquals(Audience.HER, p.audience)
        assertEquals("long_love", p.topic)
    }

    @Test fun parsesTheLiveDocumentLikeTheBundle() {
        val c = ApiContentParser.parse(live)!!
        assertEquals(240, c.paragraphs.size)
        assertEquals(KnownTopic.entries.map { it.key }, c.topics.map { it.key })
        assertEquals(bundled.paragraphs.map { it.id }.toSet(), c.paragraphs.map { it.id }.toSet())
    }

    @Test fun ordersBySortThenDocumentOrder() {
        val json = """{"categories":[{"id":"b","name":"B","sort":2},{"id":"a","name":"A","sort":1}],
            "items":[{"id":"x","category":"a","text":"x","attributes":{"audience":"him"},"sort":5},
                     {"id":"y","category":"a","text":"y","attributes":{"audience":"him"},"sort":1},
                     {"id":"z","category":"b","text":"z","attributes":{"audience":"him"},"sort":1}]}"""
        val c = ApiContentParser.parse(json)!!
        assertEquals(listOf("a", "b"), c.topics.map { it.key })
        assertEquals(listOf("y", "z", "x"), c.paragraphs.map { it.id })
    }

    @Test fun skipsInvalidItems() {
        val json = """{"categories":[{"id":"sorry","name":"I'm Sorry"},{"id":"","name":"no id"},{"id":"x","name":""}],
            "items":[
              {"id":"ok","category":"sorry","text":"fine","attributes":{"audience":"her"}},
              {"id":"ok","category":"sorry","text":"duplicate","attributes":{"audience":"her"}},
              {"id":"","category":"sorry","text":"no id","attributes":{"audience":"her"}},
              {"id":"a","category":"sorry","text":"  ","attributes":{"audience":"her"}},
              {"id":"b","category":"missing","text":"t","attributes":{"audience":"her"}},
              {"id":"c","category":null,"text":"t","attributes":{"audience":"her"}},
              {"id":"d","category":"sorry","text":"t","attributes":{"audience":"them"}},
              {"id":"e","category":"sorry","text":"t"},
              {"id":"f","category":"sorry","text":"t","attributes":"bad"},
              "not an object", 42
            ]}"""
        val c = ApiContentParser.parse(json)!!
        assertEquals(listOf("ok"), c.paragraphs.map { it.id })
        assertEquals(listOf("sorry"), c.topics.map { it.key })
    }

    @Test fun badDocumentsAreRejected() {
        assertNull(ApiContentParser.parse(null))
        assertNull(ApiContentParser.parse(""))
        assertNull(ApiContentParser.parse("{\"message\":\"Unknown app.\"}"))
        assertNull(ApiContentParser.parse("<html>oops</html>"))
        assertNull(ApiContentParser.parse("{\"categories\": [], \"items\": [")) // truncated
        assertNull(ApiContentParser.parse("[1,2]"))
        assertNull(ApiContentParser.parse(example.replace("\"love-paragraphs\"", "\"pyar-shayari\"")))
        assertNull(ApiContentParser.parse("{\"categories\":[{\"id\":\"a\",\"name\":\"A\"}],\"items\":[]}"))
    }

    @Test fun loadOrderIsCacheThenBundled() {
        var bundledUsed = 0
        val fallback = { bundledUsed++; bundled }
        assertEquals(Content.Source.API_CACHE, ContentRules.choose(example, fallback).source)
        assertEquals(0, bundledUsed)
        assertSame(bundled, ContentRules.choose(null, fallback))
        assertSame(bundled, ContentRules.choose("{broken", fallback))
        assertEquals(2, bundledUsed)
    }

    @Test fun notModifiedAndErrorsKeepTheCache() {
        assertEquals(ContentRules.Refresh.Keep, ContentRules.onResponse(304, null, "W/\"love-paragraphs-v3\""))
        assertEquals(ContentRules.Refresh.Keep, ContentRules.onResponse(404, "{\"message\":\"Unknown app.\"}", null))
        assertEquals(ContentRules.Refresh.Keep, ContentRules.onResponse(500, null, null))
        assertEquals(ContentRules.Refresh.Keep, ContentRules.onResponse(200, "{not json", "\"x\""))
        assertEquals(ContentRules.Refresh.Keep, ContentRules.onResponse(200, null, "\"x\""))
    }

    @Test fun validNewDocumentIsSavedWithItsEtag() {
        val r = ContentRules.onResponse(200, example, "W/\"love-paragraphs-v3\"")
        assertTrue(r is ContentRules.Refresh.Save)
        r as ContentRules.Refresh.Save
        assertEquals(example, r.body)
        assertEquals("W/\"love-paragraphs-v3\"", r.etag)
    }

    @Test fun favouritesKeepMatchingIds() {
        val current = ApiContentParser.parse(live)!!.paragraphs
        val saved = setOf("her_long_love_01", "him_sorry_03")
        assertSame(saved, ContentRules.migrateFavourites(saved, bundled.paragraphs, current))
    }

    @Test fun favouritesMapToNewIdsByText() {
        val previous = listOf(
            Paragraph("old_1", Audience.HER, "sorry", "I was wrong,  {name}."),
            Paragraph("old_2", Audience.HIM, "goodnight", "Sleep well, {name}.")
        )
        val current = listOf(
            Paragraph("sorry-001", Audience.HER, "sorry", "I was wrong, {name}."),
            Paragraph("night-007", Audience.HIM, "goodnight", "Sleep well, {name}."),
            Paragraph("kept", Audience.HER, "sorry", "Something else.")
        )
        val migrated = ContentRules.migrateFavourites(setOf("old_1", "old_2", "kept", "gone"), previous, current)
        assertEquals(setOf("sorry-001", "night-007", "kept", "gone"), migrated)
        assertNotNull(migrated)
    }
}
