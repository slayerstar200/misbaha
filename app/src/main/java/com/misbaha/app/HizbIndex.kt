package com.misbaha.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val HizbGreen = Color(0xFF0B3022)

/**
 * ثلاثة أعمدة من اليمين: الجزء، ثم حزباه، ثم أرباع كل حزب الأربعة.
 * الضغط على أي منها يفتح المصحف عند أول آية منه.
 */
@Composable
internal fun JuzQuarters(juz: Int, all: List<Sura>, onOpen: (Int, Int) -> Unit) {
    require(juz in 1..30 && warshRubStarts.size == 240)

    fun openRub(rub: Int) {
        if (rub !in warshRubStarts.indices) return
        val (sura, ayah) = warshPosition(all, warshRubStarts[rub])
        onOpen(sura, ayah)
    }

    val card = RoundedCornerShape(24.dp)
    val block = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth().height(356.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // بطاقة الجزء: مساحة ضغط مستقلة وواضحة.
        Column(
            Modifier.weight(1f).fillMaxHeight().clip(card)
                .background(HizbGreen).border(1.5.dp, Gold, card)
                .clickable(role = Role.Button) { openRub((juz - 1) * 8) },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painterResource(R.drawable.juz_art), null,
                Modifier.fillMaxWidth().aspectRatio(252f / 170f), contentScale = ContentScale.Crop
            )
            Text("الجزء $juz", Modifier.padding(10.dp), color = Gold,
                fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }

        // عمودا الحزبين والأرباع، بارتفاعات ثابتة لتكون كل مساحة قابلة للمس.
        Column(Modifier.weight(2f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (half in 0..1) {
                val hizb = (juz - 1) * 2 + half + 1
                val golden = half == 0
                val fill = if (golden) Gold else HizbGreen
                val ink = if (golden) Color(0xFF14100A) else Color.White

                Row(
                    Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        Modifier.weight(1f).fillMaxHeight().clip(block)
                            .background(fill).border(1.dp, Gold, block)
                            .clickable(role = Role.Button) { openRub((hizb - 1) * 4) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("الحزب $hizb", color = ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }

                    Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (q in 0..3) {
                            val pill = RoundedCornerShape(50)
                            Box(
                                Modifier.weight(1f).fillMaxWidth().clip(pill)
                                    .background(fill).border(1.dp, Gold, pill)
                                    .clickable(role = Role.Button) { openRub((hizb - 1) * 4 + q) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("الربع ${q + 1}", color = ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** أول آية في الجزء: (السورة، فهرس الآية من 0). */
internal fun juzStart(juz: Int, all: List<Sura>): Pair<Int, Int> {
    require(juz in 1..30)
    return warshPosition(all, warshJuzStarts[juz - 1])
}
