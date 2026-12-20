package com.misbaha.app

import java.time.LocalDate

data class TapResult(val state: AppState, val completed: Boolean, val advanced: Boolean = false)

/** Logique pure (sans Android) : testable en JVM. */
object Logic {
    const val MAX_DAILY_DAYS = 400
    const val MAX_TARGET = 100_000

    /**
     * Une pression. Quand la cible est déjà atteinte, la pression suivante démarre une nouvelle
     * série (compteur à 1, rounds + 1). `completed` est vrai à l'instant où la cible est atteinte.
     */
    fun tap(state: AppState, today: String): TapResult {
        val d = state.selected
        val wrapped = d.target > 0 && d.count >= d.target
        val newCount = if (wrapped) 1 else d.count + 1
        val newRounds = if (wrapped) d.rounds + 1 else d.rounds
        val completed = d.target > 0 && newCount == d.target
        val updated = d.copy(count = newCount, rounds = newRounds)
        var next = state.copy(
            dhikrs = replace(state.dhikrs, updated),
            daily = bump(state.daily, today, 1),
            total = state.total + 1,
            advancedFrom = null
        )
        var advanced = false
        if (completed && state.settings.autoAdvance) {
            val target = nextInGroup(next.dhikrs, d.id)
            if (target != null) {
                // un ذكر déjà terminé auparavant repart de zéro
                val fresh = if (target.count >= target.target) {
                    target.copy(count = 0, rounds = target.rounds + 1)
                } else {
                    target
                }
                next = next.copy(
                    dhikrs = replace(next.dhikrs, fresh),
                    selectedId = fresh.id,
                    advancedFrom = d.id
                )
                advanced = true
            }
        }
        return TapResult(next, completed, advanced)
    }

    /** ضغطة على عدّاد ذكر محدّد من صفحة التصنيف (دون تغيير الذكر المختار في شاشة العدّاد). */
    fun tapItem(state: AppState, id: String, today: String): TapResult {
        val d = state.dhikrs.firstOrNull { it.id == id } ?: return TapResult(state, false)
        val wrapped = d.target > 0 && d.count >= d.target
        val newCount = if (wrapped) 1 else d.count + 1
        val newRounds = if (wrapped) d.rounds + 1 else d.rounds
        val completed = d.target > 0 && newCount == d.target
        return TapResult(
            state.copy(
                dhikrs = replace(state.dhikrs, d.copy(count = newCount, rounds = newRounds)),
                daily = bump(state.daily, today, 1),
                total = state.total + 1
            ),
            completed
        )
    }

    fun resetItem(state: AppState, id: String): AppState =
        state.copy(dhikrs = state.dhikrs.map { if (it.id == id) it.copy(count = 0, rounds = 0) else it })

    fun resetGroup(state: AppState, group: String): AppState =
        state.copy(dhikrs = state.dhikrs.map { if (it.group == group) it.copy(count = 0, rounds = 0) else it })

    fun toggleFavorite(state: AppState, id: String): AppState =
        if (state.dhikrs.none { it.id == id }) state
        else state.copy(favorites = if (id in state.favorites) state.favorites - id else state.favorites + id)

    /** Le prochain ذكر du même groupe (avec une cible), ou null s'il n'y en a plus. */
    fun nextInGroup(list: List<Dhikr>, id: String): Dhikr? {
        val idx = list.indexOfFirst { it.id == id }
        if (idx < 0) return null
        val group = list[idx].group
        return list.drop(idx + 1).firstOrNull { it.group == group && it.target > 0 }
    }

    /** Annule la dernière pression (y compris le passage à une nouvelle série). */
    fun undo(state: AppState, today: String): AppState {
        val back = state.advancedFrom
        if (back != null && state.dhikrs.any { it.id == back }) {
            return undoOn(state.copy(selectedId = back, advancedFrom = null), today)
        }
        return undoOn(state, today)
    }

    private fun undoOn(state: AppState, today: String): AppState {
        val d = state.selected
        val updated = when {
            d.target > 0 && d.count == 1 && d.rounds > 0 ->
                d.copy(count = d.target, rounds = d.rounds - 1)
            d.count > 0 -> d.copy(count = d.count - 1)
            else -> return state
        }
        return state.copy(
            dhikrs = replace(state.dhikrs, updated),
            daily = bump(state.daily, today, -1),
            total = maxOf(0L, state.total - 1)
        )
    }

    /** Remet à zéro le compteur courant (l'historique des statistiques n'est pas touché). */
    fun resetCurrent(state: AppState): AppState {
        val d = state.selected
        return state.copy(dhikrs = replace(state.dhikrs, d.copy(count = 0, rounds = 0)))
    }

    fun select(state: AppState, id: String): AppState =
        if (state.dhikrs.any { it.id == id }) state.copy(selectedId = id, advancedFrom = null) else state

    fun addCustom(state: AppState, id: String, text: String, target: Int): AppState {
        val clean = text.trim()
        if (clean.isEmpty()) return state
        val d = Dhikr(
            id = id,
            text = clean,
            target = target.coerceIn(0, MAX_TARGET),
            custom = true,
            group = "custom"
        )
        return state.copy(dhikrs = state.dhikrs + d, selectedId = id)
    }

    /** Modifie la cible (tous) et le texte (uniquement les أذكار personnalisés). */
    fun edit(state: AppState, id: String, text: String, target: Int): AppState {
        val newTarget = target.coerceIn(0, MAX_TARGET)
        val list = state.dhikrs.map { d ->
            if (d.id != id) {
                d
            } else {
                val newText = if (d.custom && text.isNotBlank()) text.trim() else d.text
                val newCount = if (newTarget > 0 && d.count > newTarget) newTarget else d.count
                d.copy(text = newText, target = newTarget, count = newCount)
            }
        }
        return state.copy(dhikrs = list)
    }

    fun deleteCustom(state: AppState, id: String): AppState {
        val target = state.dhikrs.firstOrNull { it.id == id }
        if (target == null || !target.custom) return state
        val list = state.dhikrs.filter { it.id != id }
        val selected = if (state.selectedId == id) list.first().id else state.selectedId
        return state.copy(dhikrs = list, selectedId = selected)
    }

    /** Jours consécutifs avec au moins une pression, en comptant jusqu'à aujourd'hui (ou hier). */
    fun streak(daily: Map<String, Int>, today: LocalDate): Int {
        var day = if ((daily[today.toString()] ?: 0) > 0) today else today.minusDays(1)
        var n = 0
        while ((daily[day.toString()] ?: 0) > 0) {
            n++
            day = day.minusDays(1)
        }
        return n
    }

    /** Les [n] derniers jours, du plus ancien au plus récent (aujourd'hui en dernier). */
    fun lastDays(daily: Map<String, Int>, today: LocalDate, n: Int = 7): List<Pair<LocalDate, Int>> =
        (n - 1 downTo 0).map { back ->
            val d = today.minusDays(back.toLong())
            d to (daily[d.toString()] ?: 0)
        }

    private fun replace(list: List<Dhikr>, updated: Dhikr): List<Dhikr> =
        list.map { if (it.id == updated.id) updated else it }

    private fun bump(daily: Map<String, Int>, day: String, delta: Int): Map<String, Int> {
        val next = (daily[day] ?: 0) + delta
        val m = daily.toMutableMap()
        if (next <= 0) m.remove(day) else m[day] = next
        if (m.size > MAX_DAILY_DAYS) {
            val keep = m.keys.sorted().takeLast(MAX_DAILY_DAYS).toSet()
            m.keys.retainAll(keep)
        }
        return m
    }
}

object Digits {
    fun format(n: Long, arabic: Boolean): String {
        val s = n.toString()
        return if (arabic) toArabic(s) else s
    }

    fun toArabic(s: String): String = buildString {
        for (c in s) {
            append(if (c in '0'..'9') '٠' + (c - '0') else c)
        }
    }

    /** Convertit les chiffres arabes-indiens (٠-٩) et persans (۰-۹) en chiffres latins. */
    fun normalize(s: String): String = buildString {
        for (c in s) {
            append(
                when (c) {
                    in '٠'..'٩' -> '0' + (c - '٠')
                    in '۰'..'۹' -> '0' + (c - '۰')
                    else -> c
                }
            )
        }
    }
}
