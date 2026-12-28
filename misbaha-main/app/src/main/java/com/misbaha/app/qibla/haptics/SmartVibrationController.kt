package com.misbaha.app.qibla.haptics

import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.content.Context
import com.misbaha.app.qibla.settings.SmartVibrationConfig

class SmartVibrationController(context: Context) {
    private val guard = VibrationPermissionGuard(context)

    /** نبضة واحدة إن سمحت كل الحراسات. تُرجع true إن اهتزّ الجهاز. */
    fun pulse(cfg: SmartVibrationConfig): Boolean {
        if (!guard.canVibrate(cfg)) return false
        val effect = HapticPatternResolver.pulse(cfg.pulseDurationMs)
        // تصنيف "لمس" كي يطبّق النظام إعدادات المستخدم للاهتزاز
        if (Build.VERSION.SDK_INT >= 33) {
            guard.vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH))
        } else {
            @Suppress("DEPRECATION")
            guard.vibrator.vibrate(effect, AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).build())
        }
        return true
    }
}
