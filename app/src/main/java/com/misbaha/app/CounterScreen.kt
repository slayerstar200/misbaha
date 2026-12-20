package com.misbaha.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

@Composable
fun CounterScreen(state: AppState, vm: MisbahaViewModel, onTap: () -> Unit) {
    var showPicker by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }

    val d = state.selected
    val scroll = rememberScrollState()
    LaunchedEffect(d.id) { scroll.scrollTo(0) }
    val sameGroup = state.dhikrs.filter { it.group == d.group }
    val position = sameGroup.indexOfFirst { it.id == d.id } + 1
    val todayCount = state.daily[LocalDate.now().toString()] ?: 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // ── الذكر الحالي (يفتح قائمة الاختيار)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.primaryContainer)
                .clickable(onClickLabel = "تغيير الذكر", role = Role.Button) { showPicker = true }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (Groups.isAzkar(d.group) && position > 0) {
                Text(
                    text = Groups.title(d.group) + " · " + num(position) + " / " + num(sameGroup.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Box(
                modifier = Modifier
                    .heightIn(max = 170.dp)
                    .verticalScroll(scroll)
            ) {
                Text(
                    text = d.text,
                    style = if (d.text.length > 60) {
                        MaterialTheme.typography.titleMedium
                    } else {
                        MaterialTheme.typography.headlineSmall
                    },
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    textAlign = TextAlign.Center
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "تغيير الذكر",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Icon(
                    Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        // ── الدائرة الكبيرة : كل المساحة تعدّ بالضغط
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val ringSize = minOf(maxWidth, maxHeight).coerceAtMost(340.dp)
            val track = MaterialTheme.colorScheme.primaryContainer
            val ring = MaterialTheme.colorScheme.primary
            val progress = if (d.target > 0) d.count.toFloat() / d.target else 0f
            val animated by animateFloatAsState(targetValue = progress, label = "ring")

            Box(
                modifier = Modifier
                    .size(ringSize)
                    .clip(CircleShape)
                    .clickable(onClickLabel = "زيادة العدّ", role = Role.Button) { onTap() },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp)) {
                    val stroke = 16.dp.toPx()
                    val inset = stroke / 2f
                    val arc = Size(size.width - stroke, size.height - stroke)
                    drawArc(
                        color = track,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arc,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    if (animated > 0f) {
                        drawArc(
                            color = ring,
                            startAngle = -90f,
                            sweepAngle = 360f * animated.coerceAtMost(1f),
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arc,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val big = when {
                        d.count >= 100_000 -> 44.sp
                        d.count >= 10_000 -> 56.sp
                        d.count >= 1_000 -> 72.sp
                        else -> 88.sp
                    }
                    Text(
                        text = num(d.count),
                        fontSize = big,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (d.target > 0) "من " + num(d.target) else "بلا حدّ",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // ── ملخّص
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Mini("الجولات", num(d.rounds))
            Mini("اليوم", num(todayCount))
            Mini("الإجمالي", num(state.total))
        }

        // ── أزرار
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(onClick = { vm.undo() }, modifier = Modifier.weight(1f)) {
                Text("تراجع")
            }
            Button(onClick = { confirmReset = true }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("تصفير")
            }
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

@Composable
private fun Mini(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
