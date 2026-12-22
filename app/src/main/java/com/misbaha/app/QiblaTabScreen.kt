package com.misbaha.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.misbaha.app.qibla.ui.QiblaScreen

/** تبويب القبلة المستقل: البوصلة المصوّرة الحيّة وإعدادات الاهتزاز. */
@Composable
fun QiblaTabScreen() {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(tr("القبلة", "Qibla"), style = MaterialTheme.typography.headlineMedium)
        QiblaScreen()
    }
}
