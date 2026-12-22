package com.misbaha.app.qibla.haptics

import android.content.Context
import com.misbaha.app.qibla.settings.SmartVibrationConfig

class SmartVibrationController(context: Context) {
    private val guard = VibrationPermissionGuard(context)

    /** نبضة واحدة إن سمحت كل الحراسات. تُرجع true إن اهتزّ الجهاز. */
    fun pulse(cfg: SmartVibrationConfig): Boolean {
        if (!guard.canVibrate(cfg)) return false
        guard.vibrator.vibrate(HapticPatternResolver.pulse(cfg.pulseDurationMs))
        return true
    }
}
