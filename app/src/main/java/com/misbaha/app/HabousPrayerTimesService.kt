package com.misbaha.app

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

/**
 * خدمة مواقيت وزارة الأوقاف: تنزيل وتحديث تلقائي وإعلام الشاشات والأذان.
 * منطق التحليل والتحقق والتخزين في [HabousStore].
 */
object HabousPrayerTimesService {
    private const val MAX_BYTES = 2 * 1024 * 1024
    private const val JOB_ID = 4201
    private val busy = AtomicBoolean(false)

    /** يتغيّر عند وصول بيانات أو خطأ جديد كي تُعيد الشاشات القراءة. */
    var version by mutableIntStateOf(0)
        private set

    private fun dir(c: Context) = File(c.applicationContext.filesDir, "habous")
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("habous_status", Context.MODE_PRIVATE)
    private fun today() = LocalDate.now(ZoneOffset.UTC) // المغرب على غرينتش، كما في ملف الوزارة

    /** آخر خطأ للشهر الحالي، أو null إن نجحت آخر محاولة. */
    fun lastError(c: Context): String? = prefs(c).getString("error", null)

    fun load(c: Context) = HabousStore.load(dir(c), today())

    private fun download(url: String): ByteArray {
        val con = URL(url).openConnection() as HttpURLConnection
        try {
            con.connectTimeout = 15000
            con.readTimeout = 20000
            con.instanceFollowRedirects = false
            con.useCaches = false
            con.setRequestProperty("User-Agent", "Ridwan/1.0 (Android prayer times)")
            val code = con.responseCode
            if (code == 404) throw HabousException("لم تنشر الوزارة ملف هذا الشهر بعد", notPublished = true)
            if (code != 200) throw HabousException("موقع الوزارة أجاب بالرمز $code")
            val out = ByteArrayOutputStream()
            con.inputStream.use { input ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    out.write(buffer, 0, n)
                    if (out.size() > MAX_BYTES) throw HabousException("ملف أكبر من المتوقع")
                }
            }
            return out.toByteArray()
        } finally {
            con.disconnect()
        }
    }

    /** متزامنة: لا تُستدعى من الخيط الرئيسي. تُرجع true إن تغيّرت البيانات. */
    private fun sync(c: Context, force: Boolean): Boolean {
        load(c)
        var changed = false
        for (month in HabousStore.due(dir(c), today(), System.currentTimeMillis(), force)) {
            val current = month.monthValue == today().monthValue
            try {
                if (HabousStore.update(dir(c), month, System.currentTimeMillis(), ::download)) changed = true
                if (current) prefs(c).edit().remove("error").apply()
            } catch (e: Exception) {
                // الشهر القادم غير المنشور ليس خطأ
                val notYet = !current && (e as? HabousException)?.notPublished == true
                val message = (e as? HabousException)?.message ?: "تعذّر الاتصال بموقع الوزارة"
                if (!notYet) prefs(c).edit().putString("error", "$month: $message").apply()
            }
        }
        return changed
    }

    /**
     * [done] على الخيط الرئيسي. لا يُعاد ضبط الأذان إلا بعد وصول بيانات جديدة
     * اجتازت التحقق؛ عند الفشل يبقى كل شيء كما كان.
     */
    fun refresh(context: Context, force: Boolean = false, done: () -> Unit = {}) {
        val c = context.applicationContext
        if (!busy.compareAndSet(false, true)) return done()
        thread {
            val changed = runCatching { sync(c, force) }.getOrDefault(false)
            busy.set(false)
            Handler(Looper.getMainLooper()).post {
                version++
                if (changed) AdhanScheduler.reschedule(c)
                done()
            }
        }
    }

    /** فحص يومي في الخلفية عند توفر الشبكة، حتى لو لم يُفتح التطبيق. */
    fun schedule(context: Context) {
        val jobs = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
        if (jobs.getPendingJob(JOB_ID) != null) return
        jobs.schedule(
            JobInfo.Builder(JOB_ID, ComponentName(context, HabousRefreshJob::class.java))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(24L * 3600 * 1000)
                .setPersisted(true)
                .build()
        )
    }
}

class HabousRefreshJob : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        HabousPrayerTimesService.refresh(this) { jobFinished(params, false) }
        return true
    }

    override fun onStopJob(params: JobParameters) = false
}
