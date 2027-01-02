package com.misbaha.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.*
import android.os.SystemClock
import android.widget.RemoteViews
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime

class RamadanWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        HabousPrayerTimesService.load(context.applicationContext)
        HespressData.load(context.applicationContext)
        val now = ZonedDateTime.now()
        val today = RamadanNotifier.day(context, LocalDate.now()).times
        val next = listOf("الإمساك" to today[0], "الإفطار" to today[4]).firstOrNull { it.second.isAfter(now) }
            ?: ("الإمساك" to RamadanNotifier.day(context, LocalDate.now().plusDays(1)).times[0])
        val views = RemoteViews(context.packageName, R.layout.widget_ramadan)
        val adj = Storage(context).load().settings.hijriAdjust
        views.setTextViewText(R.id.w_date, Fmt.hijriDate(LocalDate.now(), adj))
        views.setTextViewText(R.id.w_label, "باقي على ${next.first}")
        views.setChronometerCountDown(R.id.w_timer, true)
        views.setChronometer(R.id.w_timer,
            SystemClock.elapsedRealtime() + Duration.between(now, next.second).toMillis(), null, true)
        views.setOnClickPendingIntent(R.id.w_root, PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
        manager.updateAppWidget(ids, views)
    }

    companion object {
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, RamadanWidget::class.java))
            if (ids.isNotEmpty()) RamadanWidget().onUpdate(context, manager, ids)
        }
    }
}
