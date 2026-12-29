package com.misbaha.app

import androidx.compose.ui.graphics.Brush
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
    val heroStart: Color, val heroEnd: Color, val onHero: Color, val heroBorder: Color,
    /** العدّ التنازلي، ووقت الصلاة القادمة */
    val countdown: Color, val time: Color,
    val success: Color, val warning: Color, val danger: Color,
    val backgroundEnd: Color, val shadow: Color,
    /** طبقات «الأوراق» أسفل بطاقة الروزنامة */
    val stack: Color
) {
    val backgroundBrush get() = Brush.verticalGradient(listOf(background, backgroundEnd))
}

object AppTheme {
    /** حالة Compose : أي تغيير يعيد رسم كل ما يقرأها فوراً. */
    var design by mutableStateOf(DesignConfig())
    var colors by mutableStateOf(LightColors)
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
        surfaceDim = background, surfaceBright = cardAlt,
        outline = border, outlineVariant = border, error = danger,
        errorContainer = soft, onErrorContainer = danger,
        inverseSurface = text, inverseOnSurface = background, inversePrimary = soft,
        surfaceTint = accent, scrim = Color.Black
    )

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp), small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp), large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(26.dp)
)


/** لغة الواجهة الحالية ونظام الساعة (يُحدَّثان فوراً من الإعدادات). */
val LocalUse24h = compositionLocalOf { false }

@Composable
fun num(n: Long): String = Digits.format(n)

@Composable
fun num(n: Int): String = num(n.toLong())

@Composable
fun MisbahaTheme(dark: Boolean, content: @Composable () -> Unit) {
    val colors = buildPalette(dark)
    AppTheme.colors = colors
    MaterialTheme(colorScheme = colors.scheme(), shapes = AppShapes, typography = AppTypography, content = content)
}
