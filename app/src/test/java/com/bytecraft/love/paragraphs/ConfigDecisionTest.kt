package com.bytecraft.love.paragraphs

import com.bytecraft.love.paragraphs.config.AppConfig
import com.bytecraft.love.paragraphs.config.AppConfigParser
import com.bytecraft.love.paragraphs.config.ConfigDecision
import com.bytecraft.love.paragraphs.config.StartupGate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfigDecisionTest {

    private val full = """
        {"maintenance":{"enabled":true,"message":"Back soon"},
         "update":{"min_version_code":3,"latest_version_code":5,"message":"New stuff"},
         "store_url":"https://play.google.com/store/apps/details?id=x"}
    """.trimIndent()

    @Test fun parsesEveryField() {
        val c = AppConfigParser.parse(full)!!
        assertTrue(c.maintenanceEnabled)
        assertEquals("Back soon", c.maintenanceMessage)
        assertEquals(3, c.minVersionCode)
        assertEquals(5, c.latestVersionCode)
        assertEquals("New stuff", c.updateMessage)
        assertEquals("https://play.google.com/store/apps/details?id=x", c.storeUrl)
    }

    @Test fun badOrEmptyBodyIsNull() {
        assertNull(AppConfigParser.parse(null))
        assertNull(AppConfigParser.parse(""))
        assertNull(AppConfigParser.parse("<html>502</html>"))
    }

    @Test fun missingFieldsFailOpen() {
        val c = AppConfigParser.parse("{}")!!
        assertEquals(StartupGate.NONE, ConfigDecision.decide(c, 1))
    }

    @Test fun noConfigFailsOpen() {
        assertEquals(StartupGate.NONE, ConfigDecision.decide(null, 1))
    }

    @Test fun maintenanceWinsOverEverything() {
        val c = AppConfig(maintenanceEnabled = true, minVersionCode = 9, latestVersionCode = 9)
        assertEquals(StartupGate.MAINTENANCE, ConfigDecision.decide(c, 1))
    }

    @Test fun hardUpdateBelowMinimum() {
        val c = AppConfig(minVersionCode = 2, latestVersionCode = 4)
        assertEquals(StartupGate.HARD_UPDATE, ConfigDecision.decide(c, 1))
        assertEquals(StartupGate.SOFT_UPDATE, ConfigDecision.decide(c, 2))
        assertEquals(StartupGate.SOFT_UPDATE, ConfigDecision.decide(c, 3))
        assertEquals(StartupGate.NONE, ConfigDecision.decide(c, 4))
        assertEquals(StartupGate.NONE, ConfigDecision.decide(c, 5))
    }

    @Test fun splashWaitsForFreshThenCacheThenGivesUp() {
        assertFalse(ConfigDecision.splashConfigReady(1_000, fetchDone = false, cacheRead = true))
        assertTrue(ConfigDecision.splashConfigReady(1_000, fetchDone = true, cacheRead = true))
        assertTrue(ConfigDecision.splashConfigReady(3_000, fetchDone = false, cacheRead = true))
        assertFalse(ConfigDecision.splashConfigReady(3_500, fetchDone = false, cacheRead = false))
        assertTrue(ConfigDecision.splashConfigReady(4_000, fetchDone = false, cacheRead = false))
    }

    @Test fun softUpdateQuietFor24Hours() {
        val day = ConfigDecision.SOFT_UPDATE_QUIET_MS
        assertTrue(ConfigDecision.softUpdateDue(nowMs = 1_000, laterAtMs = 0))
        assertFalse(ConfigDecision.softUpdateDue(nowMs = 10_000 + day - 1, laterAtMs = 10_000))
        assertTrue(ConfigDecision.softUpdateDue(nowMs = 10_000 + day, laterAtMs = 10_000))
        assertTrue(ConfigDecision.softUpdateDue(nowMs = 5_000, laterAtMs = 10_000)) // clock moved back
    }

    @Test fun debugOverrides() {
        assertEquals(StartupGate.MAINTENANCE,
            ConfigDecision.decide(ConfigDecision.applyDebugOverride(null, "maintenance", 1), 1))
        assertEquals(StartupGate.HARD_UPDATE,
            ConfigDecision.decide(ConfigDecision.applyDebugOverride(null, "hard", 1), 1))
        assertEquals(StartupGate.SOFT_UPDATE,
            ConfigDecision.decide(ConfigDecision.applyDebugOverride(AppConfig(maintenanceEnabled = true), "soft", 1), 1))
        assertNull(ConfigDecision.applyDebugOverride(null, null, 1))
        val c = AppConfig(latestVersionCode = 7)
        assertEquals(c, ConfigDecision.applyDebugOverride(c, "", 1))
    }
}
