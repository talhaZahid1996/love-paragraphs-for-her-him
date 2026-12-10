package com.bytecraft.love.paragraphs.data

import androidx.annotation.StringRes
import com.bytecraft.love.paragraphs.R

enum class Audience(val key: String, @StringRes val label: Int) {
    HER("her", R.string.audience_her),
    HIM("him", R.string.audience_him);

    companion object {
        fun fromKey(key: String?): Audience = entries.firstOrNull { it.key == key } ?: HER

        /** Null for an unknown value (the item is then skipped). */
        fun parse(key: String?): Audience? = entries.firstOrNull { it.key == key }
    }
}

/**
 * A topic as the app shows it. With API content the title / blurb come from the API categories
 * (`name` / `subtitle`) in the API's order; with the bundled JSON they come from [KnownTopic].
 * A topic the app has no art for still works (generic shape on Home).
 */
data class Topic(val key: String, val title: String, val blurb: String)

/** The eight launch topics: bundled-content titles (strings.xml) and their Home order. */
enum class KnownTopic(val key: String, @StringRes val title: Int, @StringRes val blurb: Int) {
    LONG_LOVE("long_love", R.string.topic_long_love, R.string.topic_long_love_blurb),
    GOODNIGHT("goodnight", R.string.topic_goodnight, R.string.topic_goodnight_blurb),
    GOOD_MORNING("good_morning", R.string.topic_good_morning, R.string.topic_good_morning_blurb),
    SORRY("sorry", R.string.topic_sorry, R.string.topic_sorry_blurb),
    MISS_YOU("miss_you", R.string.topic_miss_you, R.string.topic_miss_you_blurb),
    ANNIVERSARY("anniversary", R.string.topic_anniversary, R.string.topic_anniversary_blurb),
    AFTER_FIGHT("after_fight", R.string.topic_after_fight, R.string.topic_after_fight_blurb),
    JUST_BECAUSE("just_because", R.string.topic_just_because, R.string.topic_just_because_blurb);

    companion object {
        fun fromKey(key: String?): KnownTopic? = entries.firstOrNull { it.key == key }
    }
}

enum class LengthBadge(@StringRes val label: Int) {
    SHORT(R.string.badge_short),
    MEDIUM(R.string.badge_medium),
    LONG(R.string.badge_long);

    companion object {
        const val SHORT_MAX_WORDS = 100
        const val MEDIUM_MAX_WORDS = 170

        fun forWordCount(words: Int): LengthBadge = when {
            words <= SHORT_MAX_WORDS -> SHORT
            words <= MEDIUM_MAX_WORDS -> MEDIUM
            else -> LONG
        }
    }
}

data class Paragraph(
    val id: String,
    val audience: Audience,
    /** A [Topic.key]. */
    val topic: String,
    /** Raw text with `{name}` placeholders; render through NameInserter. */
    val text: String
) {
    val wordCount: Int = countWords(text)
    val badge: LengthBadge = LengthBadge.forWordCount(wordCount)

    companion object {
        private val WHITESPACE = Regex("\\s+")

        fun countWords(text: String): Int {
            val trimmed = text.trim()
            return if (trimmed.isEmpty()) 0 else trimmed.split(WHITESPACE).size
        }
    }
}
