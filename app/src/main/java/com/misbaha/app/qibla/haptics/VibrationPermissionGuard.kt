package com.misbaha.app.qibla.haptics

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.Vibrator
import android.provider.Settings
import android.os.VibratorManager
import androidx.core.content.ContextCompat
import com.misbaha.app.qibla.settings.SmartVibrationConfig

/** كل الحراسات قبل النبضة: صلاحية VIBRATE، وجود محرك اهتزاز، الوضع الصامت، DND. */
class VibrationPermissionGuard(private val context: Context) {
    val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= 31)
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
    else legacyVibrator()

    @Suppress("DEPRECATION")
    private fun legacyVibrator(): Vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator

    fun canVibrate(cfg: SmartVibrationConfig): Boolean {
        if (!cfg.enabled) return false
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.VIBRATE) != PackageManager.PERMISSION_GRANTED) return false
        if (!vibrator.hasVibrator()) return false
        // قبل Android 13 نتحقق يدوياً من إعداد "اهتزاز اللمس"
        @Suppress("DEPRECATION")
        if (Build.VERSION.SDK_INT < 33 && Settings.System.getInt(
                context.contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) == 0) return false
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (cfg.respectSilentMode && audio.ringerMode == AudioManager.RINGER_MODE_SILENT) return false
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val f = nm.currentInterruptionFilter
        return f == NotificationManager.INTERRUPTION_FILTER_ALL || f == NotificationManager.INTERRUPTION_FILTER_UNKNOWN
    }
}
