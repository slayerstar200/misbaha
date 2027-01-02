package com.misbaha.app

import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import java.time.LocalDate
import java.time.ZonedDateTime

/** تذكيرات رمضان (ليست أذاناً): تعتمد نفس المدينة والمواقيت والتصحيح اليدوي. */
object RamadanNotifier {
    private const val CHANNEL = "ramadan_reminders"
    private const val REQ = 4301
    private val texts = listOf(
        "وقت السحور" to "بقي ساعة على الإمساك",
        "قرب الإفطار" to "بقي ربع ساعة على المغرب، أكثر من الدعاء",
        "التراويح" to "لا تنس صلاة التراويح"
    )

    fun day(context: Context, date: LocalDate): PrayerDay = PrayerAdjustStore(context).load()
        .apply(PrayerCalc.compute(date, AdhanScheduler.currentCity(context)))

    private fun intent(context: Context, kind: Int, flags: Int) = PendingIntent.getBroadcast(
        context, REQ, Intent(context, RamadanReceiver::class.java).putExtra("kind", kind),
        flags or PendingIntent.FLAG_IMMUTABLE
    )

    fun schedule(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        intent(context, 0, PendingIntent.FLAG_NO_CREATE)?.let { am.cancel(it) }
        RamadanWidget.refresh(context)
        val prefs = context.getSharedPreferences("ramadan_hub", Context.MODE_PRIVATE)
        val mode = ramadanMode(context)
        if (!prefs.getBoolean("notify", false)) return
        val adj = Storage(context).load().settings.hijriAdjust.toLong()
        val now = ZonedDateTime.now()
        val today = LocalDate.now()
        val current = MoroccoHijri.from(today.plusDays(adj))
        // في الوضع التلقائي نبحث سنة كاملة عن أقرب تذكير، فيبدأ رمضان دون فتح التطبيق
        for (offset in -1L..400L) {
            val date = today.plusDays(offset)
            val h = MoroccoHijri.from(date.plusDays(adj))
            val month = h.month
            if (mode == RamadanMode.OFF && month == current.month && h.year == current.year) continue
            val nextMonth = MoroccoHijri.from(date.plusDays(adj + 1)).month
            val on = mode == RamadanMode.ON && date == today
            if (!on && month != 9 && nextMonth != 9) continue
            val t = day(context, date).times
            val next = listOfNotNull(
                if (on || month == 9) 0 to t[0].minusMinutes(60) else null,
                if (on || month == 9) 1 to t[4].minusMinutes(15) else null,
                if (on || nextMonth == 9) 2 to t[5].plusMinutes(15) else null
            ).firstOrNull { it.second.isAfter(now) } ?: continue
            val at = next.second.toInstant().toEpochMilli()
            val fire = intent(context, next.first, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
            if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms())
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, fire)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, fire)
            return
        }
    }

    /** قناة عادية: يحترم النظام الوضع الصامت و«عدم الإزعاج». */
    fun show(context: Context, kind: Int) {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) return
        val nm = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "تذكيرات رمضان", NotificationManager.IMPORTANCE_DEFAULT))
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(context, CHANNEL) else Notification.Builder(context)
        val (title, text) = texts.getOrNull(kind) ?: return
        nm.notify(REQ + kind, builder.setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title).setContentText(text).setAutoCancel(true)
            .setContentIntent(PendingIntent.getActivity(context, REQ,
                Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)).build())
    }
}

class RamadanReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        HabousPrayerTimesService.load(context.applicationContext)
        HespressData.load(context.applicationContext)
        RamadanNotifier.show(context, intent.getIntExtra("kind", -1))
        RamadanNotifier.schedule(context.applicationContext)
    }
}

internal fun ramadanMode(context: Context): RamadanMode {
    val p = context.getSharedPreferences("ramadan_hub", Context.MODE_PRIVATE)
    val h = MoroccoHijri.from(LocalDate.now().plusDays(Storage(context).load().settings.hijriAdjust.toLong()))
    val stored = RamadanMode.entries.firstOrNull { it.name == p.getString("mode", null) } ?: RamadanMode.AUTO
    return RamadanEngine.effectiveMode(stored, p.getString("mode_day", null), LocalDate.now().toString(),
        p.getString("mode_month", null), "${h.year}-${h.month}")
}
