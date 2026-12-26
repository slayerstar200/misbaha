package com.misbaha.app

enum class ThemeMode { LIGHT, DARK }

/**
 * يقرأ الثيم المحفوظ. القيمة القديمة SYSTEM (أو الغائبة) تتحوّل مرة واحدة
 * إلى مظهر الهاتف الحالي ثم تُحفظ كفاتح أو داكن.
 */
fun themeFrom(saved: String?, phoneDark: Boolean): ThemeMode =
    ThemeMode.values().firstOrNull { it.name == saved }
        ?: if (phoneDark) ThemeMode.DARK else ThemeMode.LIGHT

/** Un ذكر avec son compteur. target = 0 signifie « sans limite ». */
data class Dhikr(
    val id: String,
    val text: String,
    val target: Int,
    val count: Int = 0,
    val rounds: Int = 0,
    val custom: Boolean = false,
    /** التصنيف : tasbih / morning / evening / sleep / toilet / wake / custom */
    val group: String = "tasbih",
    /** المصدر والمرجع (مثلاً: رواه البخاري). فارغ للأذكار الشخصية. */
    val source: String = "",
    /** ملاحظة قصيرة عن موضع الذكر (مثلاً: عند دخول المسجد). */
    val note: String = ""
)

data class Settings(
    val haptics: Boolean = true,
    val completionVibration: Boolean = true,
    val volumeKeys: Boolean = false,
    val keepScreenOn: Boolean = true,
    val theme: ThemeMode = ThemeMode.LIGHT,
    /** نقرة صوتية قصيرة عند كل ضغطة */
    val clickSound: Boolean = true,
    /** الانتقال تلقائياً إلى الذكر التالي عند إتمام العدد */
    val autoAdvance: Boolean = true,
    /** تصحيح التاريخ الهجري بالأيام (-2..2) لمطابقة رؤية الهلال في بلد المستخدم */
    val hijriAdjust: Int = 0,
    /** عرض الوقت بنظام 24 ساعة (وإلا 12 ساعة) */
    val use24h: Boolean = false,
    /** قسم المسبحة: نوع العرض، الثيم، والاهتزاز كل 100 */
    val beadType: Int = 0,
    val beadTheme: Int = 0,
    val vibrate100: Boolean = false
)

data class AppState(
    val dhikrs: List<Dhikr>,
    val selectedId: String,
    /** yyyy-MM-dd -> nombre de pressions ce jour-là */
    val daily: Map<String, Int>,
    val total: Long,
    val settings: Settings = Settings(),
    /** الذكر الذي انتقلنا منه تلقائياً (للتراجع). غير محفوظ. */
    val advancedFrom: String? = null,
    /** معرّفات الأذكار المفضّلة */
    val favorites: Set<String> = emptySet()
) {
    val selected: Dhikr
        get() = dhikrs.firstOrNull { it.id == selectedId } ?: dhikrs.first()
}

data class Group(val id: String, val title: String)

object Groups {
    val all: List<Group> = listOf(
        Group("tasbih", "التسبيح"),
        Group("morning", "أذكار الصباح"),
        Group("evening", "أذكار المساء"),
        Group("sleep", "أذكار النوم"),
        Group("wake", "الاستيقاظ"),
        Group("toilet", "الخلاء"),
        Group("home", "المنزل"),
        Group("mosque", "المسجد"),
        Group("prayer", "الصلاة"),
        Group("food", "الطعام والشراب"),
        Group("travel", "السفر"),
        Group("wudu", "الوضوء"),
        Group("misc", "متنوعة"),
        Group("quran", "أدعية القرآن"),
        Group("sunnah", "أدعية السنة"),
        Group("custom", "أذكاري")
    )

    private val azkar = setOf(
        "morning", "evening", "sleep", "wake", "toilet", "home", "mosque", "prayer",
        "food", "travel", "wudu", "misc", "quran", "sunnah"
    )

    fun title(id: String): String = all.firstOrNull { it.id == id }?.title ?: ""

    /** مجموعات الأذكار المرتّبة (تُعرض بترتيبها : 3 / 31). */
    fun isAzkar(id: String): Boolean = id in azkar
}

object Presets {
    private val tasbih: List<Dhikr> = listOf(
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

    val list: List<Dhikr> =
        (tasbih + Azkar.morning + Azkar.evening + Azkar.sleep + Azkar.wake + Azkar.toilet +
            AzkarMore.home + AzkarMore.mosque + AzkarMore.prayer + AzkarMore.food +
            AzkarMore.travel + AzkarMore.wudu + AzkarMore.misc + AzkarMore.quran + AzkarMore.sunnah)
            .map { AzkarSources.apply(it) }
}

fun initialState(): AppState =
    AppState(
        dhikrs = Presets.list,
        selectedId = Presets.list.first().id,
        daily = emptyMap(),
        total = 0L
    )
