package com.misbaha.app.qibla.domain

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** اتجاه القبلة (من الشمال الحقيقي) بدائرة عظمى نحو الكعبة، يُحسب من موقع المستخدم. */
object QiblaBearingCalculator {
    private const val KAABA_LAT = 21.422487
    private const val KAABA_LNG = 39.826206

    fun bearing(lat: Double, lng: Double): Double {
        val p1 = Math.toRadians(lat); val p2 = Math.toRadians(KAABA_LAT)
        val dl = Math.toRadians(KAABA_LNG - lng)
        val y = sin(dl) * cos(p2)
        val x = cos(p1) * sin(p2) - sin(p1) * cos(p2) * cos(dl)
        return AngularMath.norm360(Math.toDegrees(atan2(y, x)))
    }
}
