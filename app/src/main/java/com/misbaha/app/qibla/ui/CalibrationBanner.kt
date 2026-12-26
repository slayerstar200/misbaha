package com.misbaha.app.qibla.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.misbaha.app.AppTheme
import androidx.compose.ui.unit.dp

@Composable
fun CalibrationBanner() {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(AppTheme.colors.warning.copy(alpha = 0.14f)).padding(14.dp)
    ) {
        Text("⚠ حرّك الهاتف على شكل 8 لمعايرة البوصلة", color = AppTheme.colors.warning)
    }
}
