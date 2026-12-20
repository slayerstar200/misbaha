package com.misbaha.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit

private data class Occasion(val month: Int, val day: Int, val ar: String, val fr: String) {
    fun name(lang: AppLang): String = if (lang == AppLang.AR) ar else fr
}

private val OCCASIONS = listOf(
    Occasion(1, 1, "رأس السنة الهجرية", "Nouvel an hégirien"),
    Occasion(1, 10, "يوم عاشوراء", "Jour d'Achoura"),
    Occasion(3, 12, "المولد النبوي الشريف", "Mawlid an-Nabawi"),
    Occasion(7, 27, "الإسراء والمعراج", "Al-Isra wal-Miraj"),
    Occasion(8, 15, "ليلة النصف من شعبان", "Nuit de la mi-Chaabane"),
    Occasion(9, 1, "أول أيام رمضان", "Premier jour de Ramadan"),
    Occasion(9, 27, "ليلة السابع والعشرين من رمضان", "Nuit du 27 Ramadan"),
    Occasion(10, 1, "عيد الفطر", "Aïd al-Fitr"),
    Occasion(12, 9, "يوم عرفة", "Jour d'Arafat"),
    Occasion(12, 10, "عيد الأضحى", "Aïd al-Adha")
)

/** adj = تصحيح رؤية الهلال بالأيام (أم القرى قد تختلف يوماً عن بلدك). */
private fun hijriOf(d: LocalDate, adj: Int): HijrahDate = HijrahDate.from(d.plusDays(adj.toLong()))
private fun gregOf(h: HijrahDate, adj: Int): LocalDate = LocalDate.from(h).minusDays(adj.toLong())

private fun nextOccasion(from: LocalDate, adj: Int): Pair<Occasion, LocalDate>? {
    val hy = hijriOf(from, adj).get(ChronoField.YEAR)
    var best: Pair<Occasion, LocalDate>? = null
    for (y in hy..hy + 1) {
        for (o in OCCASIONS) {
            val date = try {
                gregOf(HijrahDate.of(y, o.month, o.day), adj)
            } catch (e: Exception) {
                continue
            }
            if (date >= from && (best == null || date < best.second)) best = o to date
        }
    }
    return best
}

@Composable
fun CalendarScreen(hijriAdjust: Int) {
    val today = LocalDate.now()
    var epoch by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    val selected = LocalDate.ofEpochDay(epoch)
    val h = hijriOf(selected, hijriAdjust)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = tr("التقويم", "Calendrier"),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        HeroCard(
            selected = selected,
            hijri = h,
            isToday = selected == today,
            onPrev = { epoch -= 1 },
            onNext = { epoch += 1 },
            onToday = { epoch = today.toEpochDay() }
        )

        MonthCard(
            hijri = h,
            today = today,
            selected = selected,
            adj = hijriAdjust,
            onMonth = { n -> epoch = gregOf(h.plus(n.toLong(), ChronoUnit.MONTHS), hijriAdjust).toEpochDay() },
            onPick = { epoch = it.toEpochDay() }
        )

        OccasionCard(selected, hijriAdjust)
    }
}

@Composable
private fun HeroCard(
    selected: LocalDate,
    hijri: HijrahDate,
    isToday: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit
) {
    val lang = LocalAppLang.current
    val rtl = lang == AppLang.AR
    PremiumCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavCircle(if (rtl) "›" else "‹", onPrev)
            Text(
                text = Fmt.title(Fmt.weekday(selected.dayOfWeek.value, lang), lang),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Premium.GoldLight
            )
            NavCircle(if (rtl) "‹" else "›", onNext)
        }
        OrnamentDivider(Modifier.padding(vertical = 10.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            DatePane(
                label = tr("هجري", "Hégirien"),
                day = hijri.get(ChronoField.DAY_OF_MONTH),
                month = Fmt.hijriMonth(hijri.get(ChronoField.MONTH_OF_YEAR), lang),
                year = hijri.get(ChronoField.YEAR),
                modifier = Modifier.weight(1f)
            )
            Box(
                Modifier
                    .width(1.dp)
                    .height(110.dp)
                    .background(Premium.Gold.copy(alpha = 0.35f))
            )
            DatePane(
                label = tr("ميلادي", "Grégorien"),
                day = selected.dayOfMonth,
                month = Fmt.title(Fmt.gregMonth(selected.monthValue, lang), lang),
                year = selected.year,
                modifier = Modifier.weight(1f)
            )
        }
        if (!isToday) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = tr("العودة إلى اليوم", "Revenir à aujourd'hui"),
                color = Premium.Emerald950,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Premium.goldBrush)
                    .clickable(onClick = onToday)
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun DatePane(label: String, day: Int, month: String, year: Int, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            color = Premium.GoldLight,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .clip(CircleShape)
                .background(Premium.Gold.copy(alpha = 0.18f))
                .padding(horizontal = 12.dp, vertical = 3.dp)
        )
        Text(
            text = num(day),
            fontSize = 56.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Premium.Ivory
        )
        Text(month, style = MaterialTheme.typography.titleMedium, color = Premium.GoldLight)
        Text(num(year), style = MaterialTheme.typography.bodyMedium, color = Premium.IvoryDim)
    }
}

@Composable
private fun MonthCard(
    hijri: HijrahDate,
    today: LocalDate,
    selected: LocalDate,
    adj: Int,
    onMonth: (Int) -> Unit,
    onPick: (LocalDate) -> Unit
) {
    val y = hijri.get(ChronoField.YEAR)
    val m = hijri.get(ChronoField.MONTH_OF_YEAR)
    val first = HijrahDate.of(y, m, 1)
    val length = first.lengthOfMonth()
    val offset = first.get(ChronoField.DAY_OF_WEEK) % 7 // الأحد = 0
    val g1 = gregOf(first, adj)
    val g2 = g1.plusDays((length - 1).toLong())
    val lang = LocalAppLang.current
    val rtl = lang == AppLang.AR
    val gm1 = Fmt.title(Fmt.gregMonth(g1.monthValue, lang), lang)
    val gm2 = Fmt.title(Fmt.gregMonth(g2.monthValue, lang), lang)
    val span = if (g1.month == g2.month) {
        "$gm1 ${num(g1.year)}"
    } else {
        "$gm1 – $gm2 ${num(g2.year)}"
    }

    PremiumCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavCircle(if (rtl) "›" else "‹") { onMonth(-1) }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${Fmt.hijriMonth(m, lang)} ${num(y)}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Premium.GoldLight
                )
                Text(span, fontSize = 12.sp, color = Premium.IvoryDim)
            }
            NavCircle(if (rtl) "‹" else "›") { onMonth(1) }
        }
        OrnamentDivider(Modifier.padding(vertical = 8.dp))
        Row(Modifier.fillMaxWidth()) {
            for (i in 0 until 7) {
                Text(
                    text = Fmt.weekdayShort(i, lang),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontSize = 11.sp,
                    color = if (i == 5) Premium.Gold else Premium.IvoryDim
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        val rows = (offset + length + 6) / 7
        for (r in 0 until rows) {
            Row(Modifier.fillMaxWidth()) {
                for (c in 0 until 7) {
                    val day = r * 7 + c - offset + 1
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(0.8f)
                            .padding(2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (day in 1..length) {
                            val greg = gregOf(HijrahDate.of(y, m, day), adj)
                            DayCell(
                                day = day,
                                gregDay = greg.dayOfMonth,
                                isToday = greg == today,
                                isSelected = greg == selected,
                                isFriday = c == 5,
                                hasEvent = OCCASIONS.any { it.month == m && it.day == day },
                                onClick = { onPick(greg) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    day: Int,
    gregDay: Int,
    isToday: Boolean,
    isSelected: Boolean,
    isFriday: Boolean,
    hasEvent: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    var mod = Modifier
        .fillMaxSize()
        .clip(shape)
    mod = when {
        isToday -> mod.background(Premium.goldBrush)
        isSelected -> mod
            .background(Premium.Gold.copy(alpha = 0.18f))
            .border(BorderStroke(1.dp, Premium.Gold), shape)
        else -> mod
    }
    val main = if (isToday) Premium.Emerald950 else if (isFriday) Premium.GoldLight else Premium.Ivory
    val sub = if (isToday) Premium.Emerald900 else Premium.IvoryDim
    Column(
        modifier = mod.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(num(day), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = main)
        Text(num(gregDay), fontSize = 9.sp, color = sub)
        Box(
            Modifier
                .padding(top = 2.dp)
                .size(4.dp)
                .clip(CircleShape)
                .background(
                    if (hasEvent) (if (isToday) Premium.Emerald950 else Premium.Gold)
                    else androidx.compose.ui.graphics.Color.Transparent
                )
        )
    }
}

@Composable
private fun OccasionCard(selected: LocalDate, adj: Int) {
    val next = nextOccasion(selected, adj)
    val lang = LocalAppLang.current
    PremiumCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Text(
            text = tr("المناسبة القادمة", "Prochaine occasion"),
            style = MaterialTheme.typography.titleMedium,
            color = Premium.GoldLight
        )
        OrnamentDivider(Modifier.padding(vertical = 6.dp))
        if (next != null) {
            val (o, date) = next
            val days = ChronoUnit.DAYS.between(selected, date)
            val oh = hijriOf(date, adj)
            Text(
                text = o.name(lang),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Premium.Ivory
            )
            Text(
                text = when {
                    days == 0L -> tr("هذا اليوم", "Aujourd'hui")
                    lang == AppLang.AR -> "بعد ${num(days)} يوماً"
                    days == 1L -> "Demain"
                    else -> "Dans ${num(days)} jours"
                },
                style = MaterialTheme.typography.bodyLarge,
                color = Premium.Gold
            )
            Text(
                text = "${num(oh.get(ChronoField.DAY_OF_MONTH))} ${Fmt.hijriMonth(oh.get(ChronoField.MONTH_OF_YEAR), lang)} " +
                    "${num(oh.get(ChronoField.YEAR))} ${tr("هـ", "H")}  ·  " +
                    "${num(date.dayOfMonth)} ${Fmt.gregMonth(date.monthValue, lang)} ${num(date.year)}" +
                    tr(" م", ""),
                style = MaterialTheme.typography.bodyMedium,
                color = Premium.IvoryDim
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = tr(
                "التاريخ الهجري حسب تقويم أم القرى، وقد يختلف بيوم واحد عن الرؤية في بلدك. يمكنك تصحيحه من الإعدادات.",
                "La date hégirienne suit le calendrier Umm al-Qura et peut différer d'un jour de l'observation dans votre pays. Vous pouvez la corriger dans les paramètres."
            ),
            fontSize = 11.sp,
            color = Premium.IvoryDim
        )
    }
}

@Composable
private fun NavCircle(glyph: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Premium.Gold.copy(alpha = 0.18f))
            .border(1.dp, Premium.Gold.copy(alpha = 0.5f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(glyph, color = Premium.GoldLight, fontSize = 22.sp)
    }
}
