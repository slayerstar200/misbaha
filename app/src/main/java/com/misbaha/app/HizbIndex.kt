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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val HizbGreen = Color(0xFF0B3022)

/** جزء واحد = حزبان، وكل حزب 4 أرباع؛ الضغط على الربع يفتح المصحف عند أول آية منه. */
@Composable
internal fun JuzQuarters(juz: Int, all: List<Sura>, starts: IntArray, onOpen: (Int, Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val card = RoundedCornerShape(16.dp)
        Column(
            Modifier.weight(0.75f).fillMaxHeight().clip(card).background(HizbGreen).border(1.dp, Gold, card),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painterResource(R.drawable.juz_art), null,
                Modifier.fillMaxWidth().aspectRatio(252f / 170f), contentScale = ContentScale.Crop
            )
            Text("الجزء $juz", Modifier.padding(10.dp), color = Gold, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            for (half in 0..1) {
                val hizb = (juz - 1) * 2 + half + 1
                val golden = half == 0
                Text("الحزب $hizb", color = Gold, fontSize = 13.sp)
                for (q in 0..3) {
                    val code = starts[(hizb - 1) * 4 + q]
                    val sura = code / 1000
                    val ayah = code % 1000
                    val pill = RoundedCornerShape(50)
                    val ink = if (golden) Color(0xFF14100A) else Color.White
                    Row(
                        Modifier.fillMaxWidth().clip(pill).background(if (golden) Gold else HizbGreen)
                            .border(1.dp, Gold, pill)
                            .clickable(role = Role.Button) { onOpen(sura, ayah - 1) }
                            .heightIn(min = 44.dp).padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("الربع ${q + 1}", color = ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "${all.getOrNull(sura - 1)?.name.orEmpty()} $ayah", Modifier.padding(start = 6.dp),
                            color = ink, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/** أول آية في الجزء: (السورة، فهرس الآية من 0). */
internal fun juzStart(juz: Int, warsh: Boolean): Pair<Int, Int> {
    val code = (if (warsh) rubWarsh else rubHafs)[(juz - 1) * 8]
    return code / 1000 to code % 1000 - 1
}
