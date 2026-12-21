package com.misbaha.app

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * أيقونات صفحة الإعدادات المرسومة يدوياً (خطوط بسيطة) لأن material-icons-core لا يحوي
 * ما يلزم، ولتفادي إضافة مكتبة الأيقونات الموسّعة. تُلوَّن عند الرسم عبر tint.
 */
internal object SettingsIcons {

    private const val PHONE =
        "M8,3h8a2,2 0 0,1 2,2v14a2,2 0 0,1 -2,2h-8a2,2 0 0,1 -2,-2v-14a2,2 0 0,1 2,-2z"
    private const val CIRCLE = "M12,3a9,9 0 1,0 0,18a9,9 0 1,0 0,-18"

    private fun outline(name: String, lines: List<String>, filled: String? = null): ImageVector {
        val b = ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        )
        for (p in lines) {
            b.addPath(
                pathData = PathParser().parsePathString(p).toNodes(),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round
            )
        }
        if (filled != null) {
            b.addPath(
                pathData = PathParser().parsePathString(filled).toNodes(),
                fill = SolidColor(Color.Black)
            )
        }
        return b.build()
    }

    /** تقويم : التاريخ الهجري وأسماء الأشهر */
    val Calendar: ImageVector = ImageVector.Builder(
        name = "CalendarEvent",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).addPath(
        pathData = PathParser().parsePathString(
            "M17,12h-5v5h5v-5zM16,1v2H8V1H6v2H5c-1.11,0 -1.99,0.9 -1.99,2L3,19c0,1.1 0.89,2 2,2h14c1.1,0 2,-0.9 2,-2V5c0,-1.1 -0.9,-2 -2,-2h-1V1h-2zm3,18H5V8h14v11z"
        ).toNodes(),
        fill = SolidColor(Color.Black)
    ).build()

    /** كرة أرضية : اللغة */
    val Globe: ImageVector = outline(
        "Globe",
        listOf(CIRCLE, "M3,12h18", "M12,3c-3.2,2.6 -3.2,15.4 0,18", "M12,3c3.2,2.6 3.2,15.4 0,18")
    )

    /** نصف دائرة ممتلئة : المظهر (فاتح/داكن) */
    val Contrast: ImageVector = outline("Contrast", listOf(CIRCLE), filled = "M12,3a9,9 0 0,0 0,18z")

    /** هاتف يهتز : الاهتزاز */
    val Vibrate: ImageVector = outline("Vibrate", listOf(PHONE, "M2.5,9v6", "M21.5,9v6"))

    /** هاتف : إبقاء الشاشة مضاءة */
    val Phone: ImageVector = outline("Phone", listOf(PHONE, "M10.5,18h3"))
}
