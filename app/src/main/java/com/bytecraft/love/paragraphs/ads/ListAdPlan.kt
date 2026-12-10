package com.bytecraft.love.paragraphs.ads

/**
 * Where native ads go in a topic list (this app's own layout): one after the 2nd preview, then one
 * after every further 4 previews (after the 6th, 10th, 14th, ...). An ad is only placed between previews,
 * never as the last row, so a short list ends with content.
 */
object ListAdPlan {
    const val FIRST_AFTER = 2
    const val EVERY = 4

    sealed interface Row<out T> {
        data class Item<T>(val value: T, val itemIndex: Int) : Row<T>
        data class Ad(val slot: Int) : Row<Nothing>
    }

    fun <T> build(items: List<T>, firstAfter: Int = FIRST_AFTER, every: Int = EVERY): List<Row<T>> {
        val rows = ArrayList<Row<T>>(items.size + items.size / every + 1)
        var slot = 0
        items.forEachIndexed { index, item ->
            rows += Row.Item(item, index)
            val shown = index + 1
            val isAdPoint = shown == firstAfter || (shown > firstAfter && (shown - firstAfter) % every == 0)
            if (isAdPoint && shown < items.size) rows += Row.Ad(slot++)
        }
        return rows
    }
}
