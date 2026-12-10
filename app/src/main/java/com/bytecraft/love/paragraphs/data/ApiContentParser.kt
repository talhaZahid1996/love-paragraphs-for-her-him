package com.bytecraft.love.paragraphs.data

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * Parses the content API document (`GET /apps/love-paragraphs/content`, see the backend's
 * docs/API_CONTRACT.md, "Content document"). Unknown keys are ignored; an invalid category or item is
 * skipped (no id, no text, unknown category, unknown or missing `attributes.audience`, duplicate id).
 * Returns null when the document as a whole is unusable (not JSON, another app, no valid item), so the
 * caller keeps what it has.
 */
object ApiContentParser {
    const val APP_SLUG = "love-paragraphs"

    fun parse(json: String?): Content? {
        if (json.isNullOrBlank()) return null
        return try {
            val root = JSONObject(json)
            val app = root.optString("app", "")
            if (app.isNotEmpty() && app != APP_SLUG) return null
            val topics = parseTopics(root.optJSONArray("categories") ?: return null)
            val keys = topics.map { it.key }.toSet()
            val paragraphs = parseItems(root.optJSONArray("items") ?: return null, keys)
            if (paragraphs.isEmpty()) return null
            Content(Content.Source.API_CACHE, root.optInt("version", 0), topics, paragraphs)
        } catch (_: JSONException) {
            null
        }
    }

    private fun parseTopics(array: JSONArray): List<Topic> {
        val seen = HashSet<String>()
        val sorted = ArrayList<Pair<Int, Topic>>()
        for (i in 0 until array.length()) {
            val c = array.optJSONObject(i) ?: continue
            val id = c.optString("id", "").trim()
            val name = c.optString("name", "").trim()
            if (id.isEmpty() || name.isEmpty() || !seen.add(id)) continue
            val subtitle = if (c.isNull("subtitle")) "" else c.optString("subtitle", "").trim()
            sorted += c.optInt("sort", i) to Topic(id, name, subtitle)
        }
        return sorted.sortedBy { it.first }.map { it.second } // stable: ties keep document order
    }

    private fun parseItems(array: JSONArray, topicKeys: Set<String>): List<Paragraph> {
        val seen = HashSet<String>()
        val sorted = ArrayList<Pair<Int, Paragraph>>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val id = item.optString("id", "").trim()
            val topic = if (item.isNull("category")) "" else item.optString("category", "")
            val text = item.optString("text", "").trim()
            val audience = Audience.parse(item.optJSONObject("attributes")?.optString("audience", ""))
            if (id.isEmpty() || text.isEmpty() || topic !in topicKeys || audience == null || !seen.add(id)) continue
            sorted += item.optInt("sort", i) to Paragraph(id, audience, topic, text)
        }
        return sorted.sortedBy { it.first }.map { it.second }
    }
}
