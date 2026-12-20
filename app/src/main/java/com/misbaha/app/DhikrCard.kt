package com.misbaha.app

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** بطاقة الذكر الزجاجية الفاخرة : تصنيف وترتيب، نص عربي أنيق متكيّف الحجم، شريط تقدّم ذهبي، وإحصاءات ذكية. */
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
    val remaining = if (limited) (d.target - d.count).coerceAtLeast(0) else 0
    val compact = LocalConfiguration.current.screenHeightDp < 700

    fun digits(s: String): String = if (arabic) Digits.toArabic(s) else s

    PremiumCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        onClick = onClick,
        onClickLabel = "تغيير الذكر",
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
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
                color = Premium.GoldLight,
                modifier = Modifier.weight(1f)
            )
            if (Groups.isAzkar(d.group) && position > 0) {
                Box(
                    modifier = Modifier
                        .border(1.dp, Premium.Gold.copy(alpha = 0.6f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = digits(position.toString() + " / " + groupSize.toString()),
                        style = MaterialTheme.typography.labelMedium,
                        color = Premium.Ivory
                    )
                }
            }
            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = Premium.GoldLight)
        }

        OrnamentDivider(Modifier.padding(vertical = 6.dp))

        // ── النص العربي : خط نسخ أنيق، حجمه يتكيّف مع الطول، ويُمرَّر إن طال
        val size = Pace.fontSp(d.text.length)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = if (compact) 96.dp else 140.dp)
                .verticalScroll(scroll),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = d.text,
                fontFamily = FontFamily.Serif,
                fontSize = size.sp,
                lineHeight = (size * 1.7f).sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                color = Premium.Ivory
            )
        }

        // ── شريط التقدّم الذهبي
        if (limited) {
            Spacer(Modifier.height(8.dp))
            GoldProgressBar(progress = progress)
        }

        // ── إحصاءات ذكية
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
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
            color = Premium.GoldLight
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Premium.IvoryDim
        )
    }
}
