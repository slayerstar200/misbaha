package com.misbaha.app

import android.content.Context

/** FULL = الأذان الكامل (الملف المضمّن)، SHORT = تنبيه صوتي قصير (نغمة الإشعار الافتراضية للنظام). */
enum class AdhanMode { FULL, SHORT }

/** طريقة التنبيه المستقلة لكل صلاة. */
enum class PrayerAlertMode { SOUND, VIBRATE, SILENT }

enum class AdhanVoice(val title: String, val res: Int) {
    DEFAULT("الأذان الأصلي", R.raw.adhan_full),
    MARROUCH("كمال محمد المروش", R.raw.adhan_marrouch)
}

data class AdhanConfig(
    val enabled: Boolean = false,
    /** الفجر، الظهر، العصر، المغرب، العشاء */
    val prayers: List<Boolean> = List(5) { true },
    val mode: AdhanMode = AdhanMode.FULL,
    val voice: AdhanVoice = AdhanVoice.DEFAULT,
    /** إعداد مستقل للفجر والظهر والعصر والمغرب والعشاء. */
    val prayerModes: List<PrayerAlertMode> = List(5) { PrayerAlertMode.SOUND },
    /** يسمح بصوت الأذان عند وضع الهاتف على الصامت (مع احترام مستوى صوت المنبه). */
    val playInSilentMode: Boolean = false
)

/** تخزين محلي فقط (SharedPreferences)، بلا أي اتصال بالإنترنت. */
class AdhanStore(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("adhan_prefs", Context.MODE_PRIVATE)

    fun load() = AdhanConfig(
        enabled = sp.getBoolean("enabled", false),
        prayers = List(5) { sp.getBoolean("p$it", true) },
        mode = runCatching { AdhanMode.valueOf(sp.getString("mode", "FULL")!!) }.getOrDefault(AdhanMode.FULL),
        voice = runCatching { AdhanVoice.valueOf(sp.getString("voice", "DEFAULT")!!) }.getOrDefault(AdhanVoice.DEFAULT),
        prayerModes = List(5) { i -> runCatching {
            PrayerAlertMode.valueOf(sp.getString("prayer_mode_$i", "SOUND")!!)
        }.getOrDefault(PrayerAlertMode.SOUND) },
        playInSilentMode = sp.getBoolean("play_in_silent_mode", false)
    )

    fun save(c: AdhanConfig) {
        val e = sp.edit().putBoolean("enabled", c.enabled).putString("mode", c.mode.name).putString("voice", c.voice.name)
        c.prayers.forEachIndexed { i, v -> e.putBoolean("p$i", v) }
        c.prayerModes.forEachIndexed { i, v -> e.putString("prayer_mode_$i", v.name) }
        e.putBoolean("play_in_silent_mode", c.playInSilentMode)
        e.apply()
    }


    /** آخر وقت (epoch ms) شُغّل له الأذان: يمنع التكرار للصلاة نفسها. */
    var lastFired: Long
        get() = sp.getLong("last_fired", 0L)
        set(v) { sp.edit().putLong("last_fired", v).apply() }
}

object AdhanNames {
    /** فهارس الصلوات الخمس داخل قائمة الأوقات الستة (الشروق = 1 مستبعد). */
    val timeIndex = intArrayOf(0, 2, 3, 4, 5)
    val ar = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")
}
