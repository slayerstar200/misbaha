package com.misbaha.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** الهوية البصرية : أخضر زمردي داكن، ذهبي فاخر، أبيض عاجي. */
object Premium {
    val Emerald950: Color get() = AppTheme.colors.onAccent
    val Emerald900: Color get() = AppTheme.colors.cardAlt
    val Emerald800: Color get() = AppTheme.colors.cardAlt
    val Emerald700: Color get() = AppTheme.colors.card
    val Emerald600: Color get() = AppTheme.colors.soft

    val Gold: Color get() = AppTheme.colors.accent
    val GoldLight: Color get() = AppTheme.colors.accentStrong
    val GoldDeep: Color get() = AppTheme.colors.accentDeep

    val Ivory: Color get() = AppTheme.colors.text
    val IvoryDim: Color get() = AppTheme.colors.textMuted

    val cardBrush: Brush
        get() = Brush.linearGradient(listOf(Emerald700, Emerald800, Emerald900))

    val goldBrush: Brush
        get() = Brush.linearGradient(listOf(GoldDeep, GoldLight, Gold))

    val goldBorder: Brush
        get() = Brush.linearGradient(listOf(Gold.copy(alpha = 0.95f), Gold.copy(alpha = 0.25f), GoldLight.copy(alpha = 0.85f)))
}

/** زخرفة إسلامية هندسية خفيفة : نجوم ثمانية (مربّعان متداخلان) تتكرّر في شبكة. */
fun Modifier.islamicPattern(
    color: Color = Premium.Gold,
    alpha: Float = 0.07f,
    tile: Dp = 40.dp
): Modifier = drawBehind {
    val t = tile.toPx()
    val c = color.copy(alpha = alpha)
    val stroke = Stroke(width = 1f)
    val half = t * 0.30f
    val box = Size(half * 2f, half * 2f)
    var y = t / 2f
    while (y < size.height + t) {
        var x = t / 2f
        while (x < size.width + t) {
            val center = Offset(x, y)
            val topLeft = Offset(x - half, y - half)
            drawRect(color = c, topLeft = topLeft, size = box, style = stroke)
            rotate(degrees = 45f, pivot = center) {
                drawRect(color = c, topLeft = topLeft, size = box, style = stroke)
            }
            x += t
        }
        y += t
    }
}

/**
 * البطاقة الزجاجية الفاخرة : تدرّج زمردي، لمعة زجاجية علوية، إطار ذهبي رفيع،
 * توهّج ذهبي ناعم وزخرفة هندسية خفيفة. النصوص داخلها فاتحة دائماً (عاجية).
 */
@Composable
fun PremiumCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    pattern: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit
) {
    var m = modifier
        .shadow(
            elevation = 10.dp,
            shape = shape,
            ambientColor = Premium.Gold.copy(alpha = 0.35f),
            spotColor = Premium.Gold.copy(alpha = 0.45f)
        )
        .clip(shape)
        .background(Premium.cardBrush)
    if (pattern) m = m.islamicPattern()
    m = m
        .background(
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = 0.12f),
                0.45f to Color.Transparent
            )
        )
        .border(width = 1.dp, brush = Premium.goldBorder, shape = shape)
    if (onClick != null) {
        m = m.clickable(onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
    }
    Column(
        modifier = m.padding(contentPadding),
        horizontalAlignment = horizontalAlignment,
        content = content
    )
}

/** فاصل زخرفي : خط ذهبي يتلاشى على الطرفين مع معيّن في الوسط. */
@Composable
fun OrnamentDivider(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
    ) {
        val cy = size.height / 2f
        val cx = size.width / 2f
        val gap = 10.dp.toPx()
        val fadeL = Brush.horizontalGradient(
            listOf(Color.Transparent, Premium.Gold.copy(alpha = 0.7f)),
            startX = 0f,
            endX = cx - gap
        )
        val fadeR = Brush.horizontalGradient(
            listOf(Premium.Gold.copy(alpha = 0.7f), Color.Transparent),
            startX = cx + gap,
            endX = size.width
        )
        drawLine(brush = fadeL, start = Offset(0f, cy), end = Offset(cx - gap, cy), strokeWidth = 1.dp.toPx())
        drawLine(brush = fadeR, start = Offset(cx + gap, cy), end = Offset(size.width, cy), strokeWidth = 1.dp.toPx())
        val d = 3.5.dp.toPx()
        rotate(degrees = 45f, pivot = Offset(cx, cy)) {
            drawRect(
                color = Premium.GoldLight,
                topLeft = Offset(cx - d, cy - d),
                size = Size(d * 2f, d * 2f)
            )
        }
    }
}

/** شريط تقدّم ذهبي : تدرّج معدني، لمعة، توهّج ناعم، وكرة ضوئية عند الطرف. يحترم اتجاه RTL. */
@Composable
fun GoldProgressBar(progress: Float, modifier: Modifier = Modifier, barHeight: Dp = 10.dp) {
    val anim by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(350),
        label = "goldBar"
    )
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight + 12.dp)
    ) {
        val h = barHeight.toPx()
        val top = (size.height - h) / 2f
        val round = CornerRadius(h / 2f, h / 2f)
        drawRoundRect(
            color = Premium.Ivory.copy(alpha = 0.12f),
            topLeft = Offset(0f, top),
            size = Size(size.width, h),
            cornerRadius = round
        )
        val w = size.width * anim
        if (w > 0f) {
            val x0 = if (rtl) size.width - w else 0f
            val pad = 3.dp.toPx()
            // توهّج
            drawRoundRect(
                color = Premium.Gold.copy(alpha = 0.22f),
                topLeft = Offset(x0 - pad, top - pad),
                size = Size(w + pad * 2f, h + pad * 2f),
                cornerRadius = CornerRadius((h + pad * 2f) / 2f, (h + pad * 2f) / 2f)
            )
            // التعبئة الذهبية
            val colors = listOf(Premium.GoldDeep, Premium.Gold, Premium.GoldLight)
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = if (rtl) colors.reversed() else colors,
                    startX = x0,
                    endX = x0 + w
                ),
                topLeft = Offset(x0, top),
                size = Size(w, h),
                cornerRadius = round
            )
            // لمعة علوية
            val sheenW = (w - h).coerceAtLeast(0f)
            if (sheenW > 0f) {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.28f),
                    topLeft = Offset(x0 + h / 2f, top + h * 0.18f),
                    size = Size(sheenW, h * 0.28f),
                    cornerRadius = CornerRadius(h * 0.14f, h * 0.14f)
                )
            }
            // كرة ضوئية عند الطرف الأمامي
            val kx = if (rtl) x0 else x0 + w
            val kc = Offset(kx, size.height / 2f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.9f), Premium.GoldLight.copy(alpha = 0.6f), Color.Transparent),
                    center = kc,
                    radius = h * 1.2f
                ),
                radius = h * 1.2f,
                center = kc
            )
        }
    }
}

/** أيقونة ذهبية داخل قرص زجاجي صغير. */
@Composable
fun GoldIconBadge(icon: ImageVector, modifier: Modifier = Modifier, size: Dp = 34.dp) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Premium.Gold.copy(alpha = 0.16f))
            .border(1.dp, Premium.Gold.copy(alpha = 0.7f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Premium.GoldLight,
            modifier = Modifier.size(size * 0.55f)
        )
    }
}

/** بطاقة إحصائية موحّدة الحجم والشكل : أيقونة ذهبية + قيمة + عنوان. */
@Composable
fun StatCard(icon: ImageVector, label: String, value: String, modifier: Modifier = Modifier) {
    PremiumCard(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GoldIconBadge(icon)
        Spacer(Modifier.height(6.dp))
        Text(
            text = value,
            fontSize = when {
                value.length <= 5 -> 22.sp
                value.length <= 7 -> 18.sp
                else -> 14.sp
            },
            fontWeight = FontWeight.Bold,
            color = Premium.Ivory,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            textAlign = TextAlign.Center
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Premium.IvoryDim,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}

/** زر فاخر : حواف دائرية وإطار ذهبي، ويصغر قليلاً مع لمعة عند الضغط. */
@Composable
fun PremiumButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    filled: Boolean = false
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = tween(90),
        label = "btnScale"
    )
    val shape = RoundedCornerShape(50)
    val fg = if (filled) Premium.Emerald950 else Premium.Ivory

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (pressed) 2.dp else 8.dp,
                shape = shape,
                ambientColor = Premium.Gold.copy(alpha = 0.3f),
                spotColor = Premium.Gold.copy(alpha = 0.4f)
            )
            .clip(shape)
            .background(
                if (filled) Premium.goldBrush
                else Brush.linearGradient(listOf(Premium.Emerald700, Premium.Emerald900))
            )
            .background(if (pressed) Color.White.copy(alpha = 0.14f) else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (filled) Premium.GoldLight else Premium.Gold.copy(alpha = 0.85f),
                shape = shape
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .defaultMinSize(minHeight = 48.dp)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
            Spacer(Modifier.size(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = fg
        )
    }
}
