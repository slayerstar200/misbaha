package com.misbaha.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.ZoneId
import java.util.TimeZone
import kotlin.math.abs

@Composable
fun PrayerAdjustSection() {
    val context = LocalContext.current
    val store = remember { PrayerAdjustStore(context) }
    var saved by remember { mutableStateOf(store.load()) }
    var draft by remember { mutableStateOf(saved.minutes) }
    var allDays by remember { mutableStateOf(saved.allDays) }
    var negative by remember { mutableStateOf(saved.minutes.map { it < 0 }) }
    var open by remember { mutableStateOf(-1) }
    var confirm by remember { mutableStateOf(false) }

    val lang = LocalAppLang.current
    val use24h = LocalUse24h.current
    val arabicDigits = LocalArabicDigits.current
    fun d(s: String) = Fmt.digits(s, arabicDigits)

    val city = remember {
        val p = PrayerPrefs(context)
        (if (p.cityId == "custom") p.customCity() else PrayerCities.byId(p.cityId))
            ?: PrayerCities.guessFromTimeZone(TimeZone.getDefault().id)
    }
    val today = LocalDate.now(ZoneId.of(city.zoneId))
    val original = remember(today, city) { PrayerCalc.compute(today, city) }

    // معاينة المسودة على اليوم، مع رفض أي ترتيب أو وقت غير صالح
    val raw = original.times.mapIndexed { i, t -> t.plusMinutes(draft[i].toLong()) }
    val valid = raw.all { it.toLocalDate() == today } &&
        (1 until raw.size).all { raw[it].isAfter(raw[it - 1]) }
    val dirty = draft != saved.minutes || allDays != saved.allDays
    val expired = !saved.allDays && saved.day != today.toEpochDay() && saved.minutes.any { it != 0 }

    val names = listOf(
        tr("الفجر", "Fajr"), tr("الشروق", "Shurooq"), tr("الظهر", "Dhuhr"),
        tr("العصر", "Asr"), tr("المغرب", "Maghrib"), tr("العشاء", "Isha")
    )

    fun persist(a: PrayerAdjust) {
        store.save(a)
        saved = a
    }

    fun set(i: Int, magnitude: Int, neg: Boolean) {
        val m = magnitude.coerceIn(0, PrayerAdjust.MAX)
        draft = draft.toMutableList().also { it[i] = if (neg) -m else m }
        negative = negative.toMutableList().also { it[i] = neg }
    }

    SettingsSection(tr("التصحيح اليدوي لمواقيت الصلاة", "Ajustement manuel des horaires")) {
        // البطاقة داكنة: نصوص عاجية وعناصر ذهبية مثل باقي أقسام الإعدادات
        val cardColors = MaterialTheme.colorScheme.copy(
            primary = Premium.Gold, onPrimary = Premium.Emerald950,
            onSurface = Premium.Ivory, onSurfaceVariant = Premium.IvoryDim,
            outline = Premium.Gold, error = androidx.compose.ui.graphics.Color(0xFFFFB4AB)
        )
        MaterialTheme(colorScheme = cardColors) {
        CompositionLocalProvider(LocalContentColor provides Premium.Ivory) {
        Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("تشغيل التصحيح", "Activer l'ajustement"), Modifier.weight(1f))
                Switch(checked = saved.enabled, onCheckedChange = { persist(saved.copy(enabled = it)) })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr("تطبيق على كل الأيام", "Appliquer à tous les jours"))
                    Text(tr("عند الإيقاف: اليوم فقط", "Désactivé : aujourd'hui seulement"), fontSize = 12.sp)
                }
                Switch(checked = allDays, onCheckedChange = { allDays = it })
            }
            if (expired) Text(
                tr("انتهى تصحيح اليوم السابق. اضغط «حفظ» لتطبيقه اليوم.",
                    "L'ajustement d'un jour précédent a expiré. Enregistrez pour l'appliquer aujourd'hui."),
                fontSize = 12.sp, color = MaterialTheme.colorScheme.error
            )

            names.forEachIndexed { i, name ->
                val before = original.times[i]
                val after = raw[i]
                RowDivider()
                Column(Modifier.fillMaxWidth().clickable { open = if (open == i) -1 else i }.padding(vertical = 6.dp)) {
                    Row {
                        Text(name, Modifier.weight(1f))
                        Text(d(PrayerAdjust.label(draft[i])), color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelLarge.copy(textDirection = androidx.compose.ui.text.style.TextDirection.Ltr))
                    }
                    Text(
                        tr("الأصلي ", "Calculé ") + d(Fmt.time(before.hour, before.minute, use24h, lang)) +
                            tr("  ،  النهائي ", "  ,  final ") + d(Fmt.time(after.hour, after.minute, use24h, lang)),
                        fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (open == i) {
                    val a = abs(draft[i])
                    val neg = negative[i]
                    Stepper(tr("الساعات", "Heures"), a / 60, arabicDigits,
                        onMinus = { step(draft[i], -60) { v -> set(i, abs(v), if (v == 0) neg else v < 0) } },
                        onPlus = { step(draft[i], 60) { v -> set(i, abs(v), if (v == 0) neg else v < 0) } },
                        onType = { h -> set(i, h.coerceAtMost(3) * 60 + a % 60, neg) })
                    Stepper(tr("الدقائق", "Minutes"), a % 60, arabicDigits,
                        onMinus = { step(draft[i], -1) { v -> set(i, abs(v), v < 0) } },
                        onPlus = { step(draft[i], 1) { v -> set(i, abs(v), v < 0) } },
                        onType = { m -> set(i, a / 60 * 60 + m.coerceAtMost(59), neg) })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { set(i, a, !neg) }) {
                            Text(if (neg) tr("الاتجاه: تقديم (−)", "Sens : avancer (−)") else tr("الاتجاه: تأخير (+)", "Sens : retarder (+)"))
                        }
                        TextButton(onClick = { set(i, 0, false) }) { Text(tr("إعادة ضبط", "Réinitialiser")) }
                    }
                }
            }

            if (!valid) Text(
                tr("وقت غير صالح: يجب أن يبقى ترتيب الصلوات وألا يتجاوز اليوم.",
                    "Horaire invalide : l'ordre des prières doit être respecté, sans changer de jour."),
                fontSize = 12.sp, color = MaterialTheme.colorScheme.error
            )
            if (dirty) Text(tr("تعديلات غير محفوظة", "Modifications non enregistrées"), fontSize = 12.sp)
            Button(
                enabled = valid,
                onClick = { persist(saved.copy(enabled = true, allDays = allDays, day = today.toEpochDay(), minutes = draft)) },
                modifier = Modifier.fillMaxWidth()
            ) { Text(tr("حفظ التعديلات", "Enregistrer")) }
            OutlinedButton(onClick = { confirm = true }, modifier = Modifier.fillMaxWidth()) {
                Text(tr("إعادة ضبط جميع الصلوات", "Tout réinitialiser"))
            }
        }
        }
        }
    }

    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text(tr("إعادة ضبط الكل؟", "Tout réinitialiser ?")) },
        text = { Text(tr("ستُحذف جميع التصحيحات المحفوظة.", "Tous les ajustements enregistrés seront effacés.")) },
        confirmButton = {
            TextButton(onClick = {
                draft = List(6) { 0 }
                negative = List(6) { false }
                persist(saved.copy(minutes = draft))
                confirm = false
            }) { Text(tr("إعادة ضبط", "Réinitialiser")) }
        },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text(tr("إلغاء", "Annuler")) } }
    )
}

private fun step(current: Int, delta: Int, use: (Int) -> Unit) =
    use((current + delta).coerceIn(-PrayerAdjust.MAX, PrayerAdjust.MAX))

/** ‏− [حقل رقمي] + : اتجاه ثابت من اليسار لليمين في اللغتين. */
@Composable
private fun Stepper(
    label: String,
    value: Int,
    arabicDigits: Boolean,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    onType: (Int) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = onMinus) { Text("−", fontSize = 20.sp) }
                OutlinedTextField(
                    value = Fmt.digits(value.toString(), arabicDigits),
                    onValueChange = { text ->
                        // آخر رقمين مكتوبين (عربية أو غربية)
                        val digits = text.map { Character.digit(it, 10) }.filter { it >= 0 }.takeLast(2)
                        onType(digits.fold(0) { acc, n -> acc * 10 + n })
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(68.dp)
                )
                OutlinedButton(onClick = onPlus) { Text("+", fontSize = 20.sp) }
            }
        }
    }
}
