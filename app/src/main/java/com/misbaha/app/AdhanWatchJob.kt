package com.misbaha.app

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context

/** فحص دوري بلا إنترنت: يعيد جدولة الأذان إن انقطعت سلسلة المنبّهات. لا ينجو من «الإيقاف الإجباري». */
class AdhanWatchJob : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        AdhanScheduler.reschedule(this)
        return false
    }

    override fun onStopJob(params: JobParameters) = false

    companion object {
        private const val JOB_ID = 4202

        private fun jobs(c: Context) = c.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler

        fun schedule(context: Context) {
            if (jobs(context).getPendingJob(JOB_ID) != null) return
            jobs(context).schedule(
                JobInfo.Builder(JOB_ID, ComponentName(context, AdhanWatchJob::class.java))
                    .setPeriodic(6L * 3600 * 1000)
                    .setPersisted(true)
                    .build()
            )
        }

        fun cancel(context: Context) = jobs(context).cancel(JOB_ID)
    }
}
