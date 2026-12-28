package com.misbaha.app

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.View

object Feedback {

    private var tone: ToneGenerator? = null

    fun play(view: View, settings: Settings, completed: Boolean) {
        val context = view.context.applicationContext
        val done = completed && settings.completionVibration

        if (done) {
            vibrate(context, VibrationEffect.createWaveform(longArrayOf(0, 80, 60, 80, 60, 220), -1))
        } else if (settings.haptics) {
            vibrate(context, VibrationEffect.createOneShot(30, VibrationEffect.DEFAULT_AMPLITUDE))
        }

        if (settings.clickSound) {
            beep(if (completed) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_BEEP, if (completed) 180 else 35)
        }
    }

    /** اهتزاز طويل كل مئة تسبيحة. */
    fun hundred(context: Context) =
        vibrate(context.applicationContext, VibrationEffect.createOneShot(600, VibrationEffect.DEFAULT_AMPLITUDE))

    fun release() {
        tone?.release()
        tone = null
    }

    private fun vibrator(context: Context): Vibrator? =
        if (Build.VERSION.SDK_INT >= 31) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

    private fun vibrate(context: Context, effect: VibrationEffect) {
        try {
            val v = vibrator(context) ?: return
            if (!v.hasVibrator()) return
            v.vibrate(effect)
        } catch (e: Exception) {
            // le retour haptique ne doit jamais faire planter le comptage
        }
    }

    private fun beep(kind: Int, ms: Int) {
        try {
            val t = tone ?: ToneGenerator(AudioManager.STREAM_MUSIC, 70).also { tone = it }
            t.startTone(kind, ms)
        } catch (e: Exception) {
            tone = null
        }
    }
}
