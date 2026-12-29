package com.misbaha.app

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File

/** manual = زر التحقق؛ وإلا فحص صامت مرة كل يوم. */
@Composable
internal fun UpdateSection(manual: Boolean) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var update by remember { mutableStateOf<Update?>(null) }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var file by remember { mutableStateOf<File?>(null) }
    var job by remember { mutableStateOf<Job?>(null) }

    fun work(block: suspend () -> Unit) {
        busy = true
        message = ""
        job = scope.launch {
            try { block() }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { message = e.message ?: "تعذّر إتمام العملية" }
            finally { busy = false }
        }
    }

    if (manual) {
        Button(
            enabled = !busy,
            onClick = { work { update = UpdateManager.check(ctx); if (update == null) message = "لديك أحدث إصدار" } },
            colors = ButtonDefaults.buttonColors(containerColor = AppTheme.colors.accent, contentColor = AppTheme.colors.onAccent),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
        ) { Text(if (busy && update == null) "جارٍ التحقق…" else "التحقق من التحديثات") }
        if (update == null && message.isNotEmpty()) Text(message, color = MaterialTheme.colorScheme.onSurface)
    } else {
        LaunchedEffect(Unit) {
            val prefs = ctx.getSharedPreferences("updates", Context.MODE_PRIVATE)
            if (System.currentTimeMillis() - prefs.getLong("checked", 0) < 86_400_000L) return@LaunchedEffect
            try {
                update = UpdateManager.check(ctx)
                prefs.edit().putLong("checked", System.currentTimeMillis()).apply()
            } catch (e: CancellationException) { throw e } catch (e: Exception) { }
        }
    }

    val u = update ?: return
    fun close() { job?.cancel(); update = null; file = null; message = "" }
    AlertDialog(
        onDismissRequest = { if (!busy) close() },
        modifier = Modifier.border(BorderStroke(1.5.dp, AppTheme.colors.accent), RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        containerColor = AppTheme.colors.card, titleContentColor = AppTheme.colors.accent, textContentColor = AppTheme.colors.text,
        title = { Text("تحديث جديد ${u.name}") },
        text = {
            Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("الإصدار المثبّت: ${installedName(ctx)}  ←  الجديد: ${u.name}", color = AppTheme.colors.success)
                Text(u.notes.ifBlank { "تحسينات وإصلاحات." })
                if (busy) {
                    LinearProgressIndicator(progress = { progress }, color = AppTheme.colors.success, modifier = Modifier.fillMaxWidth())
                    Text("جارٍ التنزيل ${(progress * 100).toInt()}٪")
                }
                if (message.isNotEmpty()) Text(message, color = AppTheme.colors.accent)
            }
        },
        confirmButton = {
            Button(enabled = !busy,
                colors = ButtonDefaults.buttonColors(containerColor = AppTheme.colors.accent, contentColor = AppTheme.colors.onAccent), onClick = {
                val ready = file
                if (ready == null) work {
                    progress = 0f
                    file = UpdateManager.download(ctx, u) { progress = it }
                    message = "تم التحقق من الملف. اضغط «تثبيت»."
                } else try {
                    if (!UpdateManager.install(ctx, ready)) message = "اسمح بالتثبيت من هذا التطبيق ثم اضغط «تثبيت»."
                } catch (e: Exception) { message = "تعذّر فتح المثبّت" }
            }) { Text(if (file == null) "تنزيل" else "تثبيت") }
        },
        dismissButton = { TextButton(onClick = { close() }) { Text("لاحقاً", color = AppTheme.colors.accent) } }
    )
}

private fun installedName(ctx: Context): String =
    ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName.orEmpty()
