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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.misbaha.app.tr

@Composable
fun CalibrationBanner() {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFFF9800).copy(alpha = 0.18f)).padding(14.dp)
    ) {
        Text(tr("⚠ حرّك الهاتف على شكل 8 لمعايرة البوصلة", "⚠ Faites un 8 avec le téléphone pour calibrer"), color = Color(0xFFE65100))
    }
}
