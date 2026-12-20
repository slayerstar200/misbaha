package com.misbaha.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

@Composable
fun DhikrPickerDialog(state: AppState, vm: MisbahaViewModel, onDismiss: () -> Unit) {
    var editing by remember { mutableStateOf<Dhikr?>(null) }
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Dhikr?>(null) }
    var group by remember { mutableStateOf(state.selected.group) }
    val shown = state.dhikrs.filter { it.group == group }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, Premium.Gold.copy(alpha = 0.6f))
        ) {
            Column(Modifier.padding(vertical = 16.dp)) {
                Text(
                    text = "اختر الذكر",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(Groups.all, key = { it.id }) { g ->
                        GroupChip(g.title, g.id == group) { group = g.id }
                    }
                }
                LazyColumn(Modifier.heightIn(max = 380.dp)) {
                    items(shown, key = { it.id }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    vm.select(item.id)
                                    onDismiss()
                                }
                                .padding(start = 24.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = item.text,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val goal = if (item.target > 0) num(item.target) else "∞"
                                Text(
                                    text = num(item.count) + " / " + goal,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (item.id == state.selectedId) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = "المحدّد",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = { editing = item }) {
                                Icon(Icons.Default.Edit, contentDescription = "تعديل")
                            }
                            if (item.custom) {
                                IconButton(onClick = { deleting = item }) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف")
                                }
                            }
                        }
                    }
                }
                TextButton(
                    onClick = { adding = true },
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("ذكر جديد")
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(horizontal = 12.dp)
                ) { Text("إغلاق") }
            }
        }
    }

    if (adding) {
        DhikrEditDialog(
            initial = null,
            onDismiss = { adding = false },
            onSave = { text, target ->
                vm.addCustom(text, target)
                adding = false
                onDismiss()
            }
        )
    }

    editing?.let { current ->
        DhikrEditDialog(
            initial = current,
            onDismiss = { editing = null },
            onSave = { text, target ->
                vm.edit(current.id, text, target)
                editing = null
            }
        )
    }

    deleting?.let { current ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("حذف الذكر؟") },
            text = { Text("سيُحذف «" + current.text + "» وعدّاده.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteCustom(current.id)
                    deleting = null
                }) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun GroupChip(title: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Ajout (initial = null) ou modification. Le texte n'est modifiable que pour les أذكار personnalisés. */
@Composable
fun DhikrEditDialog(initial: Dhikr?, onDismiss: () -> Unit, onSave: (String, Int) -> Unit) {
    val editableText = initial == null || initial.custom
    var text by remember { mutableStateOf(initial?.text ?: "") }
    var targetText by remember { mutableStateOf((initial?.target ?: 33).toString()) }

    val target = Digits.normalize(targetText).toIntOrNull()
    val valid = (!editableText || text.isNotBlank()) &&
        target != null && target in 0..Logic.MAX_TARGET

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "ذكر جديد" else "تعديل") },
        text = {
            Column {
                if (editableText) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it.take(80) },
                        label = { Text("نص الذكر") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it.take(6) },
                    label = { Text("الهدف (0 = بلا حدّ)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (editableText) 12.dp else 0.dp)
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = { target?.let { onSave(text.trim(), it) } }
            ) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
