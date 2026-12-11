package com.bytecraft.love.paragraphs

import com.bytecraft.love.paragraphs.analytics.ConsentModeMapping
import com.bytecraft.love.paragraphs.analytics.ConsentSignals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ConsentModeMappingTest {
    @Test fun noAnswerKeepsCurrentMode() = assertNull(ConsentModeMapping.fromTcf(null, null))

    @Test fun outsideGdprAllGranted() =
        assertEquals(ConsentSignals(true, true, true, true), ConsentModeMapping.fromTcf(0, null))

    @Test fun gdprConsentToAll() =
        assertEquals(ConsentSignals(true, true, true, true), ConsentModeMapping.fromTcf(1, "1111111111"))

    @Test fun gdprNoAnswerYetAllDenied() =
        assertEquals(ConsentSignals(false, false, false, false), ConsentModeMapping.fromTcf(1, null))

    @Test fun gdprPartialConsent() {
        // Purpose 1 yes, 3 yes, 4 no, 7 no.
        assertEquals(ConsentSignals(true, true, false, false), ConsentModeMapping.fromTcf(1, "1010000000"))
    }

    @Test fun readsIntOrString() {
        assertEquals(1, ConsentModeMapping.readGdprApplies(1))
        assertEquals(0, ConsentModeMapping.readGdprApplies("0"))
        assertNull(ConsentModeMapping.readGdprApplies(null))
    }
}
