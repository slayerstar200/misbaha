package com.misbaha.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import java.time.ZoneId
import java.util.concurrent.atomic.AtomicBoolean

/** تحديد الموقع الآلي (بدون Google Play Services وبدون إنترنت). معزول عن بقية التطبيق. */
object PrayerLocator {

    private fun granted(context: Context, permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    fun hasFine(context: Context) = granted(context, Manifest.permission.ACCESS_FINE_LOCATION)

    fun hasPermission(context: Context): Boolean =
        granted(context, Manifest.permission.ACCESS_COARSE_LOCATION) || hasFine(context)

    /** هل أُضيف إذن الموقع في AndroidManifest.xml؟ (بدونه يرفض أندرويد الطلب فوراً دون أي نافذة). */
    @Suppress("DEPRECATION")
    fun isDeclaredInManifest(context: Context): Boolean = try {
        val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        val list = info.requestedPermissions?.toList() ?: emptyList()
        Manifest.permission.ACCESS_COARSE_LOCATION in list || Manifest.permission.ACCESS_FINE_LOCATION in list
    } catch (e: Exception) {
        true // لا نمنع المحاولة إن تعذّر الفحص
    }

    /** هل خدمة الموقع في الهاتف مفعّلة؟ */
    fun isLocationEnabled(context: Context): Boolean {
        val lm = context.applicationContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return false
        return try {
            if (Build.VERSION.SDK_INT >= 28) lm.isLocationEnabled
            else lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ||
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER)
        } catch (e: Exception) {
            false
        }
    }

    /**
     * يستدعي onResult مرة واحدة فقط على الخيط الرئيسي:
     * بآخر موقع معروف، وإلا بأول تحديث جديد، وإلا null بعد 20 ثانية.
     */
    @Suppress("DEPRECATION", "MissingPermission")
    fun fetch(context: Context, onResult: (Location?) -> Unit) {
        val main = Handler(Looper.getMainLooper())
        val done = AtomicBoolean(false)
        val listeners = mutableListOf<LocationListener>()
        val lm = context.applicationContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

        fun cleanup() {
            for (l in listeners) {
                try {
                    lm?.removeUpdates(l)
                } catch (e: Exception) {
                }
            }
            listeners.clear()
        }

        fun finish(l: Location?) {
            if (done.compareAndSet(false, true)) {
                cleanup()
                if (Looper.myLooper() == Looper.getMainLooper()) onResult(l) else main.post { onResult(l) }
            }
        }

        if (lm == null) {
            finish(null)
            return
        }
        val fine = hasFine(context)
        // إن مُنح الإذن التقريبي فقط فمزوّد GPS ممنوع (يرمي SecurityException)
        val providers = mutableListOf(LocationManager.NETWORK_PROVIDER)
        if (fine) providers.add(LocationManager.GPS_PROVIDER)
        providers.add(LocationManager.PASSIVE_PROVIDER)

        // 1) آخر موقع معروف: نجرّب كل مزوّد على حدة حتى لا يُسقط خطأ واحد البقية
        var best: Location? = null
        for (p in providers) {
            try {
                val l = lm.getLastKnownLocation(p) ?: continue
                if (best == null || l.time > best.time) best = l
            } catch (e: Exception) {
            }
        }
        if (best != null) {
            finish(best)
            return
        }

        // 2) لا يوجد موقع محفوظ: ننتظر أول تحديث من المزوّدات المفعّلة
        var registered = 0
        for (p in providers) {
            if (p == LocationManager.PASSIVE_PROVIDER) continue
            try {
                if (!lm.isProviderEnabled(p)) continue
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) = finish(location)
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                    override fun onProviderEnabled(provider: String) {}
                    override fun onProviderDisabled(provider: String) {}
                }
                lm.requestLocationUpdates(p, 0L, 0f, listener, Looper.getMainLooper())
                listeners.add(listener)
                registered++
            } catch (e: Exception) {
            }
        }
        if (registered == 0) {
            finish(null)
            return
        }
        main.postDelayed({ finish(null) }, 20_000L)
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
