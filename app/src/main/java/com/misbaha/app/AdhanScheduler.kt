package com.misbaha.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.ZonedDateTime

/**
 * يجدول أقرب أذان قادم باستخدام نفس محرك المواقيت (PrayerCalc) مع التصحيح اليدوي (PrayerAdjust)
 * والمدينة والمنطقة الزمنية. يُستدعى عند كل تغيير: فتح/إغلاق التطبيق، الإعدادات، الإقلاع، تغيّر الوقت.
 */
object AdhanScheduler {
    const val ACTION_FIRE = "com.misbaha.app.ADHAN_FIRE"
    private const val REQ = 4101

    fun currentCity(context: Context): PrayerCity {
        val prefs = PrayerPrefs(context)
        val id = prefs.cityId
        return (if (id == "custom") prefs.customCity() else PrayerCities.byId(id))
            ?: PrayerCities.guessFromTimeZone(java.util.TimeZone.getDefault().id)
    }

    /** أقرب (وقت، رقم الصلاة 0..4) بعد [now] من الصلوات المفعّلة، بالأوقات النهائية بعد التصحيح. */
    fun next(context: Context, cfg: AdhanConfig, now: ZonedDateTime? = null): Pair<ZonedDateTime, Int>? {
        val city = currentCity(context)
        val zone = MoroccoTime.zone(city.zoneId, java.time.LocalDate.now(java.time.ZoneOffset.UTC))
        val t0 = now?.withZoneSameInstant(zone) ?: ZonedDateTime.now(zone)
        val adjust = PrayerAdjustStore(context).load()
        var best: Pair<ZonedDateTime, Int>? = null
        for (d in -1L..2L) {
            val day = adjust.apply(PrayerCalc.compute(t0.toLocalDate().plusDays(d), city))
            for (slot in 0..4) {
                if (!cfg.prayers[slot]) continue
                val t = day.times[AdhanNames.timeIndex[slot]]
                if (t.isAfter(t0) && (best == null || t.isBefore(best.first))) best = t to slot
            }
        }
        return best
    }

    private fun pending(context: Context, slot: Int, at: Long, flags: Int): PendingIntent? =
        PendingIntent.getBroadcast(
            context, REQ,
            Intent(context, AdhanReceiver::class.java).setAction(ACTION_FIRE)
                .putExtra(AdhanService.EXTRA_SLOT, slot).putExtra(AdhanService.EXTRA_AT, at),
            flags or PendingIntent.FLAG_IMMUTABLE
        )

    fun reschedule(context: Context) {
        val ctx = context.applicationContext
        HabousPrayerTimesService.load(ctx)
        HespressData.load(ctx)
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        pending(ctx, 0, 0, PendingIntent.FLAG_NO_CREATE)?.let { am.cancel(it); it.cancel() }
        val cfg = AdhanStore(ctx).load()
        PrayerNotification.refresh(ctx)
        RamadanNotifier.schedule(ctx)
        AdhanSilencer.recover(ctx)
        if (!cfg.enabled || cfg.prayers.none { it }) {
            if (cfg.persistent) AdhanWatchJob.schedule(ctx) else AdhanWatchJob.cancel(ctx)
            return
        }
        AdhanWatchJob.schedule(ctx)
        val (time, slot) = next(ctx, cfg) ?: return
        val at = time.toInstant().toEpochMilli()
        val open = PendingIntent.getActivity(
            ctx, REQ, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val fire = pending(ctx, slot, at, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        // Android 12+ يشترط منح صلاحية المنبّهات الدقيقة. لا نترك الجدولة تنهار
        // إذا لم يمنحها المستخدم: نستخدم منبهاً مسموحاً قد يتأخر حسب قيود النظام.
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S ||
            am.canScheduleExactAlarms()
        ) {
            am.setAlarmClock(AlarmManager.AlarmClockInfo(at, open), fire)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, fire)
        }
    }
}
