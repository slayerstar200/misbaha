package com.misbaha.app

import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector

/** لمعة علوية وظل سفلي يعطيان الأيقونة المسطحة مظهراً مجسّماً، مع بقاء لونها الأصلي. */
internal fun Modifier.emboss(): Modifier = graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        drawRect(
            Brush.linearGradient(
                0f to Color.White.copy(alpha = 0.65f), 0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.45f)
            ), blendMode = BlendMode.SrcAtop
        )
    }

/** بديل أيقونة Material في كل أقسام التطبيق: نفس الأيقونة واللون مع التجسيم. */
@Composable
internal fun Icon(
    imageVector: ImageVector, contentDescription: String?,
    modifier: Modifier = Modifier, tint: Color = LocalContentColor.current
) = androidx.compose.material3.Icon(imageVector, contentDescription, modifier.emboss(), tint)
