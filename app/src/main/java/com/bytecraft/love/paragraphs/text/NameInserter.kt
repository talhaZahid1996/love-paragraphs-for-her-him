package com.bytecraft.love.paragraphs.text

/**
 * Puts the partner's name into a paragraph. Every bundled text addresses the reader with `{name}`
 * ("Good night, {name}."). With no name the neutral endearment [FALLBACK] ("love") is used.
 * A replacement at the start of a sentence gets a capital first letter; elsewhere the name is kept
 * exactly as typed (so "love" stays lower-case mid-sentence).
 */
object NameInserter {
    const val TOKEN = "{name}"
    const val FALLBACK = "love"
    const val MAX_NAME_LENGTH = 30

    private val WHITESPACE = Regex("\\s+")

    /** Trims, collapses inner whitespace, strips braces and caps the length. */
    fun clean(raw: String?): String =
        raw.orEmpty()
            .replace("{", "")
            .replace("}", "")
            .replace(WHITESPACE, " ")
            .trim()
            .take(MAX_NAME_LENGTH)
            .trim()

    fun apply(text: String, name: String?): String {
        val value = clean(name).ifEmpty { FALLBACK }
        if (!text.contains(TOKEN)) return text
        val out = StringBuilder(text.length + value.length * 2)
        var from = 0
        while (true) {
            val at = text.indexOf(TOKEN, from)
            if (at < 0) break
            out.append(text, from, at)
            out.append(if (isSentenceStart(out)) value.replaceFirstChar { it.uppercaseChar() } else value)
            from = at + TOKEN.length
        }
        out.append(text, from, text.length)
        return out.toString()
    }

    /** True when the text written so far ends a sentence (or is empty / ends a line). */
    internal fun isSentenceStart(before: CharSequence): Boolean {
        var i = before.length - 1
        while (i >= 0 && before[i] == ' ') i--
        if (i < 0) return true
        var c = before[i]
        // Allow a closing quote/bracket after the punctuation: ...done." {name}
        if (c == '"' || c == '\'' || c == ')') {
            i--
            if (i < 0) return true
            c = before[i]
        }
        return c == '.' || c == '!' || c == '?' || c == '\n'
    }
}
