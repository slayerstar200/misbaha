package com.misbaha.app

import android.app.UiModeManager
import android.graphics.drawable.ColorDrawable
import android.os.Build
import androidx.compose.ui.graphics.toArgb
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle

class MainActivity : ComponentActivity() {

    private val vm: MisbahaViewModel by viewModels()

    /** يعيد جدولة الأذان بآخر المدينة والتصحيحات. */
    private fun syncAdhan() {
        AdhanScheduler.reschedule(this)
    }

    override fun onStart() { super.onStart(); FloatingMisbaha.hide(this); HabousPrayerTimesService.load(this); HabousPrayerTimesService.schedule(this); HabousPrayerTimesService.refresh(this); HespressData.refresh(this); syncAdhan() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // طلب إذن الإشعارات مرة واحدة (Android 13+)؛ الرفض لا يعطّل التطبيق
        val flags = getSharedPreferences("permission_flags", MODE_PRIVATE)
        if (savedInstanceState == null && needsNotifRequest(this) && !flags.getBoolean("notif_asked", false)) {
            flags.edit().putBoolean("notif_asked", true).apply()
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1001)
        }
        FloatingMisbaha.onTap = { view ->
            count(view)
            vm.flush()
            Digits.format(vm.state.value.selected.count.toLong())
        }
        AppTheme.design = DesignStore(this).load()
        // قبل أول إطار: ألوان النافذة من الاختيار المحفوظ لتفادي الوميض
        applyWindowTheme(vm.state.value.settings.theme == ThemeMode.DARK)
        setContent {
            val state by vm.state.collectAsStateWithLifecycle()
            val settings = state.settings
            val dark = settings.theme == ThemeMode.DARK

            // أيقونات شريطي النظام وخلفية النافذة تتبع الثيم المختار
            DisposableEffect(dark) {
                applyWindowTheme(dark)
                onDispose { }
            }

            DisposableEffect(settings.keepScreenOn) {
                if (settings.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                onDispose { window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
            }

            MisbahaTheme(dark = dark) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    LocalUse24h provides settings.use24h
                ) {
                    // شاشة البدء ثم تعيين الموقع (أول مرة)، وبعدها التطبيق كما هو
                    IntroGate {
                        ActivationGate {
                            MisbahaApp(vm = vm, onTap = { doTap() })
                        }
                        UpdateSection(manual = false)
                    }
                }
            }
        }
    }

    private fun applyWindowTheme(dark: Boolean) {
        val colors = buildPalette(dark)
        AppTheme.colors = colors
        val style = if (dark) SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        else SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        val navStyle = if (dark) SystemBarStyle.dark(AndroidColor.BLACK) else style
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = navStyle)
        window.setBackgroundDrawable(ColorDrawable(colors.background.toArgb()))
        // Android 12+: يحفظ النظام الاختيار فتظهر شاشة البدء بنفس الثيم عند الفتح القادم
        if (Build.VERSION.SDK_INT >= 31) {
            getSystemService(UiModeManager::class.java).setApplicationNightMode(
                if (dark) UiModeManager.MODE_NIGHT_YES else UiModeManager.MODE_NIGHT_NO
            )
        }
    }

    override fun onStop() {
        vm.flush()
        syncAdhan()
        super.onStop()
    }

    override fun onDestroy() {
        Feedback.release()
        super.onDestroy()
    }

    // Comptage avec les boutons de volume (réglage facultatif, uniquement sur l'écran du compteur).
    /** ضغطة خفض الصوت التي أوقفت الأذان: نستهلكها كاملة حتى رفع الإصبع. */
    private var adhanKeyHeld = false

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                adhanKeyHeld = AdhanService.playing
                if (adhanKeyHeld) AdhanService.stop(this)
            }
            if (adhanKeyHeld) {
                if (event.action == KeyEvent.ACTION_UP) adhanKeyHeld = false
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (isCountingKey(keyCode)) {
            if (event?.repeatCount == 0) doTap()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (isCountingKey(keyCode)) return true
        return super.onKeyUp(keyCode, event)
    }

    private fun isCountingKey(keyCode: Int): Boolean =
        (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) &&
            vm.state.value.settings.volumeKeys &&
            vm.tab.value == AppTab.COUNTER

    private fun doTap() = count(window.decorView)

    private fun count(view: View) {
        val id = vm.state.value.selectedId
        val completed = vm.tap()
        val state = vm.state.value
        Feedback.play(view, state.settings, completed)
        val d = state.dhikrs.firstOrNull { it.id == id } ?: return
        val sum = d.rounds.toLong() * d.target + d.count
        if (state.settings.vibrate100 && sum > 0 && sum % 100 == 0L) Feedback.hundred(view.context)
    }
}
