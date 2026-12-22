package com.misbaha.app.qibla.sensors

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** فلتر α-β دائري: يُفلتر (cos,sin) بدل الزاوية فلا توجد قفزة 0°/360°. */
class CircularLowPassFilter(var alpha: Float = 0.15f) {
    private var vx = 0.0; private var vy = 0.0; private var init = false

    fun update(deg: Float): Float {
        val r = Math.toRadians(deg.toDouble())
        if (!init) { vx = cos(r); vy = sin(r); init = true }
        else { vx = alpha * cos(r) + (1 - alpha) * vx; vy = alpha * sin(r) + (1 - alpha) * vy }
        return (((Math.toDegrees(atan2(vy, vx)) % 360.0) + 360.0) % 360.0).toFloat()
    }

    fun reset() { init = false }
}
