package com.bytecraft.love.paragraphs.data

import org.json.JSONException
import org.json.JSONObject

/**
 * Parses the bundled assets/paragraphs.json (offline / first-launch content). [topics] are the
 * launch topics with their strings.xml titles. Items with an unknown audience or topic, or with no id
 * or text, are skipped.
 */
object ParagraphParser {
    fun parse(json: String, topics: List<Topic>): Content {
        val keys = topics.map { it.key }.toSet()
        val result = ArrayList<Paragraph>()
        var version = 0
        try {
            val root = JSONObject(json)
            version = root.optInt("version", 0)
            val array = root.optJSONArray("paragraphs")
            if (array != null) for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val topic = item.optString("topic").takeIf { it in keys } ?: continue
                val audience = Audience.parse(item.optString("audience")) ?: continue
                val text = item.optString("text").trim()
                val id = item.optString("id")
                if (text.isEmpty() || id.isEmpty()) continue
                result += Paragraph(id, audience, topic, text)
            }
        } catch (_: JSONException) {
            // A broken bundle would be a build bug (BundledContentTest); show nothing rather than crash.
        }
        return Content(Content.Source.BUNDLED, version, topics, result)
    }
}
