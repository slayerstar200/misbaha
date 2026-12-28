package com.misbaha.app

import android.app.*
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * [timings]: اسم ملف توقيت الآيات المضمَّن، أو null إن لم يوجد توقيت موثوق.
 * [ownAudio]: التوقيت محسوب على ملفات صوت أخرى للقارئ نفسه، فنشغّلها هي من <timings>_audio.json.
 */
enum class Reciter(
    val title: String, val folder: String, val riwaya: String,
    val timings: String?, val ownAudio: Boolean = false
) {
    KOUCHI("العيون الكوشي", "laayoun-kouchi", "ورش", "kouchi"),
    KAZABRI("عمر القزابري", "omar-kazabri", "ورش", "kazabri"),
    LHARRAZ("هشام الهراز", "hicham-lharraz", "ورش", null),
    FAQIH("محمد الفقيه", "muhammad-faqih", "حفص", "faqih", ownAudio = true),
    DOSARI("ياسر الدوسري", "yasser-dosari", "حفص", "dosari", ownAudio = true);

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
    private var mp: MediaPlayer? = null
    private var focus: AudioFocusRequest? = null
    private var names: List<String> = emptyList()
    private var ready = false

    private var pendingSeek = -1
    private var lastPosition = 0   // لاستئناف التلاوة من موضعها بعد انقطاع الشبكة

    val position: Int get() {
        val p = mp
        if (!ready || p == null) return 0
        // أثناء التقديم قد يعيد المشغّل الموضع القديم، فنعتمد الهدف حتى يكتمل
        val now = if (pendingSeek >= 0) pendingSeek else runCatching { p.currentPosition }.getOrDefault(lastPosition)
        lastPosition = now
        return now
    }
    val duration: Int get() = if (ready) runCatching { mp?.duration ?: 0 }.getOrDefault(0).coerceAtLeast(0) else 0

    private val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()

    private fun prefs(context: Context) = context.getSharedPreferences("quran", Context.MODE_PRIVATE)

    fun restore(context: Context) {
        val saved = prefs(context).getString("reciter", null)
        reciter = Reciter.values().firstOrNull { it.name == saved } ?: Reciter.KOUCHI
    }

    fun setLevel(v: Float) { volume = v.coerceIn(0f, 1f); mp?.setVolume(volume, volume) }

    /** رابط ملف السورة. رابط فارغ يعني خطأ: لا نبدّل التسجيل خفيةً. */
    fun audioUrl(context: Context, r: Reciter, no: Int, mirror: Boolean): String =
        if (r.ownAudio) runCatching {
            val list = context.assets.open("quran/${r.timings}_audio.json").bufferedReader().use { it.readText() }
            org.json.JSONArray(list).getString(no - 1)
        }.getOrDefault("")
        else "https://cdn.mp3quran.net/${if (mirror) "download/audio" else "audio"}/${r.folder}/r1/" +
            no.toString().padStart(3, '0') + ".mp3"

    /** تغيير القارئ أثناء التلاوة يعيد السورة من أولها، لأن لكل تسجيل أزمنته. المتوقفة لا تُشغَّل من نفسها. */
    fun select(context: Context, r: Reciter) {
        if (r == reciter) return
        val restart = sura != 0 && (wantPlay || error)
        reciter = r
        prefs(context).edit().putString("reciter", r.name).apply()
        if (restart) play(context, sura) else if (sura != 0) stop(context)
    }

    /** التبديل بين مصحفي ورش وحفص: لكل مصحف آخر قارئ اختاره المستخدم. */
    fun selectRiwaya(context: Context, riwaya: String) {
        if (riwaya == reciter.riwaya) return
        val p = prefs(context)
        p.edit().putString("reciter_${reciter.riwaya}", reciter.name).apply()
        val saved = p.getString("reciter_$riwaya", null)
        select(context, Reciter.values().firstOrNull { it.name == saved && it.riwaya == riwaya }
            ?: Reciter.values().first { it.riwaya == riwaya })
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
        if (autoPlay) requestFocus(ctx)
        try {
            // الملف المحمَّل أولاً (يعمل دون إنترنت)، ثم البث
            val saved = Downloads.audioFile(ctx, reciter, no)
            val url = if (!mirror && saved.length() > 0) saved.path else audioUrl(ctx, reciter, no, mirror)
            require(url.isNotEmpty())
            val player = MediaPlayer()
            mp = player
            player.setAudioAttributes(attrs)
            player.setWakeMode(ctx, PowerManager.PARTIAL_WAKE_LOCK)
            // كل رد نداء يتجاهل مشغّلاً قديماً استُبدل
            player.setOnPreparedListener {
                if (mp === it) try {
                    ready = true; loading = false
                    it.setVolume(volume, volume)
                    if (startMs > 0) seek(startMs)
                    if (wantPlay) { it.start(); playing = true }
                    show(ctx)
                } catch (e: Exception) { fail(ctx) }
            }
            player.setOnSeekCompleteListener { if (mp === it) pendingSeek = -1 }
            // لا تنتقل لسورة أخرى تلقائياً؛ انتهت السورة الحالية، انتظر اختيار المستخدم.
            player.setOnCompletionListener { if (mp === it) stop(ctx) }
            player.setOnErrorListener { failed, _, _ ->
                if (mp === failed) {
                    if (!mirror) play(ctx, no, mirror = true, startMs = lastPosition, autoPlay = wantPlay)
                    else fail(ctx)
                }
                true
            }
            player.setDataSource(url)
            player.prepareAsync()
        } catch (e: Exception) { fail(ctx) }
        show(ctx)
    }

    private fun fail(ctx: Context) {
        releasePlayer()
        loading = false; playing = false; wantPlay = false; error = true
        show(ctx)
    }

    private fun requestFocus(ctx: Context) {
        val audio = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val req = focus ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(attrs)
            .setOnAudioFocusChangeListener { if (it < 0) pause(ctx) }.build().also { focus = it }
        audio.requestAudioFocus(req)
    }

    fun toggle(context: Context) {
        if (sura == 0) return
        val p = mp
        if (error || p == null) play(context, sura, startMs = lastPosition)
        else if (!ready) wantPlay = !wantPlay
        else if (playing) pause(context)
        else {
            requestFocus(context.applicationContext)
            try { p.start(); playing = true; wantPlay = true; show(context.applicationContext) }
            catch (e: IllegalStateException) { play(context, sura, startMs = lastPosition) }
        }
    }

    fun pause(context: Context) {
        wantPlay = false
        if (ready && playing) {
            runCatching { mp?.pause() }
            playing = false
            show(context.applicationContext)
        }
    }

    fun seek(ms: Int) {
        if (!ready) return
        pendingSeek = ms.coerceIn(0, duration)
        runCatching { mp?.seekTo(pendingSeek.toLong(), MediaPlayer.SEEK_CLOSEST) }.onFailure { pendingSeek = -1 }
    }

    fun stop(context: Context) {
        val ctx = context.applicationContext
        releasePlayer()
        sura = 0; playing = false; loading = false; error = false; wantPlay = false
        focus?.let { (ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager).abandonAudioFocusRequest(it) }
        focus = null
        // لا نستعمل stopService: إيقاف خدمة قبل startForeground يُسقط التطبيق. الخدمة توقف نفسها.
        if (serviceRequested) show(ctx)
    }

    private fun releasePlayer() {
        ready = false; pendingSeek = -1
        val old = mp
        mp = null
        runCatching { old?.release() }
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
