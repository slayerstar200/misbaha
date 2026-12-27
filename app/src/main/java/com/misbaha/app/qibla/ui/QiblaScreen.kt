package com.misbaha.app.qibla.ui

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.misbaha.app.qibla.domain.AngularMath
import com.misbaha.app.qibla.domain.HysteresisStateMachine
import com.misbaha.app.qibla.domain.QiblaBearingCalculator
import com.misbaha.app.qibla.domain.QiblaReferenceLocation
import com.misbaha.app.qibla.domain.QiblaState
import com.misbaha.app.qibla.haptics.SmartVibrationController
import com.misbaha.app.qibla.sensors.CircularLowPassFilter
import com.misbaha.app.qibla.sensors.OrientationProvider
import com.misbaha.app.qibla.sensors.SignalConfidenceEstimator
import com.misbaha.app.qibla.settings.SmartVibrationPreferences

/** شاشة القبلة: بوصلة مباشرة بلا عناصر إعدادات ظاهرة. المستشعرات تعمل فقط والشاشة ظاهرة. */
@Composable
fun QiblaScreen() {
    val ctx = LocalContext.current
    val view = LocalView.current
    val prefs = remember { SmartVibrationPreferences(ctx) }
    var cfg by remember { mutableStateOf(prefs.load()) }
    val cfgState = rememberUpdatedState(cfg)
    // إحداثيات الموقع المرجعي مخفية داخل الكود ولا تُعرض للمستخدم.
    val qibla = remember {
        QiblaBearingCalculator.bearing(
            QiblaReferenceLocation.LATITUDE,
            QiblaReferenceLocation.LONGITUDE
        ).toFloat().also { prefs.qiblaBearing = it }
    }
    var heading by remember { mutableFloatStateOf(0f) }
    var uiState by remember { mutableStateOf(QiblaState.SEARCHING) }
    var frozen by remember { mutableStateOf(false) }
    var available by remember { mutableStateOf(true) }
    val owner = ctx as? LifecycleOwner

    DisposableEffect(owner) {
        val filter = CircularLowPassFilter(); val est = SignalConfidenceEstimator()
        val machine = HysteresisStateMachine(); val haptics = SmartVibrationController(ctx)
        val provider = OrientationProvider(ctx, QiblaReferenceLocation.LATITUDE, QiblaReferenceLocation.LONGITUDE, { view.display?.rotation ?: 0 },
            onHeading = onHeading@{ raw, reliable ->
                if (!raw.isFinite()) return@onHeading
                val c = cfgState.value
                filter.alpha = c.filterAlpha
                val estimate = est.add(raw)
                val conf = if (reliable) estimate else 0f
                val f = filter.update(raw)
                val vib = machine.update(AngularMath.absDelta(f, qibla), conf, SystemClock.uptimeMillis(),
                    c.toleranceDegrees, c.hysteresisDegrees, c.debounceMs.toLong())
                if (vib) haptics.pulse(c)
                heading = f; uiState = machine.state; frozen = machine.frozen
            },
            onAccuracy = { est.accuracy = it })
        available = provider.available
        fun begin() { filter.reset(); est.reset(); machine.reset(); provider.start() }
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) begin() else if (e == Lifecycle.Event.ON_PAUSE) provider.stop()
        }
        owner?.lifecycle?.addObserver(obs)
        if (owner?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true) begin()
        onDispose { owner?.lifecycle?.removeObserver(obs); provider.stop() }   // بطارية صفر عند الإغلاق
    }

    val gray = com.misbaha.app.AppTheme.colors.textMuted

    Box(Modifier.fillMaxSize().background(com.misbaha.app.AppTheme.colors.backgroundBrush)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = com.misbaha.app.LocalBottomInset.current).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("اتجاه القبلة", color = com.misbaha.app.AppTheme.colors.accent, fontSize = 32.sp,
                fontFamily = com.misbaha.app.ThuluthFont, fontWeight = FontWeight.Normal,
                modifier = Modifier.padding(vertical = 18.dp))
            QiblaIndicatorView(heading, qibla, uiState, frozen, Modifier.padding(top = 28.dp).widthIn(max = 360.dp))
            Text(
                "زاوية القبلة من الشمال الحقيقي: ${"%.1f".format(java.util.Locale.US, qibla)}°",
                color = gray, fontSize = 14.sp, modifier = Modifier.padding(top = 12.dp)
            )
            Text(
                if (available) "ضع جهازك على أرضية مسطحة بعيداً عن أي حقول كهرومغناطيسية أو قطع معدنية\n" +
                    "لمعايرة البوصلة ننصحك بتحريك الجهاز على شكل ∞ عدة مرات"
                else "هذا الجهاز لا يحتوي مستشعرات اتجاه.",
                color = gray, fontSize = 17.sp, lineHeight = 34.sp, textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 28.dp)
            )
        }
    }
}
