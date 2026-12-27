package com.misbaha.app.qibla.sensors

import com.misbaha.app.qibla.domain.SensorValidity
import kotlin.math.sqrt
import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import com.misbaha.app.qibla.domain.AngularMath

/**
 * RotationVector أساسي؛ وإلا Accelerometer+Magnetometer. يُسجَّل فقط بين start() وstop()
 * (بطارية صفر عند إغلاق الشاشة). الاتجاه المُرجَع نحو الشمال الحقيقي (بعد تصحيح الانحراف المغناطيسي).
 */
class OrientationProvider(
    context: Context,
    lat: Double, lng: Double,
    private val displayRotation: () -> Int,
    private val onHeading: (heading: Float, tilted: Boolean, interference: Boolean) -> Unit,
    private val onAccuracy: (Int) -> Unit
) : SensorEventListener {
    private val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rot = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val acc = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val mag = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    private val declination = GeomagneticField(lat.toFloat(), lng.toFloat(), 0f, System.currentTimeMillis()).declination
    private val r = FloatArray(9); private val r2 = FloatArray(9); private val o = FloatArray(3)
    private val g = FloatArray(3); private val m = FloatArray(3)
    private var hasG = false; private var hasM = false
    private var fieldUt: Float? = null

    // بدون مغناطيسي لا يوجد شمال حقيقي، حتى لو وُجد RotationVector افتراضي
    val available: Boolean get() = mag != null && (rot != null || acc != null)
    val usingRotationVector: Boolean get() = rot != null

    fun start() {
        if (!available) return
        if (rot != null) {
            sm.registerListener(this, rot, SensorManager.SENSOR_DELAY_UI)
            sm.registerListener(this, mag, SensorManager.SENSOR_DELAY_UI)   // للدقة وكشف التشويش
        } else if (acc != null && mag != null) {
            sm.registerListener(this, acc, SensorManager.SENSOR_DELAY_UI)
            sm.registerListener(this, mag, SensorManager.SENSOR_DELAY_UI)
        }
    }

    fun stop() { sm.unregisterListener(this); hasG = false; hasM = false; fieldUt = null }

    override fun onSensorChanged(e: SensorEvent) {
        when (e.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> { SensorManager.getRotationMatrixFromVector(r, e.values); emit() }
            Sensor.TYPE_ACCELEROMETER -> if (rot == null) { smooth(g, e.values, hasG); hasG = true; fuse() }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                val (x, y, z) = e.values
                fieldUt = sqrt(x * x + y * y + z * z)
                onAccuracy(e.accuracy)   // بعض الأجهزة لا تستدعي onAccuracyChanged
                if (rot == null) { smooth(m, e.values, hasM); hasM = true; fuse() }
            }
        }
    }

    /** مرشّح تمرير منخفض للقيم الخام في المسار الاحتياطي. */
    private fun smooth(out: FloatArray, v: FloatArray, started: Boolean) {
        for (i in 0 until 3) out[i] = if (started) out[i] + 0.2f * (v[i] - out[i]) else v[i]
    }

    private fun fuse() { if (hasG && hasM && SensorManager.getRotationMatrix(r, null, g, m)) emit() }

    private fun emit() {
        val (x, y) = when (displayRotation()) {
            Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
            else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
        }
        SensorManager.remapCoordinateSystem(r, x, y, r2)
        SensorManager.getOrientation(r2, o)
        val pitch = Math.toDegrees(o[1].toDouble()).toFloat()
        onHeading(AngularMath.norm360(Math.toDegrees(o[0].toDouble()).toFloat() + declination),
            SensorValidity.isTilted(pitch), SensorValidity.hasInterference(fieldUt))
    }

    override fun onAccuracyChanged(s: Sensor, accuracy: Int) { if (s.type == Sensor.TYPE_MAGNETIC_FIELD) onAccuracy(accuracy) }
}
