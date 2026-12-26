package com.misbaha.app

import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** المفتاح الموحّد: لون الثيم (الذهبي) = مفعّل، رمادي = معطّل. */
@Composable
fun AppSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val c = AppTheme.colors
    val grey = lerp(c.card, Color.Gray, 0.6f)
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White, checkedTrackColor = c.accent, checkedBorderColor = c.accent,
            uncheckedThumbColor = Color.White, uncheckedTrackColor = grey, uncheckedBorderColor = grey
        )
    )
}
