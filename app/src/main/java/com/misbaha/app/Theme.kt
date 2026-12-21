package com.misbaha.app

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

/** مدير الثيم المركزي : كل ألوان التطبيق تُعرَّف هنا فقط. */
data class AppColors(
    val dark: Boolean,
    val background: Color, val card: Color, val cardAlt: Color, val soft: Color, val border: Color,
    val text: Color, val textMuted: Color,
    val accent: Color, val accentStrong: Color, val accentDeep: Color, val onAccent: Color,
    val heroStart: Color, val heroEnd: Color, val danger: Color
)

val LightPalette = AppColors(
    false,
    Color(0xFFECEBFF), Color(0xFFFFFFFF), Color(0xFFF7F6FF), Color(0xFFE0E1FF), Color(0xFFC9CAF8),
    Color(0xFF1F2430), Color(0xFF5A6072),
    Color(0xFF5155DB), Color(0xFF4044C9), Color(0xFF3437A8), Color(0xFFFFFFFF),
    Color(0xFF5B5FEF), Color(0xFF4044C9), Color(0xFFB3261E)
)

val DarkPalette = AppColors(
    true,
    Color(0xFF111022), Color(0xFF1C1B33), Color(0xFF242342), Color(0xFF302F58), Color(0xFF3F3E6B),
    Color(0xFFECEBFA), Color(0xFFB4B4CF),
    Color(0xFFA9ABFF), Color(0xFFC9CAFF), Color(0xFF8E90F5), Color(0xFF17163A),
    Color(0xFF4A4DBE), Color(0xFF34368C), Color(0xFFFFB4AB)
)

object AppTheme {
    /** حالة Compose : أي تغيير يعيد رسم كل ما يقرأها فوراً. */
    var colors by mutableStateOf(LightPalette)
}

private fun AppColors.scheme() =
    (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = accent, onPrimary = onAccent,
        primaryContainer = soft, onPrimaryContainer = text,
        secondary = accentStrong, onSecondary = onAccent,
        secondaryContainer = soft, onSecondaryContainer = text,
        tertiary = accentDeep, onTertiary = onAccent,
        background = background, onBackground = text,
        surface = background, onSurface = text,
        surfaceVariant = soft, onSurfaceVariant = textMuted,
        surfaceContainerLowest = card, surfaceContainerLow = card,
        surfaceContainer = card, surfaceContainerHigh = card,
        surfaceContainerHighest = cardAlt,
        outline = border, outlineVariant = border, error = danger
    )

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp), small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp), large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(26.dp)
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
    val colors = if (dark) DarkPalette else LightPalette
    AppTheme.colors = colors
    MaterialTheme(colorScheme = colors.scheme(), shapes = AppShapes, content = content)
}
