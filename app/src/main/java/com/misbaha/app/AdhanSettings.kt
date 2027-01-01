package com.misbaha.app

import android.content.Context

/** FULL = الأذان الكامل (الملف المضمّن)، SHORT = تنبيه صوتي قصير (نغمة الإشعار الافتراضية للنظام). */
enum class AdhanMode { FULL, SHORT }

/** طريقة التنبيه المستقلة لكل صلاة. */
enum class PrayerAlertMode { SOUND, VIBRATE, SILENT }

data class AdhanConfig(
    val enabled: Boolean = false,
    /** الفجر، الظهر، العصر، المغرب، العشاء */
    val prayers: List<Boolean> = List(5) { true },
    val mode: AdhanMode = AdhanMode.FULL,
    /** إعداد مستقل للفجر والظهر والعصر والمغرب والعشاء. */
    val prayerModes: List<PrayerAlertMode> = List(5) { PrayerAlertMode.SOUND },
    /** يسمح بصوت الأذان عند وضع الهاتف على الصامت (مع احترام مستوى صوت المنبه). */
    val playInSilentMode: Boolean = false,
    /** اهتزاز متكرر ما دام الأذان يعمل. */
    val vibrateWithAdhan: Boolean = false,
    /** إيقاف الأذان عند قلب الهاتف على وجهه. */
    val stopOnFlip: Boolean = false,
    /** نسبة من مستوى صوت المنبّه (10 إلى 100). */
    val volume: Int = 100,
    /** إشعار دائم بالصلاة القادمة. */
    val persistent: Boolean = false,
    /** دقائق الصمت بعد الأذان (0 = متوقف). */
    val silentMinutes: Int = 0,
    /** إضاءة الشاشة عند بدء الأذان. */
    val screenOn: Boolean = false
)

/** تخزين محلي فقط (SharedPreferences)، بلا أي اتصال بالإنترنت. */
class AdhanStore(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("adhan_prefs", Context.MODE_PRIVATE)

    fun load() = AdhanConfig(
        enabled = sp.getBoolean("enabled", false),
        prayers = List(5) { sp.getBoolean("p$it", true) },
        mode = runCatching { AdhanMode.valueOf(sp.getString("mode", "FULL")!!) }.getOrDefault(AdhanMode.FULL),
        prayerModes = List(5) { i -> runCatching {
            PrayerAlertMode.valueOf(sp.getString("prayer_mode_$i", "SOUND")!!)
        }.getOrDefault(PrayerAlertMode.SOUND) },
        playInSilentMode = sp.getBoolean("play_in_silent_mode", false),
        vibrateWithAdhan = sp.getBoolean("vibrate_with_adhan", false),
        stopOnFlip = sp.getBoolean("stop_on_flip", false),
        volume = sp.getInt("volume", 100).coerceIn(10, 100),
        persistent = sp.getBoolean("persistent", false),
        silentMinutes = sp.getInt("silent_minutes", 0),
        screenOn = sp.getBoolean("screen_on", false)
    )

    fun save(c: AdhanConfig) {
        val e = sp.edit().putBoolean("enabled", c.enabled).putString("mode", c.mode.name).remove("voice")
        c.prayers.forEachIndexed { i, v -> e.putBoolean("p$i", v) }
        c.prayerModes.forEachIndexed { i, v -> e.putString("prayer_mode_$i", v.name) }
        e.putBoolean("play_in_silent_mode", c.playInSilentMode)
        e.putBoolean("vibrate_with_adhan", c.vibrateWithAdhan)
        e.putBoolean("stop_on_flip", c.stopOnFlip)
        e.putInt("volume", c.volume)
        e.putBoolean("persistent", c.persistent)
        e.putInt("silent_minutes", c.silentMinutes)
        e.putBoolean("screen_on", c.screenOn)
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
