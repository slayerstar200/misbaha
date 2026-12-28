package com.misbaha.app.qibla.haptics

import android.os.VibrationEffect

/** نبضة واحدة بشدة الجهاز الافتراضية (minSdk=26). */
object HapticPatternResolver {
    fun pulse(durationMs: Int): VibrationEffect =
        VibrationEffect.createOneShot(durationMs.coerceIn(40, 150).toLong(), VibrationEffect.DEFAULT_AMPLITUDE)
}
