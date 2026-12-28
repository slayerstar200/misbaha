package com.misbaha.app

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

/** ترتيب القيم هو ترتيب الشريط السفلي من اليمين؛ أولها وجهة البداية. */
enum class AppTab { TIMES, ADHKAR, QURAN, COUNTER, QIBLA, SETTINGS }

class MisbahaViewModel(app: Application) : AndroidViewModel(app) {

    private val storage = Storage(app)

    private val _state = MutableStateFlow(storage.load())
    val state: StateFlow<AppState> = _state.asStateFlow()

    private val _tab = MutableStateFlow(AppTab.TIMES)
    val tab: StateFlow<AppTab> = _tab.asStateFlow()

    /** متوسط الفاصل بين الضغطات (مللي ثانية) للذكر الحالي في هذه الجلسة؛ null إن لم يُعرف بعد. */
    private val _pace = MutableStateFlow<Double?>(null)
    val pace: StateFlow<Double?> = _pace.asStateFlow()
    private var lastTapAt = 0L
    private var lastTapId: String? = null

    private var saveJob: Job? = null

    fun setTab(tab: AppTab) {
        // مغادرة قسم القرآن توقف التلاوة
        if (_tab.value == AppTab.QURAN && tab != AppTab.QURAN) QuranPlayer.stop(getApplication<Application>())
        _tab.value = tab
    }

    /** Retourne vrai si cette pression vient d'atteindre la cible. */
    fun tap(): Boolean {
        var completed = false
        val before = _state.value.selectedId
        val now = SystemClock.elapsedRealtime()
        _pace.value = if (lastTapId == before) Pace.update(_pace.value, now - lastTapAt) else null
        lastTapAt = now
        lastTapId = before
        _state.update { current ->
            val result = Logic.tap(current, today())
            completed = result.completed
            result.state
        }
        scheduleSave()
        return completed
    }

    /** ضغطة على ذكر محدّد من صفحة التصنيف. تُرجع true عند إتمام العدد. */
    fun tapItem(id: String): Boolean {
        var completed = false
        _state.update { current ->
            val result = Logic.tapItem(current, id, today())
            completed = result.completed
            result.state
        }
        scheduleSave()
        return completed
    }

    fun resetItem(id: String) = mutate { Logic.resetItem(it, id) }

    fun resetGroup(group: String) = mutate { Logic.resetGroup(it, group) }

    fun toggleFavorite(id: String) = mutate { Logic.toggleFavorite(it, id) }

    fun undo() = mutate { Logic.undo(it, today()) }

    fun resetCurrent() = mutate { Logic.resetCurrent(it) }

    fun select(id: String) = mutate { Logic.select(it, id) }

    fun addCustom(text: String, target: Int) {
        val id = "c" + System.currentTimeMillis()
        mutate { Logic.addCustom(it, id, text, target) }
    }

    fun edit(id: String, text: String, target: Int) = mutate { Logic.edit(it, id, text, target) }

    fun deleteCustom(id: String) = mutate { Logic.deleteCustom(it, id) }

    fun updateSettings(transform: (Settings) -> Settings) =
        mutate { it.copy(settings = transform(it.settings)) }

    fun wipeAll() {
        saveJob?.cancel()
        storage.clear()
        // les réglages (langue, format de l'heure…) sont des préférences, pas des données : on les garde
        _state.value = initialState().copy(settings = _state.value.settings)
        storage.save(_state.value)
    }

    /** Écriture immédiate (appelée quand l'application quitte l'écran). */
    fun flush() {
        saveJob?.cancel()
        storage.save(_state.value)
    }

    override fun onCleared() {
        storage.save(_state.value)
    }

    private fun mutate(block: (AppState) -> AppState) {
        _state.update(block)
        scheduleSave()
    }

    // Les pressions sont rapides : on regroupe les écritures (300 ms d'inactivité).
    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(300)
            storage.save(_state.value)
        }
    }

    private fun today(): String = LocalDate.now().toString()
}
