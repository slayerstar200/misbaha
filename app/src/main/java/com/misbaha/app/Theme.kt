package com.misbaha.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF0B5D45),
    onPrimary = Color(0xFFF7F1DF),
    primaryContainer = Color(0xFFD5EBDD),
    onPrimaryContainer = Color(0xFF00261B),
    secondary = Color(0xFF8A6A1F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEBDFB0),
    onSecondaryContainer = Color(0xFF3A2C00),
    background = Color(0xFFFAF6EA),
    onBackground = Color(0xFF1B1D17),
    surface = Color(0xFFFAF6EA),
    onSurface = Color(0xFF1B1D17),
    surfaceVariant = Color(0xFFE9E4D3),
    onSurfaceVariant = Color(0xFF4A4A3F),
    surfaceContainer = Color(0xFFF0EBDA),
    outline = Color(0xFF8A8672)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFE3C16F),
    onPrimary = Color(0xFF3A2A00),
    primaryContainer = Color(0xFF0F5A44),
    onPrimaryContainer = Color(0xFFF7F1DF),
    secondary = Color(0xFFB8CFC2),
    onSecondary = Color(0xFF1F352A),
    secondaryContainer = Color(0xFF0F5A44),
    onSecondaryContainer = Color(0xFFF1D78A),
    background = Color(0xFF04150F),
    onBackground = Color(0xFFF3EEDC),
    surface = Color(0xFF04150F),
    onSurface = Color(0xFFF3EEDC),
    surfaceVariant = Color(0xFF1B3A30),
    onSurfaceVariant = Color(0xFFC8D2C7),
    surfaceContainer = Color(0xFF0A241C),
    outline = Color(0xFF7C9A8B)
)

/** Chiffres arabes-indiens (٠١٢…) ou latins, selon le réglage. */
val LocalArabicDigits = compositionLocalOf { true }

/** لغة الواجهة الحالية ونظام الساعة (يُحدَّثان فوراً من الإعدادات). */
val LocalAppLang = compositionLocalOf { AppLang.AR }
val LocalUse24h = compositionLocalOf { false }

/** يختار النص حسب لغة الواجهة : عربي أو فرنسي. */
@Composable
fun tr(ar: String, fr: String): String = if (LocalAppLang.current == AppLang.AR) ar else fr

@Composable
fun num(n: Long): String = Digits.format(n, LocalArabicDigits.current)

@Composable
fun num(n: Int): String = num(n.toLong())

@Composable
fun MisbahaTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        content = content
    )
}
