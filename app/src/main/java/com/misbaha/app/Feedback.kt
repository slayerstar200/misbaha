package com.misbaha.app

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.core.content.ContextCompat

object Feedback {

    fun play(view: View, settings: Settings, completed: Boolean) {
        if (settings.haptics) {
            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
        }
        if (completed && settings.completionVibration) {
            vibrate(view.context)
        }
    }

    private fun vibrate(context: Context) {
        val vibrator = ContextCompat.getSystemService(context, Vibrator::class.java) ?: return
        if (!vibrator.hasVibrator()) return
        vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 80, 60, 80, 60, 220), -1))
    }
}
