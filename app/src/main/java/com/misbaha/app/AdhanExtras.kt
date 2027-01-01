package com.misbaha.app

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import java.util.Locale

private const val ACTION_REFRESH = "com.misbaha.app.PRAYER_NOTIF_REFRESH"
private const val ACTION_MUTE = "com.misbaha.app.SILENCE_MUTE"
private const val ACTION_RESTORE = "com.misbaha.app.SILENCE_RESTORE"
private const val EXTRA_MINUTES = "minutes"

private fun broadcast(ctx: Context, req: Int, action: String, minutes: Int = 0): PendingIntent =
    PendingIntent.getBroadcast(
        ctx, req,
        Intent(ctx, AdhanExtrasReceiver::class.java).setAction(action).putExtra(EXTRA_MINUTES, minutes),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

private fun alarmAt(ctx: Context, at: Long, pi: PendingIntent) {
    val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()) {
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
    } else {
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
    }
}

/** إشعار دائم بالصلاة القادمة مع عدّ تنازلي، يتجدد عند دخول كل وقت. */
object PrayerNotification {
    private const val CHANNEL = "next_prayer"
    private const val ID = 7200
    private const val REQ = 4300

    fun refresh(ctx: Context) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val cfg = AdhanStore(ctx).load()
        val next = if (cfg.persistent) AdhanScheduler.next(ctx, cfg.copy(prayers = List(5) { true })) else null
        if (next == null) {
            nm.cancel(ID)
            (ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(broadcast(ctx, REQ, ACTION_REFRESH))
            return
        }
        val (time, slot) = next
        val at = time.toInstant().toEpochMilli()
        val channel = NotificationChannel(CHANNEL, "الصلاة القادمة", NotificationManager.IMPORTANCE_LOW)
        channel.setShowBadge(false)
        channel.lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        nm.createNotificationChannel(channel)
        val open = PendingIntent.getActivity(
            ctx, REQ, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val clock = "%02d:%02d".format(Locale.US, time.hour, time.minute)
        val n = Notification.Builder(ctx, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("الصلاة القادمة: ${AdhanNames.ar[slot]} — $clock")
            .setContentText("الوقت المتبقي يظهر في العدّاد")
            .setContentIntent(open)
            .setWhen(at)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .build()
        runCatching { nm.notify(ID, n) }
        alarmAt(ctx, at + 1_000L, broadcast(ctx, REQ, ACTION_REFRESH))
    }
}

/** يحوّل الهاتف إلى الصامت بعد الأذان ثم يعيده بعد المدة المختارة. */
object AdhanSilencer {
    private const val REQ_MUTE = 4301
    private const val REQ_RESTORE = 4302
    /** مهلة تكفي لانتهاء الأذان قبل كتم الهاتف. */
    private const val AFTER_ADHAN = 5 * 60_000L

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("adhan_silencer", Context.MODE_PRIVATE)

    fun schedule(ctx: Context, adhanAt: Long, minutes: Int) {
        if (minutes <= 0) return
        alarmAt(ctx, adhanAt + AFTER_ADHAN, broadcast(ctx, REQ_MUTE, ACTION_MUTE, minutes))
    }

    fun mute(ctx: Context, minutes: Int) {
        val audio = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        // لا نغيّر شيئاً إن كان المستخدم قد كتم هاتفه بنفسه
        if (minutes <= 0 || audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val mode = if (nm.isNotificationPolicyAccessGranted) AudioManager.RINGER_MODE_SILENT
        else AudioManager.RINGER_MODE_VIBRATE
        if (runCatching { audio.ringerMode = mode }.isFailure) return
        val until = System.currentTimeMillis() + minutes * 60_000L
        prefs(ctx).edit().putInt("mode", mode).putLong("until", until).apply()
        alarmAt(ctx, until, broadcast(ctx, REQ_RESTORE, ACTION_RESTORE))
    }

    fun restore(ctx: Context) {
        val mode = prefs(ctx).getInt("mode", -1)
        if (mode < 0) return
        val audio = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        // إن غيّر المستخدم الوضع يدوياً أثناء المدة نحترم اختياره
        if (audio.ringerMode == mode) runCatching { audio.ringerMode = AudioManager.RINGER_MODE_NORMAL }
        prefs(ctx).edit().clear().apply()
    }

    /** بعد إعادة التشغيل: أعد الصوت إن فات وقته، وإلا أعد ضبط المنبّه. */
    fun recover(ctx: Context) {
        if (prefs(ctx).getInt("mode", -1) < 0) return
        val until = prefs(ctx).getLong("until", 0L)
        if (System.currentTimeMillis() >= until) restore(ctx)
        else alarmAt(ctx, until, broadcast(ctx, REQ_RESTORE, ACTION_RESTORE))
    }
}

class AdhanExtrasReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_REFRESH -> AdhanScheduler.reschedule(context)
            ACTION_MUTE -> AdhanSilencer.mute(context, intent.getIntExtra(EXTRA_MINUTES, 0))
            ACTION_RESTORE -> AdhanSilencer.restore(context)
        }
    }
}
