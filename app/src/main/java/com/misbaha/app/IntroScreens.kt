package com.misbaha.app

import android.Manifest
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private const val ART_W = 941f
private const val ART_H = 1672f

@Composable
fun IntroGate(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val flags = remember { context.getSharedPreferences("intro_flags", Context.MODE_PRIVATE) }
    // 0 = البدء، 1 = الموقع، 2 = التطبيق
    var step by rememberSaveable { mutableIntStateOf(0) }
    when (step) {
        0 -> {
            SplashArt()
            LaunchedEffect(Unit) {
                delay(1600)
                // من سبق له اختيار مدينة لا تظهر له شاشة الموقع
                val needed = PrayerPrefs(context).cityId == null && !flags.getBoolean("location_seen", false)
                step = if (needed) 1 else 2
            }
        }
        1 -> LocationArt {
            flags.edit().putBoolean("location_seen", true).apply()
            step = 2
        }
        else -> content()
    }
}

/** الصورة كاملة بنسبتها على كل المقاسات (دون قص)؛ unit = بكسل واحد من الصورة الأصلية. */
@Composable
private fun Art(res: Int, description: String, overlay: @Composable BoxScope.(unit: Dp) -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            Modifier.fillMaxSize().background(if (AppTheme.colors.dark) Color.Black else Color(0xFF06251C)).systemBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            val unit = minOf(maxWidth / ART_W, maxHeight / ART_H)
            Box(Modifier.size(unit * ART_W, unit * ART_H)) {
                Image(painterResource(res), description, Modifier.fillMaxSize())
                overlay(unit)
            }
        }
    }
}

@Composable
private fun SplashArt() = Art(R.drawable.intro_splash, "الرضوان، جار التحميل") { unit ->
    // مؤشر متحرك فوق الحلقة المرسومة
    CircularProgressIndicator(
        modifier = Modifier.offset(x = unit * 423, y = unit * 1408).size(unit * 96),
        color = Color(0xFFFFE08A), strokeWidth = unit * 8
    )
}

@Composable
private fun LocationArt(onDone: () -> Unit) {
    val context = LocalContext.current
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    BackHandler { onDone() }
    // نتيجة الموقع المتأخرة بعد «تخطّي» تُهمل
    var alive by remember { mutableStateOf(true) }
    DisposableEffect(Unit) { onDispose { alive = false } }

    fun locate() {
        if (!PrayerLocator.isLocationEnabled(context)) {
            error = "خدمة الموقع مغلقة. فعّلها ثم أعد المحاولة."
            return
        }
        busy = true
        error = ""
        PrayerLocator.fetch(context) { loc ->
            if (!alive) return@fetch
            busy = false
            if (loc == null || !PrayerPlace.isValid(loc.latitude, loc.longitude)) {
                error = "تعذّر تحديد موقعك. أعد المحاولة أو اختر مدينتك لاحقاً."
            } else {
                val place = PrayerPlace.label(loc.latitude, loc.longitude)
                val city = PrayerLocator.toCity(loc, place.ar)
                PrayerPrefs(context).saveCity(city)
                AdhanScheduler.reschedule(context)
                onDone()
            }
        }
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (PrayerLocator.hasPermission(context)) locate()
        else error = "تم رفض إذن الموقع. يمكنك اختيار مدينتك لاحقاً."
    }

    Art(R.drawable.intro_location, "تعيين الموقع للحصول على أوقات الصلاة بدقة") { unit ->
        // منطقة لمس شفافة فوق زر «تحديد موقعي الحالي»
        Box(
            Modifier.offset(x = unit * 95, y = unit * 1362).size(unit * 755, unit * 112)
                .clickable(enabled = !busy, role = Role.Button) {
                    if (PrayerLocator.hasPermission(context)) locate()
                    else launcher.launch(arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ))
                }
                .semantics { contentDescription = "تحديد موقعي الحالي" }
        )
        if (busy) CircularProgressIndicator(
            Modifier.align(Alignment.Center), color = Color(0xFFFFE08A)
        )
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (error.isNotEmpty()) Text(
                error, color = Color.White, textAlign = TextAlign.Center,
                modifier = Modifier.background(Color(0xE606251C)).padding(8.dp)
            )
            TextButton(onClick = onDone) { Text("تخطّي", color = Color(0xFFFFE08A)) }
        }
    }
}
