package com.bytecraft.love.paragraphs

import com.bytecraft.love.paragraphs.ads.ListAdPlan
import org.junit.Assert.assertEquals
import org.junit.Test

class ListAdPlanTest {

    private fun adPositions(count: Int): List<Int> =
        ListAdPlan.build(List(count) { it }).mapIndexedNotNull { i, row -> if (row is ListAdPlan.Row.Ad) i else null }

    /** Number of previews before each ad row. */
    private fun previewsBeforeAds(count: Int): List<Int> {
        var seen = 0
        val result = mutableListOf<Int>()
        ListAdPlan.build(List(count) { it }).forEach { row ->
            if (row is ListAdPlan.Row.Ad) result += seen else seen++
        }
        return result
    }

    @Test
    fun `first ad after the 2nd preview, then after every 4th`() {
        assertEquals(listOf(2, 6, 10, 14), previewsBeforeAds(15))
        assertEquals(listOf(2, 6, 10, 14, 18), previewsBeforeAds(20))
        assertEquals(listOf(2, 7, 12, 17), adPositions(15))
    }

    @Test
    fun `no trailing ad and none in tiny lists`() {
        assertEquals(emptyList<Int>(), previewsBeforeAds(0))
        assertEquals(emptyList<Int>(), previewsBeforeAds(2))
        assertEquals(listOf(2), previewsBeforeAds(3))
        assertEquals(listOf(2), previewsBeforeAds(6))
        assertEquals(listOf(2, 6), previewsBeforeAds(7))
    }

    @Test
    fun `slots are numbered in order and items keep their index`() {
        val rows = ListAdPlan.build(List(15) { "p$it" })
        assertEquals(listOf(0, 1, 2, 3), rows.filterIsInstance<ListAdPlan.Row.Ad>().map { it.slot })
        assertEquals((0 until 15).toList(), rows.filterIsInstance<ListAdPlan.Row.Item<String>>().map { it.itemIndex })
    }
}
