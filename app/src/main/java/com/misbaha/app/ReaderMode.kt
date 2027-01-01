package com.misbaha.app

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/** وضع القراءة بملء الشاشة: يخفي أشرطة النظام وشريط تنقل التطبيق. */
object ReaderMode {
    var fullScreen by mutableStateOf(false)
        private set

    private tailrec fun Context.activity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.activity()
        else -> null
    }

    @Composable
    fun Effect(active: Boolean) {
        val view = LocalView.current
        DisposableEffect(active, view) {
            val window = view.context.activity()?.window
            val bars = window?.let { WindowCompat.getInsetsController(it, view) }
            if (active) {
                fullScreen = true
                bars?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                bars?.hide(WindowInsetsCompat.Type.systemBars())
            }
            onDispose {
                if (active) {
                    fullScreen = false
                    bars?.show(WindowInsetsCompat.Type.systemBars())
                }
            }
        }
    }
}
