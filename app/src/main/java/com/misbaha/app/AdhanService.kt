package com.misbaha.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.pm.PackageManager
import android.content.Context
import android.content.Intent
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.media.VolumeProvider
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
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
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import android.Manifest

/** خدمة أمامية (mediaPlayback) تشغّل الأذان من ملف محلي في res/raw دون إنترنت. */
class AdhanService : Service() {
    private var player: MediaPlayer? = null
    private var focus: AudioFocusRequest? = null
    private val handler = Handler(Looper.getMainLooper())
    private var session: MediaSession? = null
    private var volumeWatcher: BroadcastReceiver? = null
    private var silenced = false
    private var vibrator: android.os.Vibrator? = null
    private var flipListener: SensorEventListener? = null
    private var screenLock: android.os.PowerManager.WakeLock? = null

    /** يضيء الشاشة دون فتح القفل. بعض الأجهزة تمنع ذلك. */
    @Suppress("DEPRECATION")
    private fun wakeScreen() {
        val pm = getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
        if (pm.isInteractive) return
        screenLock = pm.newWakeLock(
            android.os.PowerManager.SCREEN_BRIGHT_WAKE_LOCK or android.os.PowerManager.ACQUIRE_CAUSES_WAKEUP,
            "ridwan:adhan"
        ).apply { acquire(30_000L) }
    }

    /** اهتزاز متكرر يُلغى مع الصوت. */
    @Suppress("DEPRECATION")
    private fun startVibration() {
        val v = getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator
        if (!v.hasVibrator()) return
        val pattern = longArrayOf(0, 600, 1400)
        val alarm = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
        if (Build.VERSION.SDK_INT >= 26) v.vibrate(android.os.VibrationEffect.createWaveform(pattern, 0), alarm)
        else v.vibrate(pattern, 0, alarm)
        vibrator = v
    }

    /** يوقف الأذان حين يُقلب الهاتف على وجهه (لا إن كان مقلوباً من البداية). */
    private fun watchFlip() {
        val sm = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        val listener = object : SensorEventListener {
            private var wasUp = false
            override fun onSensorChanged(event: SensorEvent) {
                val z = event.values[2]
                if (z > 0f) wasUp = true
                else if (wasUp && z < -8.5f) silence()
            }
            override fun onAccuracyChanged(s: Sensor?, accuracy: Int) {}
        }
        sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
        flipListener = listener
    }

    private fun stopExtras() {
        vibrator?.cancel(); vibrator = null
        flipListener?.let { (getSystemService(Context.SENSOR_SERVICE) as SensorManager).unregisterListener(it) }
        flipListener = null
        screenLock?.let { if (it.isHeld) it.release() }
        screenLock = null
    }
    private val finishAfterKey = Runnable { stopSelf() }

    /**
     * زر خفض الصوت خارج التطبيق (الخلفية / الشاشة المقفلة):
     * جلسة وسائط بصوت «بعيد» تستقبل الزر دون أن يتغيّر صوت الهاتف.
     */
    private fun captureVolumeKeys() {
        val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        session = MediaSession(this, "adhan").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPause() { silence() }
                override fun onStop() { silence() }
            })
            setPlaybackState(PlaybackState.Builder()
                .setActions(PlaybackState.ACTION_STOP or PlaybackState.ACTION_PAUSE)
                .setState(PlaybackState.STATE_PLAYING, 0L, 1f).build())
            setPlaybackToRemote(object : VolumeProvider(VolumeProvider.VOLUME_CONTROL_RELATIVE, 10, 5) {
                override fun onAdjustVolume(direction: Int) {
                    when {
                        direction < 0 -> silence()
                        // رفع الصوت يبقى يعمل على صوت الأذان
                        direction > 0 && !silenced -> runCatching {
                            am.adjustStreamVolume(AudioManager.STREAM_ALARM, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                        }
                        direction == 0 && silenced -> { handler.removeCallbacks(finishAfterKey); stopSelf() }
                    }
                }
            })
            isActive = true
        }
        // احتياط لأجهزة لا توجّه الزر إلى الجلسة: نرصد الخفض ثم نعيد المستوى كما كان
        val watcher = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val stream = intent.getIntExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", -1)
                val now = intent.getIntExtra("android.media.EXTRA_VOLUME_STREAM_VALUE", -1)
                val before = intent.getIntExtra("android.media.EXTRA_PREV_VOLUME_STREAM_VALUE", -1)
                if (stream < 0 || now < 0 || now >= before) return
                runCatching { am.setStreamVolume(stream, before, 0) }
                silence()
            }
        }
        val filter = IntentFilter("android.media.VOLUME_CHANGED_ACTION")
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(watcher, filter, Context.RECEIVER_NOT_EXPORTED)
        else registerReceiver(watcher, filter)
        volumeWatcher = watcher
    }

    /** يوقف الصوت ويغلق الإشعار فوراً، ويبقي الجلسة لحظة حتى لا يخفض الضغط المطوّل صوت الهاتف. */
    private fun silence() {
        if (!silenced) {
            silenced = true
            playing = false
            stopExtras()
            handler.removeCallbacksAndMessages(null)
            runCatching { player?.stop() }
            player?.release(); player = null
            stopForeground(STOP_FOREGROUND_REMOVE)
        }
        handler.removeCallbacks(finishAfterKey)
        handler.postDelayed(finishAfterKey, 1200L)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) { stopSelf(); return START_NOT_STICKY }
        val slot = intent?.getIntExtra(EXTRA_SLOT, -1) ?: -1
        val mode = runCatching { AdhanMode.valueOf(intent?.getStringExtra(EXTRA_MODE) ?: "") }.getOrDefault(AdhanMode.FULL)
        val allowSilent = intent?.getBooleanExtra(EXTRA_ALLOW_SILENT, false) ?: false
        val n = notification(this, slot)
        if (Build.VERSION.SDK_INT >= 29) startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        else startForeground(NOTIF_ID, n)
        play(mode, allowSilent)
        return START_NOT_STICKY
    }

    private fun play(mode: AdhanMode, allowSilent: Boolean) {
        release()
        val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (!allowSilent && am.ringerMode != AudioManager.RINGER_MODE_NORMAL) {
            stopSelf()
            return
        }
        playing = true
        silenced = false
        val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(attrs)
            .setAcceptsDelayedFocusGain(false)
            .build()
        focus = request
        if (am.requestAudioFocus(request) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
            // لا تبدأ تشغيل الأذان فوق صوت آخر إذا رفض النظام منح التركيز الصوتي.
            focus = null
            stopSelf()
            return
        }
        val uri: Uri = if (mode == AdhanMode.FULL) Uri.parse("android.resource://$packageName/${R.raw.adhan}")
        else RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val cfg = AdhanStore(this).load()
        val level = cfg.volume / 100f
        try {
            player = MediaPlayer().apply {
                setAudioAttributes(attrs)
                setVolume(level, level)
                setWakeMode(this@AdhanService, android.os.PowerManager.PARTIAL_WAKE_LOCK)
                setDataSource(this@AdhanService, uri)
                setOnPreparedListener { it.start() }
                setOnCompletionListener { stopSelf() }
                setOnErrorListener { _, _, _ -> stopSelf(); true }
                prepareAsync()
            }
            captureVolumeKeys()
            if (cfg.vibrateWithAdhan) startVibration()
            if (cfg.stopOnFlip) watchFlip()
            if (cfg.screenOn) wakeScreen()
            handler.postDelayed({ stopSelf() }, 4 * 60_000L)   // أمان: لا يتجاوز 4 دقائق
        } catch (_: Exception) { stopSelf() }
    }

    private fun release() {
        stopExtras()
        handler.removeCallbacksAndMessages(null)
        volumeWatcher?.let { runCatching { unregisterReceiver(it) } }
        volumeWatcher = null
        session?.release(); session = null
        runCatching { player?.stop() }
        player?.release(); player = null
        focus?.let { (getSystemService(Context.AUDIO_SERVICE) as AudioManager).abandonAudioFocusRequest(it) }
        focus = null
    }

    override fun onDestroy() {
        playing = false
        release(); super.onDestroy() }

    companion object {
        /** للواجهة: هل يُشغَّل صوت الآن. */
        var playing by androidx.compose.runtime.mutableStateOf(false)
            private set
        const val EXTRA_SLOT = "slot"
        const val EXTRA_AT = "at"
        const val EXTRA_MODE = "mode"
        const val ACTION_STOP = "com.misbaha.app.ADHAN_STOP"
        private const val CHANNEL = "adhan"
        private const val NOTIF_ID = 7001
        private const val ALERT_CHANNEL = "adhan_prayer_alerts_v2"
        const val EXTRA_ALLOW_SILENT = "allow_silent_mode"

        /** إشعار مستقل لدخول وقت الصلاة؛ لا يختفي بانتهاء ملف صوت الأذان. */
        fun showPrayerAlert(context: Context, slot: Int) {
            if (slot !in 0..4) return
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) return
            if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return

            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= 26) {
                val channel = NotificationChannel(
                    ALERT_CHANNEL, "تنبيهات دخول وقت الصلاة", NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "إشعار هادئ يظهر عند دخول وقت كل صلاة؛ صوت الأذان والاهتزاز يتحكّم بهما إعداد كل صلاة داخل التطبيق"
                    setSound(null, null)
                    enableVibration(false)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
                nm.createNotificationChannel(channel)
            }
            val open = PendingIntent.getActivity(
                context, 7100 + slot, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val name = AdhanNames.ar[slot]
            val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(context, ALERT_CHANNEL)
                else Notification.Builder(context)
            val alert = builder
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("حان الآن موعد صلاة $name")
                .setContentText("دخل وقت الصلاة — تطبيق الرضوان")
                .setCategory(Notification.CATEGORY_ALARM)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setContentIntent(open)
                .setDefaults(0)
                .build()
            nm.notify(7100 + slot, alert)
        }

        /** slot = -1 للتجربة اليدوية. */
        fun start(context: Context, slot: Int, mode: AdhanMode, allowSilentMode: Boolean = false) {
            val i = Intent(context, AdhanService::class.java)
                .putExtra(EXTRA_SLOT, slot).putExtra(EXTRA_MODE, mode.name)
                .putExtra(EXTRA_ALLOW_SILENT, allowSilentMode)
            try {
                context.startForegroundService(i)
            } catch (_: Exception) {
                // احتياط: إن مُنع تشغيل الخدمة الأمامية يصدر الصوت من قناة الإشعار نفسها
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(NOTIF_ID, fallbackNotification(context, slot, mode))
            }
        }

        /** اهتزاز قصير عند اختيار وضع الاهتزاز، دون إصدار صوت إشعار إضافي. */
        @Suppress("DEPRECATION")
        fun vibrate(context: Context) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.VIBRATE) != PackageManager.PERMISSION_GRANTED) return
            val vibrator: android.os.Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as android.os.VibratorManager
                manager.defaultVibrator
            } else {
                context.getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator
            }
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= 26) {
                vibrator.vibrate(android.os.VibrationEffect.createWaveform(longArrayOf(0, 450, 250, 450), -1))
            } else {
                @Suppress("DEPRECATION") vibrator.vibrate(longArrayOf(0, 450, 250, 450), -1)
            }
        }

        fun stop(context: Context) {
            // stopService مسموح من الخلفية، بخلاف startService على Android 8+.
            context.stopService(Intent(context, AdhanService::class.java))
        }

        private fun fallbackNotification(context: Context, slot: Int, mode: AdhanMode): Notification {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val id = "adhan_fallback_" + mode.name.lowercase()
            val sound = if (mode == AdhanMode.FULL) Uri.parse("android.resource://${context.packageName}/${R.raw.adhan}")
            else RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val channel = NotificationChannel(
                id, if (mode == AdhanMode.FULL) "الأذان الاحتياطي" else "التنبيه الاحتياطي", NotificationManager.IMPORTANCE_HIGH
            )
            channel.setSound(sound, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
            channel.lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            nm.createNotificationChannel(channel)
            val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            val name = if (slot in 0..4) AdhanNames.ar[slot] else ""
            return Notification.Builder(context, id)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("حان الآن موعد صلاة $name")
                .setContentIntent(open)
                .setCategory(Notification.CATEGORY_ALARM)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .build()
        }

        private fun notification(context: Context, slot: Int): Notification {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ch = NotificationChannel(CHANNEL, "الأذان", NotificationManager.IMPORTANCE_HIGH)
            ch.setSound(null, null); ch.lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            nm.createNotificationChannel(ch)
            val name = if (slot in 0..4) AdhanNames.ar[slot] else ""
            val title = if (slot < 0) "تجربة الأذان"
            else "حان الآن موعد صلاة $name"
            val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            val stopIntent = Intent(context, AdhanStopReceiver::class.java)
                .setAction(ACTION_STOP)
            val stopPi = PendingIntent.getBroadcast(
                context, NOTIF_ID, stopIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val stopAction = Notification.Action.Builder(
                Icon.createWithResource(context, android.R.drawable.ic_media_pause),
                "إيقاف الأذان", stopPi
            ).build()
            val b = Notification.Builder(context, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(title)
                .setContentText("الأذان يعمل الآن — اضغط خفض الصوت لإيقافه")
                .setStyle(Notification.BigTextStyle().bigText("الأذان يعمل الآن. يمكنك إيقاف الصوت مباشرة من هذا الإشعار دون فتح تطبيق الرضوان."))
                .setContentIntent(open)
                .addAction(stopAction)
                .setCategory(Notification.CATEGORY_ALARM)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
            if (Build.VERSION.SDK_INT >= 31) b.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
            return b.build()
        }
    }
}
