package com.misbaha.app

import java.time.ZonedDateTime
import org.junit.Assert.*
import org.junit.Test

class RamadanEngineTest {
    private fun t(s: String) = ZonedDateTime.parse("2027-02-${s}:00+01:00")
    private fun phase(s: String, tarawih: Boolean = true) = RamadanEngine.state(
        t(s), t("10T06:00"), t("10T18:30"), t("10T19:45"), t("11T05:59"), tarawih
    ).phase

    @Test fun phases() {
        mapOf(
            "10T03:00" to RamadanPhase.NIGHT, "10T04:30" to RamadanPhase.SUHOOR,
            "10T05:50" to RamadanPhase.IMSAK, "10T06:00" to RamadanPhase.FASTING,
            "10T17:45" to RamadanPhase.NEAR_IFTAR, "10T18:30" to RamadanPhase.IFTAR,
            "10T19:45" to RamadanPhase.TARAWEEH, "10T22:00" to RamadanPhase.NIGHT
        ).forEach { (time, p) -> assertEquals(time, p, phase(time)) }
        assertEquals(RamadanPhase.NIGHT, phase("10T20:00", tarawih = false))
    }

    @Test fun stages() {
        assertEquals(RamadanStage.BEFORE, RamadanEngine.stage(false, 7))
        assertEquals(RamadanStage.DURING, RamadanEngine.stage(true, 9))
        assertEquals(RamadanStage.AFTER, RamadanEngine.stage(false, 10))
    }

    @Test fun manualOverrideExpires() {
        fun mode(m: RamadanMode, day: String, month: String) =
            RamadanEngine.effectiveMode(m, day, "d2", month, "1448-9")
        assertEquals(RamadanMode.ON, mode(RamadanMode.ON, "d2", "1448-9"))
        assertEquals(RamadanMode.AUTO, mode(RamadanMode.ON, "d1", "1448-9"))
        assertEquals(RamadanMode.OFF, mode(RamadanMode.OFF, "d1", "1448-9"))
        assertEquals(RamadanMode.AUTO, mode(RamadanMode.OFF, "d1", "1447-9"))
    }

    @Test fun activation() {
        assertTrue(RamadanEngine.active(RamadanMode.AUTO, 8, 9, true))
        assertFalse(RamadanEngine.active(RamadanMode.AUTO, 8, 9, false))
        assertFalse(RamadanEngine.active(RamadanMode.AUTO, 10, 10, false))
        assertTrue(RamadanEngine.active(RamadanMode.ON, 1, 1, false))
    }
}
