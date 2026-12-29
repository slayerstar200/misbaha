package com.misbaha.app

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** نظام التصميم المركزي (عدا قسم القرآن): الألوان في DesignTokens، والمقاسات والمكوّنات هنا. */
object Ds {
    val CardShape = RoundedCornerShape(24.dp)
    val CardPadding = 16.dp
    val Gap = 14.dp
    val TitleSize = 32.sp
}

/** خلفية وحدود وظل البطاقة الموحدة. */
@Composable
internal fun Modifier.appCard(active: Boolean = false, shape: androidx.compose.ui.graphics.Shape = Ds.CardShape): Modifier {
    val c = AppTheme.colors
    val edge by animateColorAsState(if (active) c.accent else c.border, tween(350), label = "edge")
    return shadow(if (c.dark) 3.dp else 6.dp, shape, ambientColor = c.shadow.copy(alpha = 0.18f), spotColor = c.shadow.copy(alpha = 0.22f))
        .clip(shape)
        .background(c.card)
        .background(Brush.linearGradient(listOf(c.text.copy(alpha = 0.05f), Color.Transparent)))
        .border(1.dp, edge, shape)
}

/** رأس موحد لكل الصفحات الفرعية. */
@Composable
internal fun PageHeader(title: String, onBack: () -> Unit) {
    val c = AppTheme.colors
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).appCard(shape = CircleShape).clickable(onClick = onBack)
                .semantics { contentDescription = "رجوع" }, contentAlignment = Alignment.Center) {
                GlyphIcon(Glyph.BACK, c.accent, 22)
            }
            Text(title, Modifier.weight(1f), color = c.text, fontSize = Ds.TitleSize,
                fontFamily = ThuluthFont, textAlign = TextAlign.Center)
            Spacer(Modifier.size(48.dp))
        }
        Ornament()
    }
}

/** زر الاختيار الموحد. */
@Composable
internal fun AppChip(text: String, modifier: Modifier = Modifier, on: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    val c = AppTheme.colors
    val fill by animateColorAsState(if (on) c.accent else c.card, tween(300), label = "chip")
    Box(modifier.heightIn(min = 44.dp).clip(CircleShape).background(fill)
        .border(1.dp, if (on) c.accent else c.border, CircleShape)
        .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center) {
        Text(text, color = if (on) c.onAccent else if (enabled) c.text else c.textMuted, fontSize = 13.sp, maxLines = 1)
    }
}
