package com.bytecraft.love.paragraphs.data

import org.json.JSONObject

/** Parses assets/paragraphs.json. Unknown audiences/topics and blank texts are skipped. */
object ParagraphParser {
    fun parse(json: String): List<Paragraph> {
        val array = JSONObject(json).getJSONArray("paragraphs")
        val result = ArrayList<Paragraph>(array.length())
        for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)
            val topic = Topic.fromKey(item.optString("topic")) ?: continue
            val audienceKey = item.optString("audience")
            val audience = Audience.entries.firstOrNull { it.key == audienceKey } ?: continue
            val text = item.optString("text").trim()
            val id = item.optString("id")
            if (text.isEmpty() || id.isEmpty()) continue
            result += Paragraph(id, audience, topic, text)
        }
        return result
    }
}
