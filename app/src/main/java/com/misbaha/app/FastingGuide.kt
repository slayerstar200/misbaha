package com.misbaha.app

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit

/** بطاقة بأسلوب بطاقات قسم القرآن. */
@Composable
internal fun NightCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(modifier.clip(shape).background(AppTheme.colors.card).border(1.dp, AppTheme.colors.border, shape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(14.dp), content = content)
}

@Composable
internal fun NightRow(icon: ImageVector, title: String, subtitle: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    NightCard(modifier.fillMaxWidth(), onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, null, tint = AppTheme.colors.success, modifier = Modifier.size(26.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = AppTheme.colors.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, color = AppTheme.colors.textMuted, fontSize = 12.sp)
            }
        }
    }
}

private data class Topic(val title: String, val subtitle: String, val icon: ImageVector, val body: String)

private val BASICS = listOf(
    Topic("أركان الصيام", "النية والإمساك", Icons.Default.Home,
        "• النية من الليل قبل الفجر. ويكتفي المالكية بنية واحدة أول رمضان ما لم ينقطع التتابع.\n• الإمساك عن المفطرات من طلوع الفجر إلى غروب الشمس."),
    Topic("شروط الصيام", "الوجوب والصحة", Icons.Default.CheckCircle,
        "• يجب على المسلم البالغ العاقل القادر المقيم.\n• يشترط لصحته: العقل، والطهارة من الحيض والنفاس، وأن يكون في زمن يصح صومه."),
    Topic("مفسدات الصيام", "ما يبطل الصوم", Icons.Default.Close,
        "• تعمّد الأكل أو الشرب، والجماع، وإنزال المني عمداً، وتعمّد القيء، والحيض والنفاس.\n• من أكل ناسياً فالجمهور على صحة صومه، والمالكية يوجبون عليه القضاء في الفرض.\n• انتهاك حرمة رمضان عمداً فيه كفارة مع القضاء؛ فاسأل أهل العلم."),
    Topic("الأعذار والرخص", "المرض والسفر", Icons.Default.Info,
        "• المريض والمسافر لهما الفطر ثم القضاء (البقرة 184–185).\n• الحائض والنفساء تفطران وتقضيان.\n• العاجز لكبر أو مرض مزمن لا يصوم، ويطعم عن كل يوم مسكيناً عند الجمهور، ويستحب ذلك عند المالكية.\n• الحامل والمرضع إن خافتا ضرراً أفطرتا، وفي الفدية تفصيل.\n• المريض يستشير طبيبه قبل الصيام.")
)

private val CHAPTERS = listOf(
    Topic("ما هو الصيام؟", "تعريف", Icons.Default.Info,
        "التعبد لله بالإمساك عن المفطرات من طلوع الفجر إلى غروب الشمس مع النية."),
    Topic("حكم صيام رمضان", "واجب", Icons.Default.Star,
        "فرض وركن من أركان الإسلام (البقرة 183 و185)."),
    Topic("الحكمة من الصيام", "التقوى", Icons.Default.Favorite,
        "تحقيق التقوى، وتربية النفس على الصبر، ومراقبة الله، والإحساس بحاجة الفقراء."),
    Topic("سنن الصيام وآدابه", "مستحبات", Icons.Default.List,
        "السحور وتأخيره، وتعجيل الفطر، والدعاء، وحفظ اللسان، والإكثار من القرآن والصدقة.")
)

@Composable
private fun Heading(text: String) = Text(text, Modifier.fillMaxWidth().padding(top = 6.dp), color = AppTheme.colors.accent,
    fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)

@Composable
private fun Body(text: String) = Text(text, color = AppTheme.colors.text, fontSize = 15.sp, lineHeight = 28.sp)

@Composable
internal fun FastingGuide(hijriAdjust: Int, onBack: () -> Unit) {
    var basic by rememberSaveable { mutableIntStateOf(-1) }
    var chapter by rememberSaveable { mutableIntStateOf(-1) }
    var tool by rememberSaveable { mutableIntStateOf(-1) }
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("fasting", Context.MODE_PRIVATE) }
    var owed by remember { mutableIntStateOf(prefs.getInt("qada", 0)) }
    fun owe(n: Int) { owed = n.coerceIn(0, 999); prefs.edit().putInt("qada", owed).apply() }

    Column(Modifier.fillMaxSize().background(AppTheme.colors.backgroundBrush).verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppChip("رجوع", onClick = onBack)
            Text("دليل الصيام", Modifier.weight(1f), color = AppTheme.colors.text, fontSize = 20.sp,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
        val shape = RoundedCornerShape(16.dp)
        Column(Modifier.fillMaxWidth().clip(shape)
            .background(Brush.linearGradient(listOf(AppTheme.colors.success.copy(alpha = 0.35f), AppTheme.colors.card, AppTheme.colors.accent.copy(alpha = 0.3f))))
            .border(1.dp, AppTheme.colors.border, shape).padding(20.dp)) {
            Text("دليل الصيام", color = AppTheme.colors.success, fontSize = 30.sp, fontFamily = ThuluthFont)
            Text("الشامل", color = AppTheme.colors.accent, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("من معنى الصيام ونيته إلى أحكامه ومفسداته ورخصه.", color = AppTheme.colors.text, fontSize = 13.sp)
        }

        Heading("أساسيات الصيام")
        BASICS.withIndex().chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { (i, t) ->
                    NightRow(t.icon, t.title, t.subtitle, Modifier.weight(1f)) { basic = if (basic == i) -1 else i }
                }
            }
            pair.firstOrNull { it.index == basic }?.let { NightCard(Modifier.fillMaxWidth()) { Body(it.value.body) } }
        }

        Heading("أبواب دليل الصيام")
        CHAPTERS.forEachIndexed { i, t ->
            NightRow(t.icon, t.title, t.subtitle) { chapter = if (chapter == i) -1 else i }
            if (chapter == i) NightCard(Modifier.fillMaxWidth()) { Body(t.body) }
        }

        Heading("أدوات الصيام")
        NightRow(Icons.Default.DateRange, "كم بقي على رمضان؟", "تقدير بالتقويم الحسابي") { tool = if (tool == 0) -1 else 0 }
        if (tool == 0) NightCard(Modifier.fillMaxWidth()) {
            val message = remember(hijriAdjust) {
                runCatching {
                    val today = LocalDate.now().plusDays(hijriAdjust.toLong())
                    val h = HijrahDate.from(today)
                    if (h.get(ChronoField.MONTH_OF_YEAR) == 9) "رمضان مبارك، أنت في اليوم ${h.get(ChronoField.DAY_OF_MONTH)}"
                    else {
                        var next = h.with(ChronoField.DAY_OF_MONTH, 1).with(ChronoField.MONTH_OF_YEAR, 9)
                        if (!next.isAfter(h)) next = next.plus(1, ChronoUnit.YEARS)
                        "الأيام المتبقية تقريباً: ${next.toEpochDay() - today.toEpochDay()}"
                    }
                }.getOrDefault("تعذّر الحساب")
            }
            Body("$message\nالعبرة بإعلان رؤية الهلال في بلدك.")
        }
        NightRow(Icons.Default.CheckCircle, "حاسبة قضاء الصيام", "الأيام الباقية عليك: $owed") { tool = if (tool == 1) -1 else 1 }
        if (tool == 1) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppChip("أضف يوماً", Modifier.weight(1f)) { owe(owed + 1) }
            AppChip("قضيت يوماً", Modifier.weight(1f), enabled = owed > 0) { owe(owed - 1) }
        }
        NightRow(Icons.Default.Star, "أيام الصيام المستحب", "وأيام يحرم صومها") { tool = if (tool == 2) -1 else 2 }
        if (tool == 2) NightCard(Modifier.fillMaxWidth()) {
            Body("• الاثنين والخميس.\n• ثلاثة أيام من كل شهر، ومنها البيض: 13 و14 و15.\n• يوم عرفة لغير الحاج.\n• تاسوعاء وعاشوراء.\n• الإكثار من الصيام في شعبان.\n\nيحرم صوم يومي العيد، ويُنهى عن صوم أيام التشريق.")
        }
        NightRow(Icons.Default.Favorite, "أدعية الصيام", "أدعية مأثورة") { tool = if (tool == 3) -1 else 3 }
        if (tool == 3) NightCard(Modifier.fillMaxWidth()) {
            Body("عند الإفطار:\nذَهَبَ الظَّمَأُ، وَابْتَلَّتِ الْعُرُوقُ، وَثَبَتَ الأَجْرُ إِنْ شَاءَ اللَّهُ. (أبو داود)\n\nليلة القدر:\nاللَّهُمَّ إِنَّكَ عَفُوٌّ تُحِبُّ الْعَفْوَ فَاعْفُ عَنِّي. (الترمذي)\n\nإذا سابّك أحد:\nإِنِّي صَائِمٌ. (البخاري ومسلم)")
        }
        Text("تقبّل الله صيامك وطاعتك", Modifier.fillMaxWidth().padding(8.dp), color = AppTheme.colors.accent, textAlign = TextAlign.Center)
    }
}
