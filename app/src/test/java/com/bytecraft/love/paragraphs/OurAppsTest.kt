package com.bytecraft.love.paragraphs

import com.bytecraft.love.paragraphs.config.AppConfigParser
import com.bytecraft.love.paragraphs.config.OurApp
import com.bytecraft.love.paragraphs.config.OurAppsLinks
import com.bytecraft.love.paragraphs.config.OurAppsParser
import com.bytecraft.love.paragraphs.config.OurAppsSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class OurAppsTest {

    private val self = "com.bytecraft.love.paragraphs.for.her.him.texts"

    private val bundled by lazy { OurAppsParser.parse(File("src/main/assets/our_apps.json").readText()) }

    @Test
    fun `parses a full entry`() {
        val apps = OurAppsParser.parse(
            """[{"iconUrl":"https://play-lh.googleusercontent.com/x=s128","description":" Wishes ","name":"Birthday","package":"com.a.b"}]"""
        )
        assertEquals(listOf(OurApp("com.a.b", "Birthday", "Wishes", "https://play-lh.googleusercontent.com/x=s128")), apps)
    }

    @Test
    fun `bad input gives an empty list and never throws`() {
        for (bad in listOf(null, "", "  ", "not json", "{}", """{"package":"com.a.b"}""", "[1,2]", "[", "null")) {
            assertTrue(bad.toString(), OurAppsParser.parse(bad).isEmpty())
        }
    }

    @Test
    fun `bad entries are skipped and the rest survive`() {
        val apps = OurAppsParser.parse(
            """[
              {"package":"com.ok.one","name":"One"},
              {"package":"","name":"No package"},
              {"package":"com.no.name"},
              {"package":"bad package!","name":"Bad"},
              {"package":"nodots","name":"No dots"},
              {"package":12,"name":"Number"},
              "a string",
              null,
              {"package":"com.ok.one","name":"Duplicate"},
              {"package":"com.ok.two","name":"Two","iconUrl":"http://insecure/icon","description":5}
            ]"""
        )
        assertEquals(listOf("com.ok.one", "com.ok.two"), apps.map { it.packageName })
        assertEquals("One", apps[0].name)
        assertNull(apps[1].iconUrl)
        assertEquals("", apps[1].description)
    }

    @Test
    fun `keeps at most MAX_APPS`() {
        val json = (1..50).joinToString(",", "[", "]") { """{"package":"com.app.n$it","name":"N$it"}""" }
        assertEquals(OurAppsParser.MAX_APPS, OurAppsParser.parse(json).size)
    }

    @Test
    fun `this app is filtered out`() {
        val apps = OurAppsParser.withoutSelf(bundled, self)
        assertFalse(apps.any { it.packageName == self })
        assertEquals(bundled.size - 1, apps.size)
    }

    @Test
    fun `remote list wins, empty or missing remote falls back to bundled`() {
        val remote = listOf(OurApp("com.remote.app", "Remote", "", null), OurApp(self, "Me", "", null))
        assertEquals(listOf("com.remote.app"), OurAppsSource.choose(remote, bundled, self).map { it.packageName })
        assertEquals(bundled.size - 1, OurAppsSource.choose(null, bundled, self).size)
        assertEquals(bundled.size - 1, OurAppsSource.choose(emptyList(), bundled, self).size)
    }

    @Test
    fun `bundled list has 7 live apps, Good Morning stays off until its Play page is live`() {
        assertEquals(7, bundled.size)
        assertFalse(bundled.any { it.packageName == "com.bytecraft.good.morning.night.love.messages" })
        assertTrue(bundled.all { it.iconUrl != null && it.description.isNotEmpty() })
        assertTrue(bundled.any { it.packageName == self })
    }

    @Test
    fun `active false hides an entry, missing or true shows it`() {
        val apps = OurAppsParser.parse(
            """[{"package":"com.a.off","name":"Off","active":false},
               {"package":"com.a.on","name":"On","active":true},
               {"package":"com.a.default","name":"Default"}]"""
        )
        assertEquals(listOf("com.a.on", "com.a.default"), apps.map { it.packageName })
    }

    @Test
    fun `config our_apps is read as an array or a json string, bad values are null`() {
        val array = AppConfigParser.parse("""{"our_apps":[{"package":"com.a.b","name":"A"}]}""")
        assertEquals(listOf("com.a.b"), array?.ourApps?.map { it.packageName })
        val string = AppConfigParser.parse("""{"our_apps":"[{\"package\":\"com.a.b\",\"name\":\"A\"}]"}""")
        assertEquals(listOf("com.a.b"), string?.ourApps?.map { it.packageName })
        for (body in listOf("""{}""", """{"our_apps":[]}""", """{"our_apps":"oops"}""", """{"our_apps":{"a":1}}""")) {
            val config = AppConfigParser.parse(body)
            assertTrue(body, config != null)
            assertNull(body, config?.ourApps)
        }
    }

    @Test
    fun `short tile name stops at a colon or comma`() {
        fun short(name: String) = OurApp("com.a.b", name, "", null).shortName
        assertEquals("Romantic Love Messages", short("Romantic Love Messages, Quotes"))
        assertEquals("Ghatiya Prank Cam", short("Ghatiya Prank Cam: Photo Roast"))
        assertEquals("Love Shayari Urdu Hindi Poetry", short("Love Shayari Urdu Hindi Poetry"))
        assertEquals(":odd", short(":odd"))
    }

    @Test
    fun `play links carry the package and the referrer`() {
        assertEquals("market://details?id=com.a.b&referrer=${OurAppsLinks.REFERRER}", OurAppsLinks.marketUrl("com.a.b"))
        assertTrue(OurAppsLinks.webUrl("com.a.b").startsWith("https://play.google.com/store/apps/details?id=com.a.b&"))
    }
}
