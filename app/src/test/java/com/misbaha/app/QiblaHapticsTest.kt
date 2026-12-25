package com.misbaha.app

import com.misbaha.app.qibla.domain.HysteresisStateMachine
import com.misbaha.app.qibla.domain.SensorValidity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QiblaHapticsTest {
    private val m = HysteresisStateMachine()
    private var t = 0L

    /** عدد النبضات خلال مدة بانحراف ثابت (عينة كل 60ms). */
    private fun hold(delta: Float, ms: Long = 600, conf: Float = 1f): Int {
        var n = 0
        val end = t + ms
        while (t < end) { if (m.update(delta, conf, t, 3f, 3f, 80)) n++; t += 60 }
        return n
    }

    @Test fun onePulseWhileStaying() = assertEquals(1, hold(2f, 5000))

    @Test fun jitterAtEdgeDoesNotRepeat() {
        hold(1f)
        repeat(50) { assertEquals(0, hold(if (it % 2 == 0) 2.9f else 4f, 180)) }
    }

    @Test fun leaveAndReturnPulsesAgain() {
        assertEquals(1, hold(0f)); hold(20f, 2000)
        assertEquals(1, hold(0f))
    }

    @Test fun cooldownBlocksQuickReturn() {
        assertEquals(1, hold(0f, 200)); hold(20f, 300)
        assertEquals(0, hold(0f, 300))
    }

    @Test fun unreliableDataNeverPulses() {
        assertEquals(0, hold(0f, conf = 0f))
        assertEquals(0, hold(Float.NaN))
        assertEquals(0, hold(0f, conf = Float.NaN))
    }

    @Test fun validity() {
        assertTrue(SensorValidity.isReliable(42f, 10f))
        assertFalse(SensorValidity.isReliable(150f, 10f))
        assertFalse(SensorValidity.isReliable(42f, 80f))
    }
}
