package com.misbaha.app.qibla.domain

enum class QiblaState { SEARCHING, IN_RANGE, OUT_OF_RANGE }

/**
 * SEARCHING/OUT_OF_RANGE → IN_RANGE : |Δθ| ≤ tol لمدة ≥ debounceIn  (يُرجع true = نبضة واحدة)
 * IN_RANGE → OUT_OF_RANGE           : |Δθ| ≥ tol+hyst لمدة ≥ debounceOut
 * confidence < 0.6 → تجميد كامل (لا انتقالات ولا اهتزاز) وتصفير المؤقتات.
 */
class HysteresisStateMachine {
    var state = QiblaState.SEARCHING; private set
    var frozen = false; private set
    private var enterSince = -1L
    private var exitSince = -1L
    private var lastPulseMs: Long? = null

    fun update(absDelta: Float, confidence: Float, nowMs: Long, tol: Float, hyst: Float, debounceInMs: Long): Boolean {
        if (!absDelta.isFinite() || !(confidence >= MIN_CONFIDENCE)) { frozen = true; enterSince = -1; exitSince = -1; return false }
        frozen = false
        val inMs = maxOf(80L, debounceInMs)          // ≥ 80ms دائماً
        when (state) {
            QiblaState.IN_RANGE -> {
                if (absDelta >= tol + hyst) {
                    if (exitSince < 0) exitSince = nowMs
                    if (nowMs - exitSince >= EXIT_DEBOUNCE_MS) { state = QiblaState.OUT_OF_RANGE; exitSince = -1 }
                } else exitSince = -1
            }
            else -> {
                if (absDelta <= tol) {
                    if (enterSince < 0) enterSince = nowMs
                    if (nowMs - enterSince >= inMs) { state = QiblaState.IN_RANGE; enterSince = -1
                        val last = lastPulseMs
                        if (last != null && nowMs - last < COOLDOWN_MS) return false
                        lastPulseMs = nowMs
                        return true
                    }
                } else enterSince = -1
            }
        }
        return false
    }

    fun reset() { state = QiblaState.SEARCHING; frozen = false; enterSince = -1; exitSince = -1 }

    companion object {
        const val MIN_CONFIDENCE = 0.6f
        const val COOLDOWN_MS = 1500L             // أقل مدة بين نبضتين
        const val EXIT_DEBOUNCE_MS = 120L          // ≥ 120ms للخروج
    }
}
