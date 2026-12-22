package com.misbaha.app.qibla.ui

import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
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
import com.misbaha.app.qibla.domain.QiblaState
import com.misbaha.app.qibla.haptics.SmartVibrationController
import com.misbaha.app.qibla.sensors.CircularLowPassFilter
import com.misbaha.app.qibla.sensors.OrientationProvider
import com.misbaha.app.qibla.sensors.SignalConfidenceEstimator
import com.misbaha.app.qibla.settings.SmartVibrationPreferences
import com.misbaha.app.AdhanScheduler
import com.misbaha.app.ChoiceRow
import com.misbaha.app.Opt
import com.misbaha.app.SettingsSection
import com.misbaha.app.SwitchRow
import com.misbaha.app.tr

/** شاشة القبلة: البوصلة + محرك الاهتزاز الذكي + مفاتيح الإعداد. المستشعرات تعمل فقط والشاشة ظاهرة. */
@Composable
fun QiblaScreen() {
    val ctx = LocalContext.current
    val view = LocalView.current
    val prefs = remember { SmartVibrationPreferences(ctx) }
    var cfg by remember { mutableStateOf(prefs.load()) }
    val cfgState = rememberUpdatedState(cfg)
    val city = remember { AdhanScheduler.currentCity(ctx) }
    val qibla = remember(city) {
        QiblaBearingCalculator.bearing(city.lat, city.lng).toFloat().also { prefs.qiblaBearing = it }   // محفوظ محلياً
    }
    var heading by remember { mutableFloatStateOf(0f) }
    var uiState by remember { mutableStateOf(QiblaState.SEARCHING) }
    var frozen by remember { mutableStateOf(false) }
    var calibrate by remember { mutableStateOf(false) }
    var available by remember { mutableStateOf(true) }
    val owner = ctx as? LifecycleOwner

    DisposableEffect(owner, city) {
        val filter = CircularLowPassFilter(); val est = SignalConfidenceEstimator()
        val machine = HysteresisStateMachine(); val haptics = SmartVibrationController(ctx)
        val provider = OrientationProvider(ctx, city.lat, city.lng, { view.display?.rotation ?: 0 },
            onHeading = { raw ->
                val c = cfgState.value
                filter.alpha = c.filterAlpha
                val conf = est.add(raw)
                val f = filter.update(raw)
                val vib = machine.update(AngularMath.absDelta(f, qibla), conf, SystemClock.uptimeMillis(),
                    c.toleranceDegrees, c.hysteresisDegrees, c.debounceMs.toLong())
                if (vib) haptics.pulse(c)
                heading = f; uiState = machine.state; frozen = machine.frozen
                calibrate = est.needsCalibration || conf < HysteresisStateMachine.MIN_CONFIDENCE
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

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (!available) Text(tr("هذا الجهاز لا يحتوي مستشعرات اتجاه.", "Cet appareil n'a pas de capteurs d'orientation."), color = MaterialTheme.colorScheme.error)
        if (calibrate && available) CalibrationBanner()
        QiblaIndicatorView(heading, qibla, uiState, frozen)
        Text(
            tr("اتجاه القبلة من موقعك: ${qibla.toInt()}° من الشمال", "Direction de la Qibla : ${qibla.toInt()}° depuis le nord"),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SettingsSection(tr("الاهتزاز الذكي", "Vibration intelligente")) {
            SwitchRow(null, "◎", "Smart Qibla Vibration",
                tr("نبضة قصيرة واحدة عند مواجهة القبلة", "Une courte impulsion face à la Qibla"), cfg.enabled) {
                cfg = cfg.copy(enabled = it); prefs.save(cfg)
            }
            ChoiceRow(null, "±", tr("هامش الدقة", "Tolérance"), tr("الانحراف المسموح (يُضاف 3° للخروج)", "Écart toléré (+3° pour sortir)"),
                "±${cfg.toleranceDegrees.toInt()}°",
                listOf(2f, 3f, 5f).map { t -> Opt("±${t.toInt()}°", cfg.toleranceDegrees == t) { cfg = cfg.copy(toleranceDegrees = t); prefs.save(cfg) } })
        }
    }
}
