package com.misbaha.app

import android.app.*
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** القُرّاء المتاحون في التطبيق يقرؤون برواية ورش فقط. */
enum class Reciter(
    val title: String, val folder: String, val riwaya: String,
    val timings: String?, val path: String = "r1"   // مجلد الرواية في mp3quran
) {
    KOUCHI("العيون الكوشي", "laayoun-kouchi", "ورش", "kouchi"),
    KAZABRI("عمر القزابري", "omar-kazabri", "ورش", "kazabri"),
    HUSARY("محمود خليل الحصري", "mahmoud-husary", "ورش", "husary", "r3"),
    ABDULBASIT("عبد الباسط عبد الصمد", "abdulbasit-abdulsamad", "ورش", "abdulbasit", "r2"),
    YASSIN("ياسين الجزائري", "yassen-jazairi", "ورش", "yassin"),
    DOSARI("إبراهيم الدوسري", "ibrahim-dosari", "ورش", "dosari");

    val tracked: Boolean get() = timings != null
}

/** مشغّل التلاوة من mp3quran. */
object QuranPlayer {
    var reciter by mutableStateOf(Reciter.KOUCHI); private set
    var sura by mutableStateOf(0); private set
    var name by mutableStateOf(""); private set
    var playing by mutableStateOf(false); private set
    var loading by mutableStateOf(false); private set
    var error by mutableStateOf(false); private set
    var volume by mutableStateOf(1f); private set
    /** نية المستخدم: تبقى صحيحة أثناء التحميل، وتصير خاطئة إن أوقف مؤقتاً. */
    var wantPlay by mutableStateOf(false); private set
    internal var serviceRequested = false
    private var mp: ExoPlayer? = null
    private var names: List<String> = emptyList()
    private var ready = false
    private var lastPosition = 0   // لاستئناف التلاوة من موضعها بعد انقطاع الشبكة

    val position: Int get() {
        val p = mp
        if (!ready || p == null) return 0
        lastPosition = p.currentPosition.toInt()
        return lastPosition
    }
    val duration: Int get() = if (ready) mp?.duration?.takeIf { it > 0 }?.toInt() ?: 0 else 0

    private val attrs = AudioAttributes.Builder().setUsage(C.USAGE_MEDIA)
        .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH).build()

    private fun prefs(context: Context) = context.getSharedPreferences("quran", Context.MODE_PRIVATE)

    fun restore(context: Context) {
        // تنظيف تنزيلات قارئ أُزيل من التطبيق
        java.io.File(context.filesDir, "audio/LHARRAZ").deleteRecursively()
        val saved = prefs(context).getString("reciter", null)
        reciter = Reciter.values().firstOrNull { it.name == saved } ?: Reciter.KOUCHI
    }

    fun setLevel(v: Float) { volume = v.coerceIn(0f, 1f); mp?.volume = volume }

    /** رابط ملف السورة للقارئ المحدد برواية ورش. */
    fun audioUrl(context: Context, r: Reciter, no: Int, mirror: Boolean): String =
        "https://cdn.mp3quran.net/${if (mirror) "download/audio" else "audio"}/${r.folder}/${r.path}/" +
            no.toString().padStart(3, '0') + ".mp3"

    /** تغيير القارئ أثناء التلاوة يعيد السورة من أولها، لأن لكل تسجيل أزمنته. المتوقفة لا تُشغَّل من نفسها. */
    fun select(context: Context, r: Reciter) {
        if (r == reciter) return
        val restart = sura != 0 && (wantPlay || error)
        reciter = r
        prefs(context).edit().putString("reciter", r.name).apply()
        if (restart) play(context, sura) else if (sura != 0) stop(context)
    }


    fun play(context: Context, no: Int, suraNames: List<String> = names, mirror: Boolean = false,
             startMs: Int = 0, autoPlay: Boolean = true) {
        val ctx = context.applicationContext
        if (no !in 1..114) return
        names = suraNames
        releasePlayer()
        lastPosition = startMs
        sura = no; name = names.getOrElse(no - 1) { "" }; loading = true; error = false; playing = false
        wantPlay = autoPlay
        try {
            // الملف المحمَّل أولاً (يعمل دون إنترنت)، ثم البث
            val saved = Downloads.audioFile(ctx, reciter, no)
            val uri = if (!mirror && saved.length() > 0) Uri.fromFile(saved)
                else Uri.parse(audioUrl(ctx, reciter, no, mirror))
            val extractors = DefaultExtractorsFactory().setConstantBitrateSeekingEnabled(true)
            val player = ExoPlayer.Builder(ctx)
                .setMediaSourceFactory(DefaultMediaSourceFactory(ctx, extractors)).build()
            mp = player
            player.setAudioAttributes(attrs, true)   // يدير تركيز الصوت
            player.setHandleAudioBecomingNoisy(true)
            player.setWakeMode(C.WAKE_MODE_NETWORK)
            player.volume = volume
            // كل رد نداء يتجاهل مشغّلاً قديماً استُبدل
            player.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (mp !== player) return
                    when (playbackState) {
                        Player.STATE_BUFFERING -> loading = true
                        Player.STATE_READY -> { ready = true; loading = false; show(ctx) }
                        // لا تنتقل لسورة أخرى تلقائياً
                        Player.STATE_ENDED -> stop(ctx)
                        else -> Unit
                    }
                }
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (mp !== player) return
                    playing = isPlaying
                    show(ctx)
                }
                override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                    if (mp === player) wantPlay = playWhenReady
                }
                override fun onPlayerError(e: PlaybackException) {
                    if (mp !== player) return
                    // الموضع الفعلي، حتى لو لم تكن الشاشة مفتوحة لتحديثه
                    lastPosition = player.currentPosition.toInt()
                    if (!mirror) play(ctx, no, mirror = true, startMs = lastPosition, autoPlay = wantPlay)
                    else fail(ctx)
                }
            })
            player.setMediaItem(MediaItem.fromUri(uri), startMs.toLong())
            player.playWhenReady = autoPlay
            player.prepare()
        } catch (e: Exception) { fail(ctx) }
        show(ctx)
    }

    private fun fail(ctx: Context) {
        releasePlayer()
        loading = false; playing = false; wantPlay = false; error = true
        show(ctx)
    }

    fun toggle(context: Context) {
        if (sura == 0) return
        val p = mp
        if (error || p == null) play(context, sura, startMs = lastPosition)
        else if (p.playWhenReady) pause(context)
        else { wantPlay = true; p.play() }
    }

    fun pause(context: Context) {
        wantPlay = false
        mp?.pause()
    }

    fun seek(ms: Int) {
        if (ready) mp?.seekTo(ms.coerceIn(0, duration).toLong())
    }

    fun stop(context: Context) {
        val ctx = context.applicationContext
        releasePlayer()
        sura = 0; playing = false; loading = false; error = false; wantPlay = false
        // لا نستعمل stopService: إيقاف خدمة قبل startForeground يُسقط التطبيق. الخدمة توقف نفسها.
        if (serviceRequested) show(ctx)
    }

    private fun releasePlayer() {
        ready = false
        val old = mp
        mp = null
        old?.release()
    }

    /** خدمة أمامية لإبقاء التلاوة شغالة في الخلفية. */
    private fun show(ctx: Context) {
        try {
            ctx.startForegroundService(Intent(ctx, QuranService::class.java))
            serviceRequested = true
        } catch (e: Exception) { }
    }
}

class QuranService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    // فصل السماعة يوقف التلاوة مؤقتاً
    private val noisy = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = QuranPlayer.pause(context)
    }

    override fun onCreate() {
        super.onCreate()
        registerReceiver(noisy, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY))
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(noisy) }
        QuranPlayer.serviceRequested = false
        super.onDestroy()
    }

    override fun onTaskRemoved(rootIntent: Intent?) = QuranPlayer.stop(this)

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("quran", "تلاوة القرآن", NotificationManager.IMPORTANCE_LOW))
        fun action(a: String, id: Int) = PendingIntent.getService(this, id,
            Intent(this, QuranService::class.java).setAction(a), PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(this, "quran")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("سورة ${QuranPlayer.name}")
            .setContentText("${QuranPlayer.reciter.title} — ${QuranPlayer.reciter.riwaya}")
            .setContentIntent(PendingIntent.getActivity(this, 0,
                packageManager.getLaunchIntentForPackage(packageName), PendingIntent.FLAG_IMMUTABLE))
            .addAction(Notification.Action.Builder(null, "تشغيل/إيقاف مؤقت", action("toggle", 1)).build())
            .addAction(Notification.Action.Builder(null, "إغلاق", action("stop", 2)).build())
            .build()
        try {
            if (Build.VERSION.SDK_INT >= 29) startForeground(77, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            else startForeground(77, n)
        } catch (e: Exception) {
            QuranPlayer.serviceRequested = false   // يمنع حلقة إعادة تشغيل الخدمة
            QuranPlayer.stop(this)
            stopSelf()
            return START_NOT_STICKY
        }
        when (intent?.action) {
            "toggle" -> QuranPlayer.toggle(this)
            "stop" -> QuranPlayer.stop(this)
        }
        if (QuranPlayer.sura == 0) stopSelf(startId)
        return START_NOT_STICKY
    }
}
