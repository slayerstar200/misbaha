package com.misbaha.app.qibla.domain

import kotlin.math.abs

/** هل قراءة الاتجاه صالحة للاهتزاز؟ */
object SensorValidity {
    const val MIN_FIELD_UT = 20f   // المجال المغناطيسي للأرض تقريباً 25–65 µT
    const val MAX_FIELD_UT = 75f
    const val MAX_PITCH_DEG = 65f  // قرب الوضع العمودي يصبح السمت غير مستقر

    /** fieldUt = null إن لم تصل قراءة من المغناطيسي. */
    fun isReliable(fieldUt: Float?, pitchDeg: Float): Boolean =
        !isTilted(pitchDeg) && !hasInterference(fieldUt)

    /** قرب الوضع العمودي: السمت قد يقفز 180°. */
    fun isTilted(pitchDeg: Float): Boolean = abs(pitchDeg) > MAX_PITCH_DEG

    /** مجال خارج مدى المجال الأرضي: معدن أو مغناطيس قريب. */
    fun hasInterference(fieldUt: Float?): Boolean =
        fieldUt != null && fieldUt !in MIN_FIELD_UT..MAX_FIELD_UT
}
