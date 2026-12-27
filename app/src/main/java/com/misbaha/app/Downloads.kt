package com.misbaha.app

import android.content.Context
import androidx.compose.runtime.mutableStateMapOf
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

enum class DownloadState { NONE, RUNNING, PAUSED, DONE, FAILED }
data class DownloadStatus(val state: DownloadState, val done: Long = 0, val total: Long = 0, val message: String = "") {
    val fraction: Float get() = if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else 0f
}

/**
 * تنزيل عند الطلب فقط. يُحفظ في مساحة التطبيق الخاصة، ولا يُعتمد الملف إلا بعد التحقق منه.
 * يعمل ما دامت عملية التطبيق حيّة؛ وإن أُغلقت يُستكمل من حيث توقف.
 */
object Downloads {
    private const val COMMIT = "6b46e1a603c1c3dda6684a17279a196b6f79d374"   // v1.4.0
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = ConcurrentHashMap<String, Job>()
    val status = mutableStateMapOf<String, DownloadStatus>()

    // ───── المسارات ─────
    fun key(t: Tafsir) = "t:${t.id}"
    fun key(r: Reciter, sura: Int) = "a:${r.name}:$sura"
    private fun dir(ctx: Context, t: Tafsir) = File(ctx.filesDir, "tafsir/${t.id}")
    fun audioFile(ctx: Context, r: Reciter, sura: Int) = File(ctx.filesDir, "audio/${r.name}/$sura.mp3")
    private fun part(f: File) = File(f.path + ".part")

    // ───── التفاسير ─────
    private var manifest: JSONObject? = null
    @Synchronized private fun files(ctx: Context, t: Tafsir): List<Pair<Long, String>> {
        val root = manifest ?: JSONObject(ctx.assets.open("tafsir_manifest.json").bufferedReader().use { it.readText() })
            .also { manifest = it }
        val a = root.getJSONArray(t.id)
        return (0 until a.length()).map { a.getJSONArray(it).getLong(0) to a.getJSONArray(it).getString(1) }
    }

    fun size(ctx: Context, t: Tafsir): Long = files(ctx, t).sumOf { it.first }

    private fun present(ctx: Context, t: Tafsir): Long = files(ctx, t).withIndex().sumOf { (i, f) ->
        if (File(dir(ctx, t), "${i + 1}.json").length() == f.first) f.first else 0L
    }

    fun refresh(ctx: Context, t: Tafsir) {
        val k = key(t)
        if (jobs[k]?.isActive == true || status[k]?.state == DownloadState.FAILED) return
        val done = present(ctx, t)
        val total = size(ctx, t)
        status[k] = DownloadStatus(
            when { done == total -> DownloadState.DONE; done > 0 -> DownloadState.PAUSED; else -> DownloadState.NONE }, done, total)
    }

    /** نص تفسير آيات السورة، أو null إن لم تُنزَّل السورة. */
    private var cached: Pair<String, List<String>>? = null
    @Synchronized fun tafsirSura(ctx: Context, t: Tafsir, sura: Int): List<String>? {
        val id = "${t.id}/$sura"
        cached?.let { if (it.first == id) return it.second }
        val f = File(dir(ctx, t), "$sura.json")
        if (f.length() != files(ctx, t)[sura - 1].first) return null
        return runCatching {
            val a = JSONArray(f.readText())
            val byAyah = (0 until a.length()).map { a.getJSONObject(it) }.associate { it.getInt("ayah") to it.getString("text") }
            List(byAyah.keys.maxOrNull() ?: 0) { byAyah[it + 1].orEmpty() }
        }.getOrNull()?.also { cached = id to it }
    }

    fun download(ctx: Context, t: Tafsir) {
        val app = ctx.applicationContext
        start(key(t)) { k ->
            val list = files(app, t)
            val total = list.sumOf { it.first }
            var done = present(app, t)
            val folder = dir(app, t).apply { mkdirs() }
            if (folder.usableSpace < total - done + 5_000_000) throw IOException("لا توجد مساحة كافية")
            status[k] = DownloadStatus(DownloadState.RUNNING, done, total)
            list.forEachIndexed { i, (bytes, sha) ->
                val target = File(folder, "${i + 1}.json")
                if (target.length() == bytes) return@forEachIndexed   // نُزّل وتُحقق منه سابقاً
                val path = "tafsir/${t.slug}/${i + 1}.json"
                val data = firstValid(
                    "https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@$COMMIT/$path",
                    "https://raw.githubusercontent.com/spa5k/tafsir_api/$COMMIT/$path"
                ) { it.size.toLong() == bytes && gitBlobSha1(it) == sha }
                val tmp = part(target)
                tmp.writeBytes(data)
                target.delete()
                if (!tmp.renameTo(target)) throw IOException("تعذّر حفظ الملف")
                done += bytes
                ensureActive()
                status[k] = DownloadStatus(DownloadState.RUNNING, done, total)
            }
            status[k] = DownloadStatus(DownloadState.DONE, total, total)
        }
    }

    private fun CoroutineScope.firstValid(vararg urls: String, valid: (ByteArray) -> Boolean): ByteArray {
        var last = IOException("تعذّر التنزيل")
        for (url in urls) {
            ensureActive()
            try {
                val c = open(url)
                try {
                    if (c.responseCode != 200) throw IOException("خطأ الخادم ${c.responseCode}")
                    val data = c.inputStream.use { it.readBytes() }
                    if (valid(data)) return data
                    last = IOException("الملف المنزَّل لا يطابق البصمة")
                } finally { c.disconnect() }
            } catch (e: IOException) { last = IOException("تحقق من الاتصال بالإنترنت") }
        }
        throw last
    }

    // ───── التلاوة ─────
    private class ServerError(message: String) : IOException(message)

    private val sizes = ConcurrentHashMap<String, Long>()

    fun refresh(ctx: Context, r: Reciter, sura: Int) {
        val k = key(r, sura)
        if (jobs[k]?.isActive == true || status[k]?.state == DownloadState.FAILED) return
        val f = audioFile(ctx, r, sura)
        status[k] = when {
            f.exists() -> DownloadStatus(DownloadState.DONE, f.length(), f.length())
            part(f).exists() -> DownloadStatus(DownloadState.PAUSED, part(f).length(), sizes[k] ?: 0)
            else -> DownloadStatus(DownloadState.NONE, 0, sizes[k] ?: 0)
        }
    }

    /** حجم الملف من الخادم قبل التنزيل، أو 0 إن تعذّر. */
    suspend fun remoteSize(ctx: Context, r: Reciter, sura: Int): Long = withContext(Dispatchers.IO) {
        val k = key(r, sura)
        sizes[k] ?: runCatching {
            val c = open(QuranPlayer.audioUrl(ctx, r, sura, false))
            try {
                c.requestMethod = "HEAD"
                c.setRequestProperty("Accept-Encoding", "identity")
                if (c.responseCode == 200) c.contentLengthLong.coerceAtLeast(0) else 0L
            } finally { c.disconnect() }
        }.getOrDefault(0L).also { if (it > 0) sizes[k] = it }
    }

    fun download(ctx: Context, r: Reciter, sura: Int) {
        val app = ctx.applicationContext
        start(key(r, sura)) { k ->
            val target = audioFile(app, r, sura)
            if (target.exists()) { status[k] = DownloadStatus(DownloadState.DONE, target.length(), target.length()); return@start }
            target.parentFile?.mkdirs()
            val tmp = part(target)
            status[k] = DownloadStatus(DownloadState.RUNNING, tmp.length(), sizes[k] ?: 0)
            try {
                audio(k, QuranPlayer.audioUrl(app, r, sura, false), tmp)
            } catch (e: ServerError) {   // انقطاع الشبكة يُبقي الجزء المنزَّل للاستكمال
                if (r.ownAudio) throw e
                tmp.delete()   // ملف الرابط البديل قد يختلف، فلا نصله بما سبق
                audio(k, QuranPlayer.audioUrl(app, r, sura, true), tmp)
            }
            if (!tmp.renameTo(target)) throw IOException("تعذّر حفظ الملف")
            status[k] = DownloadStatus(DownloadState.DONE, target.length(), target.length())
        }
    }

    private fun CoroutineScope.audio(k: String, url: String, tmp: File) {
        val have = tmp.length()
        val c = open(url)
        try {
            c.setRequestProperty("Accept-Encoding", "identity")
            if (have > 0) c.setRequestProperty("Range", "bytes=$have-")
            val code = c.responseCode
            if (code == 416) { tmp.delete(); throw IOException("أعد المحاولة") }
            if (code != 200 && code != 206) throw ServerError("خطأ الخادم $code")
            val resume = code == 206
            val length = c.contentLengthLong
            val total = if (resume) c.getHeaderField("Content-Range")?.substringAfterLast('/')?.toLongOrNull() ?: 0L else length
            if (total <= 0) throw ServerError("حجم الملف غير معروف")
            var done = if (resume) have else 0L
            if (tmp.parentFile!!.usableSpace < total - done + 5_000_000) throw IOException("لا توجد مساحة كافية")
            var shown = done
            c.inputStream.use { input ->
                FileOutputStream(tmp, resume).use { out ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        ensureActive()
                        val n = input.read(buffer)
                        if (n < 0) break
                        out.write(buffer, 0, n)
                        done += n
                        if (done - shown > total / 200) { shown = done; status[k] = DownloadStatus(DownloadState.RUNNING, done, total) }
                    }
                }
            }
            if (tmp.length() != total) throw IOException("انقطع التنزيل، اضغط للاستكمال")
            val head = ByteArray(3)
            RandomAccessFile(tmp, "r").use { it.readFully(head) }
            if (!looksLikeMp3(head)) { tmp.delete(); throw ServerError("الملف ليس صوتاً صالحاً") }
        } finally { c.disconnect() }
    }

    // ───── مشترك ─────
    private fun open(url: String) = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15_000
        readTimeout = 30_000
        instanceFollowRedirects = true
    }

    private fun start(k: String, work: suspend CoroutineScope.(String) -> Unit) {
        val old = jobs[k]
        if (old?.isActive == true) return
        status[k] = DownloadStatus(DownloadState.RUNNING, status[k]?.done ?: 0, status[k]?.total ?: 0)
        jobs[k] = scope.launch {
            old?.join()
            try { work(k) }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                ensureActive()   // إيقاف المستخدم ليس فشلاً
                val s = status[k]
                status[k] = DownloadStatus(DownloadState.FAILED, s?.done ?: 0, s?.total ?: 0, e.message ?: "فشل التنزيل")
            }
        }
    }

    fun pause(k: String) {
        jobs[k]?.cancel()
        status[k]?.let { status[k] = it.copy(state = DownloadState.PAUSED) }
    }

    private fun delete(k: String, remove: () -> Unit) {
        val job = jobs[k]
        job?.cancel()
        scope.launch {
            job?.join()
            remove()
            status[k] = DownloadStatus(DownloadState.NONE, 0, status[k]?.total ?: 0)
        }
    }

    fun delete(ctx: Context, t: Tafsir) {
        delete(key(t)) { dir(ctx, t).deleteRecursively(); synchronized(this) { cached = null } }
    }

    fun delete(ctx: Context, r: Reciter, sura: Int) {
        delete(key(r, sura)) { audioFile(ctx, r, sura).let { it.delete(); part(it).delete() } }
    }
}
