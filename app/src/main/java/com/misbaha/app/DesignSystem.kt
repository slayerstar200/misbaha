package com.misbaha.app

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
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
    val ScreenPadding = 14.dp
    val TitleSize = 32.sp
    val ButtonHeight = 52.dp
    const val MotionMs = 280
    /** ذهب ثابت فوق الصور والأزرار في الوضعين. */
    val GoldLight = Color(0xFFFFE9A8)
    val GoldMid = Color(0xFFDDAF3F)
    val GoldDeep = Color(0xFF8C6210)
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
        .border(1.5.dp, Brush.verticalGradient(listOf(edge, edge.copy(alpha = 0.55f), edge)), shape)
}

/** رأس موحد لكل الأقسام والصفحات (عدا القرآن): صورة المسجد والإطار، والعنوان بالذهبي. */
@Composable
internal fun PageHeader(title: String, modifier: Modifier = Modifier, subtitle: String? = null, onBack: (() -> Unit)? = null) {
    Box(
        modifier.fillMaxWidth().padding(vertical = 8.dp)
            .heightIn(min = 108.dp).clip(Ds.CardShape).border(1.5.dp, Ds.GoldMid, Ds.CardShape)
    ) {
        Image(painterResource(R.drawable.data_footer), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        // تعتيم يضمن وضوح العنوان فوق الصورة
        Box(Modifier.matchParentSize().background(if (AppTheme.colors.dark) Color(0xB3000000) else Color(0x99031A12)))
        Column(
            Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 60.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, color = Ds.GoldLight, fontSize = Ds.TitleSize, fontFamily = ThuluthFont, textAlign = TextAlign.Center)
            if (subtitle != null) Text(subtitle, color = Color.White, fontSize = 12.sp, textAlign = TextAlign.Center)
        }
        if (onBack != null) Box(
            Modifier.align(Alignment.TopStart).padding(10.dp).size(48.dp).clip(CircleShape)
                .background(if (AppTheme.colors.dark) Color(0xFF161616) else Color(0xFF0B4A33)).border(1.5.dp, Ds.GoldMid, CircleShape)
                .clickable(onClick = onBack).semantics { contentDescription = "رجوع" },
            contentAlignment = Alignment.Center
        ) { GlyphIcon(Glyph.BACK, Ds.GoldLight, 22) }
    }
}

/** الزر الرئيسي الموحد: ذهبي بحواف دائرية. */
@Composable
internal fun AppButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.fillMaxWidth().heightIn(min = Ds.ButtonHeight).shadow(4.dp, CircleShape).clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Ds.GoldLight, Ds.GoldMid, Color(0xFFB4841C))))
            .border(1.dp, Ds.GoldDeep, CircleShape)
            .clickable(onClick = onClick).padding(12.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, color = Color(0xFF14100A), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) }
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
