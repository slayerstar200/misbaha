package com.misbaha.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** يستقبل المنبّه الدقيق (غير مُصدَّر): يشغّل الأذان ثم يجدول التالي. */
class AdhanReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != AdhanScheduler.ACTION_FIRE) return
        val store = AdhanStore(context)
        val cfg = store.load()
        val slot = intent.getIntExtra(AdhanService.EXTRA_SLOT, -1)
        val at = intent.getLongExtra(AdhanService.EXTRA_AT, 0L)
        val fresh = System.currentTimeMillis() - at in -60_000L..15 * 60_000L   // لا نشغّل أذاناً فات وقته
        if (cfg.enabled && slot in 0..4 && cfg.prayers[slot] && fresh && store.lastFired != at) {
            store.lastFired = at                                                  // منع التكرار
            // إشعار مستقل يبقى في درج الإشعارات بعد انتهاء صوت الأذان.
            AdhanService.showPrayerAlert(context, slot)
            AdhanService.start(context, slot, cfg.mode)
        }
        AdhanScheduler.reschedule(context)
        // لا ننفّذ اتصالاً شبكياً داخل مستقبل المنبّه؛ الجدولة تعتمد على
        // البيانات المحلية/المحفوظة، والتحديث الشبكي يتم عند فتح التطبيق.
    }
}

/** يعيد الجدولة بعد إعادة التشغيل أو تحديث التطبيق أو تغيّر الوقت/المنطقة الزمنية. */
class AdhanBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        AdhanScheduler.reschedule(context)
    }
}

/** يستقبل طلب إيقاف الأذان من الإشعار دون تشغيل خدمة خلفية جديدة. */
class AdhanStopReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == AdhanService.ACTION_STOP) {
            context.stopService(Intent(context, AdhanService::class.java))
        }
    }
}
