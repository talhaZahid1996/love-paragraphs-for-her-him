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
    fun `first ad after the 3rd preview, then every 8`() {
        assertEquals(listOf(3, 11), previewsBeforeAds(15))
        assertEquals(listOf(3, 11, 19), previewsBeforeAds(25))
        assertEquals(listOf(3, 12), adPositions(15))
    }

    @Test
    fun `no trailing ad and none in tiny lists`() {
        assertEquals(emptyList<Int>(), previewsBeforeAds(3))
        assertEquals(listOf(3), previewsBeforeAds(4))
        assertEquals(listOf(3), previewsBeforeAds(11))
        assertEquals(emptyList<Int>(), previewsBeforeAds(0))
    }

    @Test
    fun `slots are numbered in order and items keep their index`() {
        val rows = ListAdPlan.build(List(20) { "p$it" })
        assertEquals(listOf(0, 1, 2), rows.filterIsInstance<ListAdPlan.Row.Ad>().map { it.slot })
        assertEquals((0 until 20).toList(), rows.filterIsInstance<ListAdPlan.Row.Item<String>>().map { it.itemIndex })
    }
}
