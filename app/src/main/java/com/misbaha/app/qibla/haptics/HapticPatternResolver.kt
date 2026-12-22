package com.misbaha.app.qibla.haptics

import android.os.Build
import android.os.VibrationEffect

/** نبضة واحدة قصيرة. API 31+: سعة DEFAULT. API 26–30: سعة 128. (minSdk=26 فلا فرع لـ API<26). */
object HapticPatternResolver {
    fun pulse(durationMs: Int): VibrationEffect {
        val ms = durationMs.coerceIn(10, 40).toLong()
        return if (Build.VERSION.SDK_INT >= 31) VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE)
        else VibrationEffect.createOneShot(ms, 128)
    }
}
