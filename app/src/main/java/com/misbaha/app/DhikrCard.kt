package com.misbaha.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** بطاقة الذكر : التصنيف والترتيب، نص متكيّف الحجم، شريط تقدّم، وإحصاءات ذكية. */
@Composable
fun DhikrCard(
    d: Dhikr,
    groupSize: Int,
    position: Int,
    paceMs: Double?,
    onClick: () -> Unit
) {
    val scroll = rememberScrollState()
    LaunchedEffect(d.id) { scroll.scrollTo(0) }

    val arabic = LocalArabicDigits.current
    val limited = d.target > 0
    val progress = if (limited) (d.count.toFloat() / d.target).coerceIn(0f, 1f) else 0f
    val animated by animateFloatAsState(targetValue = progress, label = "bar")
    val remaining = if (limited) (d.target - d.count).coerceAtLeast(0) else 0
    val onCard = MaterialTheme.colorScheme.onPrimaryContainer

    fun digits(s: String): String = if (arabic) Digits.toArabic(s) else s

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(onClickLabel = "تغيير الذكر", role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // ── الرأس : التصنيف + الترتيب
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = Groups.title(d.group),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            if (Groups.isAzkar(d.group) && position > 0) {
                Text(
                    text = digits(position.toString() + " / " + groupSize.toString()),
                    style = MaterialTheme.typography.labelLarge,
                    color = onCard
                )
            }
            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = onCard)
        }

        Spacer(Modifier.height(6.dp))

        // ── النص (حجم الخط يتكيّف مع الطول، ويُمرَّر إن طال)
        val size = Pace.fontSp(d.text.length)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 150.dp)
                .verticalScroll(scroll),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = d.text,
                fontSize = size.sp,
                lineHeight = (size * 1.6f).sp,
                textAlign = TextAlign.Center,
                color = onCard
            )
        }

        // ── شريط التقدّم
        if (limited) {
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { animated },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = onCard.copy(alpha = 0.15f)
            )
        }

        // ── إحصاءات ذكية
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Stat("المتبقّي", if (limited) digits(remaining.toString()) else "∞")
            if (limited) {
                Stat("الإنجاز", digits((progress * 100).toInt().toString() + "%"))
            }
            if (paceMs != null) {
                Stat("السرعة", digits(Pace.perMinute(paceMs).toString() + "/د"))
                if (limited && remaining > 0) {
                    Stat("الوقت", digits(Pace.duration(Pace.etaSeconds(remaining, paceMs))))
                }
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
        )
    }
}
