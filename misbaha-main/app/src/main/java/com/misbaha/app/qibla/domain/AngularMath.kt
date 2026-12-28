package com.misbaha.app.qibla.domain

import kotlin.math.abs

object AngularMath {
    fun norm360(d: Double): Double = ((d % 360.0) + 360.0) % 360.0
    fun norm360(d: Float): Float = (((d % 360f) + 360f) % 360f)

    /** Δθ = ((device − qibla + 540) mod 360) − 180  → قيمة موقّعة في [-180, 180). */
    fun delta(device: Float, qibla: Float): Float = ((device - qibla + 540f) % 360f + 360f) % 360f - 180f

    /** |Δθ| : مقدار الانحراف عن القبلة. */
    fun absDelta(device: Float, qibla: Float): Float = abs(delta(device, qibla))
}
