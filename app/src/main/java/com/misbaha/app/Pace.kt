package com.misbaha.app

/** خوارزميات البطاقة : سرعة العدّ (متوسط متحرّك أسّي)، الوقت المتبقّي، وحجم الخط المتكيّف. */
object Pace {
    private const val ALPHA = 0.3
    private const val MAX_GAP_MS = 5000L

    /**
     * يحدّث متوسط الفاصل بين ضغطتين (EWMA). الفواصل الطويلة (توقّف) تُهمَل،
     * فلا تفسد التقدير عند أخذ استراحة.
     */
    fun update(prev: Double?, gapMs: Long): Double? {
        if (gapMs <= 0L || gapMs > MAX_GAP_MS) return prev
        return if (prev == null) gapMs.toDouble() else ALPHA * gapMs + (1 - ALPHA) * prev
    }

    /** عدد الضغطات في الدقيقة. */
    fun perMinute(ewmaMs: Double): Int =
        if (ewmaMs <= 0.0) 0 else (60_000.0 / ewmaMs).toInt().coerceIn(1, 600)

    /** الوقت المتبقّي بالثواني لإنهاء [remaining] ضغطة. */
    fun etaSeconds(remaining: Int, ewmaMs: Double): Long =
        if (remaining <= 0 || ewmaMs <= 0.0) 0L else (remaining * ewmaMs / 1000.0).toLong()

    /** حجم الخط حسب طول النص : القصير كبير، والطويل أصغر مع بقاء القراءة مريحة. */
    fun fontSp(length: Int): Int = when {
        length <= 20 -> 30
        length <= 45 -> 26
        length <= 90 -> 22
        length <= 180 -> 19
        length <= 320 -> 17
        else -> 15
    }

    /** مدّة مقروءة (أرقام لاتينية؛ تُحوَّل للعربية في الواجهة عند الحاجة). */
    fun duration(seconds: Long): String = when {
        seconds < 60 -> "أقل من دقيقة"
        seconds < 3600 -> (seconds / 60).toString() + " د"
        else -> (seconds / 3600).toString() + " س " + ((seconds % 3600) / 60).toString() + " د"
    }
}
