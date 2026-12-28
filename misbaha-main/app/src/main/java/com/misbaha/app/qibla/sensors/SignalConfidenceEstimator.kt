package com.misbaha.app.qibla.sensors

import android.hardware.SensorManager
import com.misbaha.app.qibla.domain.AngularMath
import kotlin.math.sqrt

/**
 * confidence = jitter × دقة المغناطيسي. الـ jitter يُقاس من الفروق الثانية لآخر 20 عينة خام
 * (إزالة الاتجاه): الدوران المنتظم لا يُعدّ ضجيجاً، فلا تتجمّد البوصلة أثناء تحريك الهاتف.
 */
class SignalConfidenceEstimator(private val window: Int = 20) {
    private val buf = FloatArray(window); private var n = 0; private var idx = 0
    var accuracy = SensorManager.SENSOR_STATUS_ACCURACY_HIGH

    val accuracyFactor: Float get() = when (accuracy) {
        SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> 1f
        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> 0.85f
        SensorManager.SENSOR_STATUS_ACCURACY_LOW -> 0.5f
        SensorManager.SENSOR_STATUS_UNRELIABLE -> 0.2f
        else -> 0f
    }
    val needsCalibration: Boolean get() = accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW

    fun add(rawDeg: Float): Float {
        buf[idx] = rawDeg; idx = (idx + 1) % window; if (n < window) n++
        if (n < 6) return 0f                               // إحماء: لا اهتزاز قبل استقرار القراءة
        fun x(i: Int) = buf[(idx - n + i + 2 * window) % window]
        var sum = 0.0
        for (i in 2 until n) {
            val d2 = AngularMath.delta(x(i), x(i - 1)) - AngularMath.delta(x(i - 1), x(i - 2))
            sum += d2 * d2
        }
        val sigma = sqrt(sum / (n - 2) / 6.0).toFloat()
        return (1f - sigma / 8f).coerceIn(0f, 1f) * accuracyFactor
    }

    fun reset() { n = 0; idx = 0 }
}
