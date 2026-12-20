package com.misbaha.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import java.time.ZoneId
import java.util.concurrent.atomic.AtomicBoolean

/** تحديد الموقع الآلي (بدون Google Play Services وبدون إنترنت). معزول عن بقية التطبيق. */
object PrayerLocator {

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    /** يستدعي onResult مرة واحدة فقط (بآخر موقع معروف، أو بتحديث واحد، أو null بعد 15 ثانية). */
    @Suppress("DEPRECATION", "MissingPermission")
    fun fetch(context: Context, onResult: (Location?) -> Unit) {
        val done = AtomicBoolean(false)
        fun finish(l: Location?) {
            if (done.compareAndSet(false, true)) onResult(l)
        }
        val lm = context.applicationContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (lm == null) {
            finish(null)
            return
        }
        try {
            var best: Location? = null
            for (p in lm.getProviders(true)) {
                val l = lm.getLastKnownLocation(p) ?: continue
                if (best == null || l.time > best.time) best = l
            }
            if (best != null) {
                finish(best)
                return
            }
            val provider = when {
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                else -> null
            }
            if (provider == null) {
                finish(null)
                return
            }
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) = finish(location)
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                override fun onProviderEnabled(provider: String) {}
                override fun onProviderDisabled(provider: String) {}
            }
            lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
            Handler(Looper.getMainLooper()).postDelayed({
                if (!done.get()) {
                    try {
                        lm.removeUpdates(listener)
                    } catch (e: Exception) {
                    }
                    finish(null)
                }
            }, 15_000L)
        } catch (e: Exception) {
            finish(null)
        }
    }

    /** مدينة مخصّصة من إحداثيات الجهاز؛ طريقة الحساب من أقرب مدينة في القائمة. */
    fun toCity(location: Location, ar: String, fr: String): PrayerCity {
        val near = PrayerCities.nearest(location.latitude, location.longitude)
        return PrayerCity(
            id = "custom",
            ar = ar,
            fr = fr,
            lat = location.latitude,
            lng = location.longitude,
            zoneId = ZoneId.systemDefault().id,
            method = near.method
        )
    }
}
