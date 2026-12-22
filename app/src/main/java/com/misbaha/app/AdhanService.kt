package com.misbaha.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper

/** خدمة أمامية (mediaPlayback) تشغّل الأذان من الملف المحلي res/raw/adhan_full.mp3 دون إنترنت. */
class AdhanService : Service() {
    private var player: MediaPlayer? = null
    private var focus: AudioFocusRequest? = null
    private val handler = Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) { stopSelf(); return START_NOT_STICKY }
        val slot = intent?.getIntExtra(EXTRA_SLOT, -1) ?: -1
        val ar = intent?.getBooleanExtra(EXTRA_AR, true) ?: true
        val mode = runCatching { AdhanMode.valueOf(intent?.getStringExtra(EXTRA_MODE) ?: "") }.getOrDefault(AdhanMode.FULL)
        val n = notification(this, slot, ar)
        if (Build.VERSION.SDK_INT >= 29) startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        else startForeground(NOTIF_ID, n)
        play(mode)
        return START_NOT_STICKY
    }

    private fun play(mode: AdhanMode) {
        release()
        val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
        val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT).setAudioAttributes(attrs).build()
        am.requestAudioFocus(focus!!)
        val uri: Uri = if (mode == AdhanMode.FULL) Uri.parse("android.resource://$packageName/${R.raw.adhan_full}")
        else RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        try {
            player = MediaPlayer().apply {
                setAudioAttributes(attrs)
                setWakeMode(this@AdhanService, android.os.PowerManager.PARTIAL_WAKE_LOCK)
                setDataSource(this@AdhanService, uri)
                setOnPreparedListener { it.start() }
                setOnCompletionListener { stopSelf() }
                setOnErrorListener { _, _, _ -> stopSelf(); true }
                prepareAsync()
            }
            handler.postDelayed({ stopSelf() }, 4 * 60_000L)   // أمان: لا يتجاوز 4 دقائق
        } catch (_: Exception) { stopSelf() }
    }

    private fun release() {
        handler.removeCallbacksAndMessages(null)
        runCatching { player?.stop() }
        player?.release(); player = null
        focus?.let { (getSystemService(Context.AUDIO_SERVICE) as AudioManager).abandonAudioFocusRequest(it) }
        focus = null
    }

    override fun onDestroy() { release(); super.onDestroy() }

    companion object {
        const val EXTRA_SLOT = "slot"
        const val EXTRA_AT = "at"
        const val EXTRA_AR = "ar"
        const val EXTRA_MODE = "mode"
        const val ACTION_STOP = "com.misbaha.app.ADHAN_STOP"
        private const val CHANNEL = "adhan"
        private const val NOTIF_ID = 7001

        /** slot = -1 للتجربة اليدوية. */
        fun start(context: Context, slot: Int, mode: AdhanMode, ar: Boolean) {
            val i = Intent(context, AdhanService::class.java)
                .putExtra(EXTRA_SLOT, slot).putExtra(EXTRA_MODE, mode.name).putExtra(EXTRA_AR, ar)
            try {
                context.startForegroundService(i)
            } catch (_: Exception) {
                // احتياط: إن مُنع تشغيل الخدمة الأمامية نعرض إشعاراً عالي الأهمية على الأقل
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(NOTIF_ID, notification(context, slot, ar))
            }
        }

        fun stop(context: Context) {
            context.startService(Intent(context, AdhanService::class.java).setAction(ACTION_STOP))
        }

        private fun notification(context: Context, slot: Int, ar: Boolean): Notification {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ch = NotificationChannel(CHANNEL, if (ar) "الأذان" else "Adhan", NotificationManager.IMPORTANCE_HIGH)
            ch.setSound(null, null); ch.lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            nm.createNotificationChannel(ch)
            val name = if (slot in 0..4) (if (ar) AdhanNames.ar else AdhanNames.fr)[slot] else ""
            val title = if (slot < 0) (if (ar) "تجربة الأذان" else "Test de l'adhan")
            else if (ar) "حان الآن موعد صلاة $name" else "C'est l'heure de la prière : $name"
            val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            val stopPi = PendingIntent.getService(
                context, 1, Intent(context, AdhanService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE
            )
            val stopAction = Notification.Action.Builder(
                Icon.createWithResource(context, android.R.drawable.ic_media_pause), if (ar) "إيقاف" else "Arrêter", stopPi
            ).build()
            val b = Notification.Builder(context, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(title).setContentIntent(open).addAction(stopAction)
                .setCategory(Notification.CATEGORY_ALARM).setOngoing(true).setOnlyAlertOnce(true)
            if (Build.VERSION.SDK_INT >= 31) b.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
            return b.build()
        }
    }
}
