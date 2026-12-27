package com.misbaha.app

import android.app.*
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
    private var mp: MediaPlayer? = null
    private var focus: AudioFocusRequest? = null
    private var names: List<String> = emptyList()
    private var ready = false

    private var pendingSeek = -1
    private var lastPosition = 0   // لاستئناف التلاوة من موضعها بعد انقطاع الشبكة

    val position: Int get() {
        if (!ready) return 0
        // أثناء التقديم قد يعيد المشغّل الموضع القديم، فنعتمد الهدف حتى يكتمل
        val p = if (pendingSeek >= 0) pendingSeek else mp?.currentPosition ?: 0
        lastPosition = p
        return p
    }
    val duration: Int get() = if (ready) mp?.duration ?: 0 else 0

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

    /** تغيير القارئ أثناء التلاوة يعيد السورة من أولها، لأن لكل تسجيل أزمنته. */
    fun select(context: Context, r: Reciter) {
        if (r == reciter) return
        reciter = r
        prefs(context).edit().putString("reciter", r.name).apply()
        if (sura != 0) play(context, sura)
    }

    fun play(context: Context, no: Int, suraNames: List<String> = names, mirror: Boolean = false, startMs: Int = 0) {
        val ctx = context.applicationContext
        if (no !in 1..114) return
        names = suraNames
        releasePlayer()
        lastPosition = startMs
        sura = no; name = names.getOrElse(no - 1) { "" }; loading = true; error = false; playing = false
        val audio = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (focus == null) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(attrs)
                .setOnAudioFocusChangeListener { if (it < 0) pause(ctx) }.build()
            audio.requestAudioFocus(req)
            focus = req
        }
        // الملف المحمَّل أولاً (يعمل دون إنترنت)، ثم البث
        val saved = Downloads.audioFile(ctx, reciter, no)
        val url = if (!mirror && saved.exists()) saved.path else audioUrl(ctx, reciter, no, mirror)
        mp = MediaPlayer().apply {
            setAudioAttributes(attrs)
            setWakeMode(ctx, PowerManager.PARTIAL_WAKE_LOCK)
            setOnPreparedListener {
                ready = true; loading = false
                if (startMs > 0) seek(startMs)
                it.setVolume(volume, volume)
                it.start(); playing = true; show(ctx)
            }
            setOnSeekCompleteListener { pendingSeek = -1 }
            // لا تنتقل لسورة أخرى تلقائياً؛ انتهت السورة الحالية، انتظر اختيار المستخدم.
            setOnCompletionListener { stop(ctx) }
            setOnErrorListener { _, _, _ ->
                if (!mirror) play(ctx, no, mirror = true, startMs = lastPosition)
                else { releasePlayer(); loading = false; playing = false; error = true }
                true
            }
            try { setDataSource(url); prepareAsync() } catch (e: Exception) { loading = false; error = true }
        }
        show(ctx)
    }

    fun toggle(context: Context) {
        val p = mp
        if (error || p == null) play(context, sura, startMs = lastPosition)
        else if (!ready) return
        else if (playing) pause(context)
        else { p.start(); playing = true; show(context) }
    }

    fun pause(context: Context) {
        if (ready && playing) { mp?.pause(); playing = false; show(context) }
    }

    fun seek(ms: Int) {
        if (!ready) return
        pendingSeek = ms.coerceIn(0, duration.coerceAtLeast(0))
        mp?.seekTo(pendingSeek.toLong(), MediaPlayer.SEEK_CLOSEST)
    }

    fun stop(context: Context) {
        val ctx = context.applicationContext
        releasePlayer()
        sura = 0; playing = false; loading = false; error = false
        focus?.let { (ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager).abandonAudioFocusRequest(it) }
        focus = null
        ctx.stopService(Intent(ctx, QuranService::class.java))
    }

    private fun releasePlayer() { ready = false; pendingSeek = -1; mp?.release(); mp = null }

    /** خدمة أمامية لإبقاء التلاوة شغالة في الخلفية. */
    private fun show(ctx: Context) {
        try { ctx.startForegroundService(Intent(ctx, QuranService::class.java)) } catch (e: Exception) { }
    }
}

class QuranService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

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
                Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
            .addAction(Notification.Action.Builder(null, "تشغيل/إيقاف مؤقت", action("toggle", 1)).build())
            .addAction(Notification.Action.Builder(null, "إغلاق", action("stop", 2)).build())
            .build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(77, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        else startForeground(77, n)
        when (intent?.action) {
            "toggle" -> QuranPlayer.toggle(this)
            "stop" -> QuranPlayer.stop(this)
        }
        if (QuranPlayer.sura == 0) stopSelf()
        return START_NOT_STICKY
    }
}
