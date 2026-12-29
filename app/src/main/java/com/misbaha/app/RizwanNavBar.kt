package com.misbaha.app

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private val GoldEdge = Brush.verticalGradient(listOf(Color(0xFFFFF0B8), Color(0xFFD4A843), Color(0xFF8A6116), Color(0xFFE8C468)))
private val Ivory = Brush.verticalGradient(listOf(Color(0xFFFFFCF2), Color(0xFFF7EEDA), Color(0xFFE9DABA)))
private val EmeraldCard = Brush.verticalGradient(listOf(Color(0xFF17704A), Color(0xFF07432C), Color(0xFF032A1C)))
private val GoldLine = Color(0x66B8892E)
private val LabelOn = Color(0xFFFFE7A3)
private val LabelOff = Color(0xFF123A28)

internal data class NavItem(val label: String, val art: Int)

/** شريط التنقل السفلي الذهبي. الترتيب يتبع اتجاه الواجهة: أول عنصر في اليمين مع RTL. */
@Composable
internal fun RizwanNavBar(items: List<NavItem>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(24.dp)
    val dark = AppTheme.colors.dark
    val edge = if (dark) SolidColor(AppTheme.colors.border) else GoldEdge
    val base = if (dark) SolidColor(Color(0xFF0D0D0D)) else Ivory
    val line = if (dark) Color(0xFF262626) else GoldLine
    Box(
        modifier.fillMaxWidth().shadow(10.dp, shape).background(edge, shape)
            .padding(if (dark) 1.dp else 3.dp).background(base, RoundedCornerShape(21.dp))
            .padding(3.dp).border(1.dp, line, RoundedCornerShape(18.dp))
            .padding(2.dp)
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(72.dp)) {
            val cell = maxWidth / items.size
            // البطاقة الزمردية تنزلق إلى القسم المحدد؛ offset يراعي RTL تلقائياً
            val x by animateDpAsState(cell * selected, tween(320, easing = FastOutSlowInEasing), label = "navCard")
            val card = RoundedCornerShape(16.dp)
            Box(
                Modifier.offset(x = x).width(cell).fillMaxHeight().padding(horizontal = 1.dp)
                    .shadow(6.dp, card).background(GoldEdge, card).padding(2.dp)
                    .background(if (dark) SolidColor(AppTheme.colors.card) else EmeraldCard, RoundedCornerShape(14.dp))
            )
            Row(Modifier.fillMaxSize().selectableGroup()) {
                items.forEachIndexed { i, item ->
                    NavCell(item, i == selected, { onSelect(i) }, Modifier.weight(1f).fillMaxHeight())
                }
            }
            // فواصل رفيعة بين العناصر غير المحددة
            for (i in 1 until items.size) if (i != selected && i != selected + 1) {
                Box(Modifier.offset(x = cell * i).padding(vertical = 12.dp).width(1.dp).fillMaxHeight().background(line))
            }
        }
    }
}

@Composable
private fun NavCell(item: NavItem, on: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val scale by animateFloatAsState(if (on) 1.1f else 1f, tween(260), label = "navIcon")
    val density = LocalDensity.current
    // حجم الخط محدود التكبير حتى تبقى الأسماء الستة ظاهرة على الشاشات الضيقة
    val textSize = with(density) { (10.5f * fontScale.coerceAtMost(1.15f)).dp.toSp() }
    Column(
        modifier.selectable(on, remember { MutableInteractionSource() }, indication = null, role = Role.Tab, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Image(
            painterResource(item.art), contentDescription = null,
            modifier = Modifier.size(44.dp).graphicsLayer { scaleX = scale; scaleY = scale }
        )
        Text(
            item.label, color = if (AppTheme.colors.dark) (if (on) AppTheme.colors.accent else AppTheme.colors.textMuted)
                else if (on) LabelOn else LabelOff, fontSize = textSize,
            fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, textAlign = TextAlign.Center
        )
    }
}
