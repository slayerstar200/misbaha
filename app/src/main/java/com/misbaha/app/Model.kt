package com.misbaha.app

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Un ذكر avec son compteur. target = 0 signifie « sans limite ». */
data class Dhikr(
    val id: String,
    val text: String,
    val target: Int,
    val count: Int = 0,
    val rounds: Int = 0,
    val custom: Boolean = false
)

data class Settings(
    val haptics: Boolean = true,
    val completionVibration: Boolean = true,
    val volumeKeys: Boolean = false,
    val keepScreenOn: Boolean = true,
    val arabicDigits: Boolean = true,
    val theme: ThemeMode = ThemeMode.SYSTEM
)

data class AppState(
    val dhikrs: List<Dhikr>,
    val selectedId: String,
    /** yyyy-MM-dd -> nombre de pressions ce jour-là */
    val daily: Map<String, Int>,
    val total: Long,
    val settings: Settings = Settings()
) {
    val selected: Dhikr
        get() = dhikrs.firstOrNull { it.id == selectedId } ?: dhikrs.first()
}

object Presets {
    val list: List<Dhikr> = listOf(
        Dhikr("subhan", "سُبْحَانَ اللَّهِ", 33),
        Dhikr("hamd", "الْحَمْدُ لِلَّهِ", 33),
        Dhikr("akbar", "اللَّهُ أَكْبَرُ", 34),
        Dhikr("tahlil", "لَا إِلَٰهَ إِلَّا اللَّهُ", 100),
        Dhikr("istighfar", "أَسْتَغْفِرُ اللَّهَ", 100),
        Dhikr("salawat", "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ", 100),
        Dhikr("hawqala", "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ", 100),
        Dhikr("tasbih_hamd", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", 100),
        Dhikr("free", "عدّاد حرّ", 0)
    )
}

fun initialState(): AppState =
    AppState(
        dhikrs = Presets.list,
        selectedId = Presets.list.first().id,
        daily = emptyMap(),
        total = 0L
    )
