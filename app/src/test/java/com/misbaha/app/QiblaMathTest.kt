package com.misbaha.app

import com.misbaha.app.qibla.domain.AngularMath
import com.misbaha.app.qibla.domain.QiblaBearingCalculator
import com.misbaha.app.qibla.domain.QiblaReferenceLocation
import com.misbaha.app.qibla.domain.SensorValidity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QiblaMathTest {
    private val qibla = QiblaBearingCalculator.bearing(
        QiblaReferenceLocation.LATITUDE, QiblaReferenceLocation.LONGITUDE
    )

    @Test fun referenceBearing() = assertEquals(98.73, qibla, 0.05)

    @Test fun fullTurnKeepsSameGeographicDirection() {
        for (h in 0 until 360) {
            val onScreen = AngularMath.norm360(qibla - h)
            assertEquals(qibla, AngularMath.norm360(onScreen + h), 1e-6)
        }
    }

    @Test fun oppositeDirectionIsNeverAligned() {
        val q = qibla.toFloat()
        assertEquals(0f, AngularMath.absDelta(q, q), 0.001f)
        assertEquals(180f, AngularMath.absDelta(AngularMath.norm360(q + 180f), q), 0.001f)
    }

    @Test fun tiltAndInterference() {
        assertTrue(SensorValidity.isTilted(-80f))
        assertFalse(SensorValidity.isTilted(20f))
        assertTrue(SensorValidity.hasInterference(150f))
        assertFalse(SensorValidity.hasInterference(null))
    }
}
