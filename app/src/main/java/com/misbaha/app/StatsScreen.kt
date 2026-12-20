package com.misbaha.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun StatsScreen(state: AppState) {
    val today = LocalDate.now()
    val days = Logic.lastDays(state.daily, today, 7)
    val maxValue = (days.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
    val todayCount = state.daily[today.toString()] ?: 0
    val streak = Logic.streak(state.daily, today)
    val barMax: Dp = 120.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "الإحصاءات",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(Icons.Default.DateRange, "اليوم", num(todayCount), Modifier.weight(1f))
            StatCard(Icons.Default.Favorite, "أيام متتالية", num(streak), Modifier.weight(1f))
            StatCard(Icons.Default.Star, "الإجمالي", num(state.total), Modifier.weight(1f))
        }

        PremiumCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
            Column {
                Text(
                    text = "آخر 7 أيام",
                    style = MaterialTheme.typography.titleMedium,
                    color = Premium.GoldLight
                )
                OrnamentDivider(Modifier.padding(top = 6.dp))
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    days.forEach { (date, value) ->
                        val isToday = date == today
                        val barHeight = (barMax * value / maxValue)
                            .coerceAtLeast(if (value > 0) 4.dp else 0.dp)
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Text(
                                text = num(value),
                                style = MaterialTheme.typography.labelSmall,
                                color = Premium.IvoryDim
                            )
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .width(22.dp)
                                    .height(barHeight)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (isToday) Premium.goldBrush
                                        else Brush.verticalGradient(
                                            listOf(Premium.Emerald600, Premium.Emerald700)
                                        )
                                    )
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = date.dayOfWeek.getDisplayName(
                                    TextStyle.SHORT,
                                    if (LocalAppLang.current == AppLang.AR) Locale("ar") else Locale.FRENCH
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                color = if (isToday) Premium.GoldLight else Premium.Ivory
                            )
                        }
                    }
                }
            }
        }
    }
}
