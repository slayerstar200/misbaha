package com.misbaha.app

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LogicTest {

    private val day = "2026-01-10"

    private fun state(target: Int): AppState =
        AppState(
            dhikrs = listOf(Dhikr(id = "a", text = "x", target = target)),
            selectedId = "a",
            daily = emptyMap(),
            total = 0L
        )

    @Test
    fun tapCountsAndCompletesAtTarget() {
        var r = Logic.tap(state(3), day)
        assertEquals(1, r.state.selected.count)
        assertFalse(r.completed)
        r = Logic.tap(r.state, day)
        assertFalse(r.completed)
        r = Logic.tap(r.state, day)
        assertTrue(r.completed)
        assertEquals(3, r.state.selected.count)
        assertEquals(3L, r.state.total)
        assertEquals(3, r.state.daily[day])
    }

    @Test
    fun tapAfterTargetStartsNewRound() {
        var r = Logic.tap(state(2), day)
        r = Logic.tap(r.state, day)
        assertTrue(r.completed)
        r = Logic.tap(r.state, day)
        assertEquals(1, r.state.selected.count)
        assertEquals(1, r.state.selected.rounds)
        assertFalse(r.completed)
    }

    @Test
    fun unlimitedCounterNeverCompletesNorWraps() {
        var s = state(0)
        for (i in 1..50) {
            val r = Logic.tap(s, day)
            assertFalse(r.completed)
            s = r.state
        }
        assertEquals(50, s.selected.count)
        assertEquals(0, s.selected.rounds)
    }

    @Test
    fun undoRevertsEveryTapIncludingRoundWrap() {
        var s = state(3)
        val history = ArrayList<AppState>()
        for (i in 1..10) {
            history.add(s)
            s = Logic.tap(s, day).state
        }
        for (i in 10 downTo 1) {
            s = Logic.undo(s, day)
            assertEquals(history[i - 1].selected.count, s.selected.count)
            assertEquals(history[i - 1].selected.rounds, s.selected.rounds)
            assertEquals(history[i - 1].total, s.total)
            assertEquals(history[i - 1].daily, s.daily)
        }
    }

    @Test
    fun undoOnEmptyCounterDoesNothing() {
        val s = state(3)
        assertEquals(s, Logic.undo(s, day))
    }

    @Test
    fun resetKeepsStatistics() {
        var s = state(5)
        repeat(4) { s = Logic.tap(s, day).state }
        s = Logic.resetCurrent(s)
        assertEquals(0, s.selected.count)
        assertEquals(4L, s.total)
        assertEquals(4, s.daily[day])
    }

    @Test
    fun editClampsCountAndKeepsPresetText() {
        var s = AppState(
            dhikrs = listOf(Dhikr(id = "p", text = "preset", target = 100, count = 80)),
            selectedId = "p",
            daily = emptyMap(),
            total = 0L
        )
        s = Logic.edit(s, "p", "changed", 50)
        assertEquals("preset", s.selected.text)
        assertEquals(50, s.selected.target)
        assertEquals(50, s.selected.count)
    }

    @Test
    fun customDhikrCanBeAddedAndDeleted() {
        var s = initialState()
        s = Logic.addCustom(s, "c1", "  ذكر  ", 10)
        assertEquals("c1", s.selectedId)
        assertEquals("ذكر", s.selected.text)
        s = Logic.deleteCustom(s, "c1")
        assertEquals(Presets.list.first().id, s.selectedId)
        // un ذكر prédéfini ne peut pas être supprimé
        assertEquals(s, Logic.deleteCustom(s, Presets.list.first().id))
    }

    @Test
    fun streakCountsConsecutiveDays() {
        val today = LocalDate.of(2026, 1, 10)
        val daily = mapOf("2026-01-10" to 5, "2026-01-09" to 1, "2026-01-08" to 7, "2026-01-06" to 3)
        assertEquals(3, Logic.streak(daily, today))
        // aujourd'hui sans pression : la série d'hier compte encore
        assertEquals(2, Logic.streak(mapOf("2026-01-09" to 1, "2026-01-08" to 2), today))
        assertEquals(0, Logic.streak(emptyMap(), today))
    }

    @Test
    fun lastDaysIsOrderedOldestFirst() {
        val today = LocalDate.of(2026, 1, 10)
        val days = Logic.lastDays(mapOf("2026-01-10" to 4, "2026-01-04" to 9), today, 7)
        assertEquals(7, days.size)
        assertEquals(LocalDate.of(2026, 1, 4), days.first().first)
        assertEquals(9, days.first().second)
        assertEquals(today, days.last().first)
        assertEquals(4, days.last().second)
    }

    @Test
    fun digitsConversion() {
        assertEquals("١٢٣", Digits.format(123L, true))
        assertEquals("123", Digits.format(123L, false))
        assertEquals("100", Digits.normalize("١٠٠"))
        assertEquals("45", Digits.normalize("۴۵"))
    }

    private fun twoInGroup(autoAdvance: Boolean = true): AppState =
        AppState(
            dhikrs = listOf(
                Dhikr(id = "a", text = "x", target = 2, group = "morning"),
                Dhikr(id = "b", text = "y", target = 3, group = "morning"),
                Dhikr(id = "z", text = "other", target = 5, group = "sleep")
            ),
            selectedId = "a",
            daily = emptyMap(),
            total = 0L,
            settings = Settings(autoAdvance = autoAdvance)
        )

    @Test
    fun completingMovesToNextInSameGroup() {
        var r = Logic.tap(twoInGroup(), day)
        assertFalse(r.advanced)
        r = Logic.tap(r.state, day)
        assertTrue(r.completed)
        assertTrue(r.advanced)
        assertEquals("b", r.state.selectedId)
        assertEquals(0, r.state.selected.count)
    }

    @Test
    fun lastInGroupDoesNotAdvance() {
        var s = twoInGroup().copy(selectedId = "b")
        repeat(3) { s = Logic.tap(s, day).state }
        assertEquals("b", s.selectedId)
        assertEquals(3, s.selected.count)
    }

    @Test
    fun autoAdvanceCanBeDisabled() {
        var s = twoInGroup(autoAdvance = false)
        repeat(2) { s = Logic.tap(s, day).state }
        assertEquals("a", s.selectedId)
    }

    @Test
    fun undoAfterAdvanceGoesBack() {
        var s = twoInGroup()
        repeat(2) { s = Logic.tap(s, day).state }
        assertEquals("b", s.selectedId)
        s = Logic.undo(s, day)
        assertEquals("a", s.selectedId)
        assertEquals(1, s.selected.count)
    }

    @Test
    fun presetAzkarCounts() {
        fun n(g: String) = Presets.list.count { it.group == g }
        assertEquals(31, n("morning"))
        assertEquals(30, n("evening"))
        assertEquals(15, n("sleep"))
        assertEquals(2, n("toilet"))
        assertEquals(3, n("wake"))
        assertEquals(Presets.list.size, Presets.list.map { it.id }.toSet().size)
    }

    @Test
    fun paceIgnoresLongPausesAndSmoothsGaps() {
        assertEquals(null, Pace.update(null, 9000L))
        assertEquals(500.0, Pace.update(null, 500L)!!, 0.001)
        assertEquals(500.0, Pace.update(500.0, 9000L)!!, 0.001)
        assertEquals(0.3 * 1000 + 0.7 * 500, Pace.update(500.0, 1000L)!!, 0.001)
    }

    @Test
    fun paceEtaAndRate() {
        assertEquals(120, Pace.perMinute(500.0))
        assertEquals(50L, Pace.etaSeconds(100, 500.0))
        assertEquals(0L, Pace.etaSeconds(0, 500.0))
    }

    @Test
    fun fontShrinksWithLength() {
        assertTrue(Pace.fontSp(10) > Pace.fontSp(100))
        assertTrue(Pace.fontSp(100) > Pace.fontSp(500))
    }
}
