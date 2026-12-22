package com.misbaha.app

import android.graphics.drawable.ColorDrawable
import androidx.compose.ui.graphics.toArgb
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle

class MainActivity : ComponentActivity() {

    private val vm: MisbahaViewModel by viewModels()

    /** يحدّث لغة الإشعارات ويعيد جدولة الأذان بآخر المدينة والتصحيحات. */
    private fun syncAdhan() {
        runCatching { AdhanStore(this).arabic = vm.state.value.settings.lang == AppLang.AR }
        AdhanScheduler.reschedule(this)
    }

    override fun onStart() { super.onStart(); syncAdhan() }
    override fun onStop() { syncAdhan(); super.onStop() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val state by vm.state.collectAsStateWithLifecycle()
            val settings = state.settings
            val dark = when (settings.theme) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            // barres système transparentes, icônes adaptées au thème choisi dans l'application
            DisposableEffect(dark) {
                val style = if (dark) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                // خلفية النافذة تتبع الثيم المختار لتجنّب الوميض
                val bg = (if (dark) DarkPalette else LightPalette).background
                window.setBackgroundDrawable(ColorDrawable(bg.toArgb()))
                onDispose { }
            }

            DisposableEffect(settings.keepScreenOn) {
                if (settings.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                onDispose { window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
            }

            MisbahaTheme(dark = dark) {
                // langue de l'application (réglage) : arabe = droite à gauche, français = gauche à droite,
                // quelle que soit la langue du téléphone
                CompositionLocalProvider(
                    LocalLayoutDirection provides
                        if (settings.lang == AppLang.AR) LayoutDirection.Rtl else LayoutDirection.Ltr,
                    LocalArabicDigits provides settings.arabicDigits,
                    LocalAppLang provides settings.lang,
                    LocalUse24h provides settings.use24h
                ) {
                    MisbahaApp(vm = vm, onTap = { doTap() })
                }
            }
        }
    }

    override fun onStop() {
        vm.flush()
        super.onStop()
    }

    override fun onDestroy() {
        Feedback.release()
        super.onDestroy()
    }

    // Comptage avec les boutons de volume (réglage facultatif, uniquement sur l'écran du compteur).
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
            vm.tab.value == 1

    private fun doTap() {
        val completed = vm.tap()
        Feedback.play(window.decorView, vm.state.value.settings, completed)
    }
}
