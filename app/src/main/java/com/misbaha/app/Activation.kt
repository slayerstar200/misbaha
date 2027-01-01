package com.misbaha.app

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.OffsetDateTime
import java.util.UUID

private const val ACTIVATE_URL =
    "https://kierggjeznrgbypijxvh.supabase.co/functions/v1/activate"

private class ActivationStore(private val context: Context) {
    private val prefs = context.getSharedPreferences("activation", Context.MODE_PRIVATE)

    val key: String? get() = prefs.getString("key", null)

    val deviceId: String
        get() = prefs.getString("device_id", null) ?: run {
            val id = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
                ?: UUID.randomUUID().toString()
            prefs.edit().putString("device_id", id).apply()
            id
        }

    /** يعمل بدون إنترنت؛ النص الفارغ يعني ترخيصاً دائماً. */
    fun isActive(): Boolean {
        val expires = prefs.getString("expires", null) ?: return false
        if (key == null) return false
        if (expires.isEmpty()) return true
        return runCatching { OffsetDateTime.parse(expires).toInstant().isAfter(Instant.now()) }
            .getOrDefault(false)
    }

    fun save(key: String, expires: String) =
        prefs.edit().putString("key", key).putString("expires", expires).apply()

    fun revoke() = prefs.edit().remove("expires").apply()
}

private suspend fun callActivate(key: String, device: String, recheck: Boolean): JSONObject =
    withContext(Dispatchers.IO) {
        val connection = URL(ACTIVATE_URL).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 15_000
            connection.readTimeout = 15_000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            val body = JSONObject()
                .put("license_key", key)
                .put("device_id", device)
                .put("recheck", recheck)
            connection.outputStream.use { it.write(body.toString().toByteArray()) }
            val code = connection.responseCode
            val stream = if (code < 400) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            runCatching { JSONObject(text) }.getOrElse { JSONObject().put("reason", "http_$code") }
        } finally {
            connection.disconnect()
        }
    }

private fun JSONObject.expiry(): String = if (isNull("expires_at")) "" else optString("expires_at")

private fun errorText(reason: String): String = when (reason) {
    "not_found" -> "المفتاح غير صحيح"
    "inactive" -> "المفتاح موقوف"
    "expired" -> "المفتاح منتهي"
    "device_limit" -> "بلغ المفتاح الحد الأقصى للأجهزة"
    else -> "خطأ من الخادم ($reason)"
}

@Composable
fun ActivationGate(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val store = remember { ActivationStore(context.applicationContext) }
    var active by remember { mutableStateOf(store.isActive()) }

    // بدون إنترنت يبقى التفعيل، ولا يُلغى إلا برفض صريح من الخادم
    LaunchedEffect(Unit) {
        val key = store.key
        if (active && key != null) {
            runCatching { callActivate(key, store.deviceId, recheck = true) }.onSuccess { res ->
                if (res.optBoolean("ok")) {
                    store.save(key, res.expiry())
                } else if (res.optString("reason") in listOf("not_found", "inactive", "expired", "device_limit")) {
                    store.revoke()
                    active = false
                }
            }
        }
    }

    if (active) {
        content()
        return
    }

    var input by remember { mutableStateOf(store.key.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun activate() {
        val key = input.trim().uppercase()
        if (key.isEmpty()) {
            error = "أدخل مفتاح التفعيل"
            return
        }
        busy = true
        error = null
        scope.launch {
            runCatching { callActivate(key, store.deviceId, recheck = false) }
                .onSuccess { res ->
                    if (res.optBoolean("ok")) {
                        store.save(key, res.expiry())
                        active = true
                    } else {
                        error = errorText(res.optString("reason"))
                    }
                }
                .onFailure { error = "تعذر الاتصال، تحقق من الإنترنت" }
            busy = false
        }
    }

    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("الرضوان", fontSize = 34.sp)
            Spacer(Modifier.height(8.dp))
            Text("أدخل مفتاح التفعيل للمتابعة", textAlign = TextAlign.Center)
            Spacer(Modifier.height(24.dp))
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text("مفتاح التفعيل") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            error?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(20.dp))
            Button(onClick = { activate() }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                Text(if (busy) "جارٍ التحقق..." else "تفعيل")
            }
        }
    }
}
