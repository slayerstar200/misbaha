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

private val HizbGreen: Color get() = if (AppTheme.colors.dark) Color(0xFF0B3022) else Color(0xFFE3F0E6)

/**
 * فهرس واضح وقابل للمس للأجزاء والأحزاب والأرباع في مصحف ورش.
 * كل عنصر له مساحة لمس مستقلة، ولا يعتمد على IntrinsicSize أو fillMaxHeight
 * داخل عناصر متداخلة، حتى لا تختفي مساحة النقر على بعض الهواتف.
 */
@Composable
internal fun JuzQuarters(
    juz: Int, all: List<Sura>, onOpen: (Int, Int, Int, Int, String) -> Unit
) {
    require(juz in 1..30 && warshRubStarts.size == 240)

    fun openRange(startRubIndex: Int, rubCount: Int, title: String) {
        if (startRubIndex !in warshRubStarts.indices) return
        val startId = warshRubStarts[startRubIndex]
        val endIndex = startRubIndex + rubCount
        val endId = if (endIndex < warshRubStarts.size) warshRubStarts[endIndex] - 1 else 6214
        val start = warshPosition(all, startId)
        val end = warshPosition(all, endId)
        onOpen(start.first, start.second, end.first, end.second, title)
    }
    fun openRub(rubIndex: Int) = openRange(rubIndex, 1, "الربع ${((rubIndex % 8) % 4) + 1}")

    val groupShape = RoundedCornerShape(22.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(352.dp)
            .clip(groupShape)
            .background(MushafPanel)
            .border(1.dp, Gold.copy(alpha = 0.65f), groupShape)
            .padding(7.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // في اتجاه RTL يظهر الجزء في العمود الأيمن.
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight()
                .clip(RoundedCornerShape(20.dp))
                .background(HizbGreen)
                .border(1.5.dp, Gold, RoundedCornerShape(20.dp))
                .clickable(role = Role.Button) { openRange((juz - 1) * 8, 8, "الجزء $juz") },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(R.drawable.juz_art),
                contentDescription = "الجزء $juz",
                modifier = Modifier.fillMaxWidth().aspectRatio(252f / 170f),
                contentScale = ContentScale.Crop
            )
            Text(
                text = "الجزء $juz",
                modifier = Modifier.padding(8.dp),
                color = Gold,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
            Text("اضغط للقراءة", color = MushafMuted, fontSize = 11.sp)
        }

        // الحزبان في الجزء.
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            for (half in 0..1) {
                val hizb = (juz - 1) * 2 + half + 1
                val golden = half == 0
                val fill = if (golden) Gold else HizbGreen
                val ink = if (golden) OnGold else MushafText
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth()
                        .clip(RoundedCornerShape(17.dp))
                        .background(fill)
                        .border(1.2.dp, Gold, RoundedCornerShape(17.dp))
                        .clickable(role = Role.Button) { openRange((hizb - 1) * 4, 4, "الحزب $hizb") },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("الحزب $hizb", color = ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text("اضغط للقراءة", color = ink.copy(alpha = 0.7f), fontSize = 10.sp)
                    }
                }
            }
        }

        // الأرباع الثمانية: لكل ربع مساحة لمس مستقلة وواضحة.
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for (q in 0 until 8) {
                val rubIndex = (juz - 1) * 8 + q
                val golden = q < 4
                val fill = if (golden) Gold else HizbGreen
                val ink = if (golden) OnGold else MushafText
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(fill)
                        .border(1.2.dp, Gold, RoundedCornerShape(50))
                        .clickable(role = Role.Button) { openRub(rubIndex) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "الربع ${(q % 4) + 1}",
                        color = ink,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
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
