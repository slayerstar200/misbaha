package com.misbaha.app

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** خط الواجهة كلها (Tajawal). لتغييره بدّل الملفات هنا وفي app/build.gradle.kts. */
val AppFont = FontFamily(
    Font(R.font.tajawal_regular, FontWeight.Normal),
    Font(R.font.tajawal_medium, FontWeight.Medium),
    Font(R.font.tajawal_bold, FontWeight.Bold),
    Font(R.font.tajawal_extrabold, FontWeight.ExtraBold)
)

/**
 * خط الثلث (Layla Thuluth © Mohammed Isam، رخصة SIL OFL 1.1): للعناوين الكبيرة والزخرفة فقط،
 * لا للأرقام ولا المواقيت ولا النصوص الصغيرة. وزن واحد، فيُستعمل دائماً بـ FontWeight.Normal.
 */
val ThuluthFont = FontFamily(Font(R.font.thuluth, FontWeight.Normal))

// تباعد الحروف صفر حتى لا يتفكك اتصال الحروف العربية
private fun TextStyle.app() = copy(fontFamily = AppFont, letterSpacing = 0.sp)

val AppTypography = Typography().run {
    Typography(
        displayLarge = displayLarge.app(), displayMedium = displayMedium.app(), displaySmall = displaySmall.app(),
        headlineLarge = headlineLarge.app(), headlineMedium = headlineMedium.app(), headlineSmall = headlineSmall.app(),
        titleLarge = titleLarge.app(), titleMedium = titleMedium.app(), titleSmall = titleSmall.app(),
        bodyLarge = bodyLarge.app(), bodyMedium = bodyMedium.app(), bodySmall = bodySmall.app(),
        labelLarge = labelLarge.app(), labelMedium = labelMedium.app(), labelSmall = labelSmall.app()
    )
}
