package com.misbaha.app.qibla.settings

import android.content.Context

data class SmartVibrationConfig(
    val enabled: Boolean = true,
    val toleranceDegrees: Float = 3f,
    val hysteresisDegrees: Float = 3f,
    val filterAlpha: Float = 0.15f,
    val debounceMs: Int = 80,
    val pulseDurationMs: Int = 35,
    val respectSilentMode: Boolean = true
)

/** SharedPreferences محلية (نفس أسلوب المشروع). تحفظ أيضاً qibla_bearing للعمل دون إنترنت. */
class SmartVibrationPreferences(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("qibla_prefs", Context.MODE_PRIVATE)

    fun load() = SmartVibrationConfig(
        enabled = sp.getBoolean("enabled", true),
        toleranceDegrees = sp.getFloat("tolerance_degrees", 3f).coerceIn(1f, 10f),
        hysteresisDegrees = sp.getFloat("hysteresis_degrees", 3f).coerceIn(1f, 10f),
        filterAlpha = sp.getFloat("filter_alpha", 0.15f).coerceIn(0.05f, 0.6f),
        debounceMs = sp.getInt("debounce_ms", 80).coerceAtLeast(80),
        pulseDurationMs = sp.getInt("pulse_duration_ms", 35).coerceIn(10, 40),
        respectSilentMode = sp.getBoolean("respect_silent_mode", true)
    )

    fun save(c: SmartVibrationConfig) {
        sp.edit().putBoolean("enabled", c.enabled).putFloat("tolerance_degrees", c.toleranceDegrees)
            .putFloat("hysteresis_degrees", c.hysteresisDegrees).putFloat("filter_alpha", c.filterAlpha)
            .putInt("debounce_ms", c.debounceMs).putInt("pulse_duration_ms", c.pulseDurationMs)
            .putBoolean("respect_silent_mode", c.respectSilentMode).apply()
    }

    /** آخر اتجاه قبلة محسوب (NaN إن لم يُحسب بعد). */
    var qiblaBearing: Float
        get() = sp.getFloat("qibla_bearing", Float.NaN)
        set(v) { sp.edit().putFloat("qibla_bearing", v).apply() }
}
