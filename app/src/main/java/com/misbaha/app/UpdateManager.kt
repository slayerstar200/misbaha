package com.misbaha.app

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class Update(val code: Long, val name: String, val notes: String, val apkUrl: String, val shaUrl: String)

/** تحديث من GitHub Releases دون أي رمز دخول. اسم الملف المنشور: alridwan-<versionCode>.apk */
object UpdateManager {
    private const val LATEST = "https://api.github.com/repos/slayerstar200/misbaha/releases/latest"
    private const val DOWNLOADS = "https://github.com/slayerstar200/misbaha/releases/download/"
    private val APK = Regex("alridwan-(\\d+)\\.apk")

    // ملف ثابت في كل إصدار؛ تنزيله لا يخضع لحدّ طلبات GitHub API (سبب الخطأ 403)
    private const val MANIFEST = "https://github.com/slayerstar200/misbaha/releases/latest/download/latest.txt"
    private val VERSION = Regex("\\d+(\\.\\d+)*")

    /** السطر الأول versionCode، والثاني versionName، وما بعدهما ملاحظات الإصدار. */
    fun parseManifest(text: String): Update? {
        val lines = text.trim().lines()
        val code = lines.getOrNull(0)?.trim()?.toLongOrNull() ?: return null
        val name = lines.getOrNull(1)?.trim().orEmpty()
        if (!VERSION.matches(name)) return null
        val apk = "${DOWNLOADS}v$name/alridwan-$code.apk"
        return Update(code, name, lines.drop(2).joinToString("\n").trim(), apk, "$apk.sha256")
    }

    private fun fetch(url: String) = open(url).inputStream.bufferedReader().use { it.readText() }

    fun parse(json: String): Update? {
        val o = JSONObject(json)
        if (o.optBoolean("draft") || o.optBoolean("prerelease")) return null
        val assets = o.getJSONArray("assets")
        val urls = (0 until assets.length()).map { assets.getJSONObject(it) }
            .associate { it.getString("name") to it.getString("browser_download_url") }
        for ((name, url) in urls) {
            val code = APK.matchEntire(name)?.groupValues?.get(1)?.toLongOrNull() ?: continue
            val sha = urls["$name.sha256"] ?: continue
            if (!url.startsWith(DOWNLOADS) || !sha.startsWith(DOWNLOADS)) continue
            val notes = if (o.isNull("body")) "" else o.optString("body")
            return Update(code, o.optString("tag_name").removePrefix("v"), notes, url, sha)
        }
        return null
    }

    private fun open(url: String): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 30000
        c.setRequestProperty("User-Agent", "Alridwan-Android")
        val code = c.responseCode
        if (code != 200) {
            c.disconnect()
            throw IOException(when (code) {
                404 -> "لا يوجد إصدار منشور بعد"
                403, 429 -> "الخادم يرفض الطلب مؤقتاً، حاول بعد ساعة ($code)"
                else -> "تعذّر الاتصال بالخادم ($code)"
            })
        }
        return c
    }

    @Suppress("DEPRECATION")
    private fun codeOf(p: PackageInfo): Long = if (Build.VERSION.SDK_INT >= 28) p.longVersionCode else p.versionCode.toLong()

    @Suppress("DEPRECATION")
    fun installedCode(ctx: Context) = codeOf(ctx.packageManager.getPackageInfo(ctx.packageName, 0))

    /** null = أنت على أحدث إصدار. */
    suspend fun check(ctx: Context): Update? = withContext(Dispatchers.IO) {
        // الإصدارات القديمة بلا latest.txt، فنرجع عندها إلى الـ API
        val u = try { parseManifest(fetch(MANIFEST)) } catch (e: IOException) { null }
            ?: parse(fetch(LATEST)) ?: throw IOException("الإصدار المنشور لا يحتوي على ملف APK وبصمته")
        u.takeIf { it.code > installedCode(ctx) }
    }

    suspend fun download(ctx: Context, u: Update, progress: (Float) -> Unit): File = withContext(Dispatchers.IO) {
        val dir = File(ctx.cacheDir, "updates").apply { deleteRecursively(); mkdirs() }
        val file = File(dir, "alridwan-${u.code}.apk")
        val expected = open(u.shaUrl).inputStream.bufferedReader().use { it.readText() }
            .trim().substringBefore(' ').lowercase()
        val digest = MessageDigest.getInstance("SHA-256")
        val c = open(u.apkUrl)
        val total = c.contentLengthLong
        c.inputStream.use { input ->
            file.outputStream().use { out ->
                val buffer = ByteArray(65536)
                var done = 0L
                while (true) {
                    ensureActive()
                    val n = input.read(buffer)
                    if (n < 0) break
                    out.write(buffer, 0, n)
                    digest.update(buffer, 0, n)
                    done += n
                    if (total > 0) progress(done.toFloat() / total)
                }
            }
        }
        val actual = digest.digest().joinToString("") { "%02x".format(it) }
        val problem = when {
            actual != expected -> "الملف تالف: بصمة SHA-256 لا تطابق"
            else -> verify(ctx, file)
        }
        if (problem != null) {
            file.delete()
            throw IOException(problem)
        }
        file
    }

    @Suppress("DEPRECATION")
    private fun signers(p: PackageInfo): Set<String> {
        // على بعض الأجهزة (خاصة Android 9) تعود signingInfo فارغة لملف APK غير مثبّت
        val modern = if (Build.VERSION.SDK_INT >= 28) p.signingInfo?.apkContentsSigners else null
        return (modern ?: p.signatures)?.map { it.toCharsString() }?.toSet().orEmpty()
    }

    @Suppress("DEPRECATION")
    private fun verify(ctx: Context, file: File): String? {
        val pm = ctx.packageManager
        val flag = if (Build.VERSION.SDK_INT >= 28)
            PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_SIGNATURES
        else PackageManager.GET_SIGNATURES
        val new = pm.getPackageArchiveInfo(file.path, flag) ?: return "ملف APK غير صالح"
        val old = pm.getPackageInfo(ctx.packageName, flag)
        return when {
            new.packageName != ctx.packageName -> "الملف لتطبيق آخر"
            codeOf(new) <= codeOf(old) -> "الملف ليس أحدث من المثبّت"
            signers(new).isEmpty() || signers(new) != signers(old) -> "توقيع الملف لا يطابق توقيع التطبيق المثبّت"
            else -> null
        }
    }

    /** يفتح مثبّت Android؛ يعيد false إن لزم أولاً السماح بالتثبيت من هذا التطبيق. */
    fun install(ctx: Context, file: File): Boolean {
        if (!ctx.packageManager.canRequestPackageInstalls()) {
            ctx.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            return false
        }
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.updates", file)
        ctx.startActivity(
            Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        )
        return true
    }
}
