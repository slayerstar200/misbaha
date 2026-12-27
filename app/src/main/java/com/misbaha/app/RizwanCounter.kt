package com.misbaha.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** عدادة «الرضوان»: الصورة خلفية، والرقم الحي والأزرار فوقها بإحداثيات الصورة (1213×960). */
@Composable
fun RizwanCounter(
    count: String,
    onPlus: () -> Unit,
    onMinus: () -> Unit,
    onReset: () -> Unit,
    onSettings: () -> Unit
) {
    // الإحداثيات مطلقة على الصورة، فلا تنعكس مع RTL
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1213f / 960f)) {
            val unit = maxWidth / 1213
            Image(
                painterResource(R.drawable.counter_rizwan), contentDescription = null,
                modifier = Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds
            )

            Box(Modifier.offset(unit * 560, unit * 270).size(unit * 240, unit * 160), Alignment.Center) {
                val digits = unit * (130f * minOf(1f, 2.6f / count.length))
                Text(
                    count, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1,
                    softWrap = false, fontSize = with(LocalDensity.current) { digits.toSp() }
                )
            }

            @Composable
            fun spot(x: Int, y: Int, radius: Int, label: String, onClick: () -> Unit) {
                Box(
                    Modifier.offset(unit * (x - radius), unit * (y - radius))
                        .size(unit * (radius * 2))
                        .clip(CircleShape)
                        .clickable(onClick = onClick)
                        .semantics { contentDescription = label }
                )
            }
            spot(117, 98, 70, "الإعدادات", onSettings)
            spot(527, 558, 70, "تسبيح", onPlus)
            spot(605, 792, 90, "زيادة", onPlus)
            spot(887, 802, 90, "إنقاص", onMinus)
            spot(320, 797, 90, "إعادة تعيين", onReset)
        }
    }
}
