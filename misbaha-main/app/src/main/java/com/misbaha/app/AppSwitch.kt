package com.misbaha.app

import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.lerp

/** المفتاح الموحّد: لون الثيم = مفعّل، رمادي = معطّل. */
@Composable
fun AppSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val c = AppTheme.colors
    val off = lerp(c.card, c.textMuted, 0.6f)
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = c.onAccent, checkedTrackColor = c.accent, checkedBorderColor = c.accent,
            uncheckedThumbColor = c.card, uncheckedTrackColor = off, uncheckedBorderColor = off
        )
    )
}
