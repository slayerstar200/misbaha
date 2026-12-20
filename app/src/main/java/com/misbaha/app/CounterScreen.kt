package com.misbaha.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import java.time.LocalDate

@Composable
fun CounterScreen(state: AppState, vm: MisbahaViewModel, paceMs: Double?, onTap: () -> Unit) {
    var showPicker by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }

    val d = state.selected
    val sameGroup = state.dhikrs.filter { it.group == d.group }
    val position = sameGroup.indexOfFirst { it.id == d.id } + 1
    val todayCount = state.daily[LocalDate.now().toString()] ?: 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // ── بطاقة الذكر الحالي (تفتح قائمة الاختيار)
        DhikrCard(
            d = d,
            groupSize = sameGroup.size,
            position = position,
            paceMs = paceMs,
            onClick = { showPicker = true }
        )

        // ── العدّاد الدائري : كل الدائرة تعدّ بالضغط
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            val ringSize = minOf(maxWidth, maxHeight).coerceAtMost(340.dp)
            CounterRing(
                count = d.count,
                target = d.target,
                countText = num(d.count),
                subText = if (d.target > 0) "من " + num(d.target) else "بلا حدّ",
                ringSize = ringSize,
                onTap = onTap
            )
        }

        // ── بطاقات الإحصاءات : متناسقة الحجم والشكل
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatCard(Icons.Default.Refresh, "الجولات", num(d.rounds), Modifier.weight(1f))
            StatCard(Icons.Default.DateRange, "اليوم", num(todayCount), Modifier.weight(1f))
            StatCard(Icons.Default.Star, "الإجمالي", num(state.total), Modifier.weight(1f))
        }

        Spacer(Modifier.height(12.dp))

        // ── الأزرار
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PremiumButton(
                text = "تراجع",
                onClick = { vm.undo() },
                modifier = Modifier.weight(1f),
                icon = Icons.Default.ArrowBack
            )
            PremiumButton(
                text = "تصفير",
                onClick = { confirmReset = true },
                modifier = Modifier.weight(1f),
                icon = Icons.Default.Refresh,
                filled = true
            )
        }
    }

    if (showPicker) {
        DhikrPickerDialog(state = state, vm = vm, onDismiss = { showPicker = false })
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("تصفير العدّاد؟") },
            text = { Text("سيعود عدّ «" + d.text + "» إلى الصفر. سجلّ الإحصاءات لا يتأثّر.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.resetCurrent()
                    confirmReset = false
                }) { Text("تصفير") }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("إلغاء") }
            }
        )
    }
}
