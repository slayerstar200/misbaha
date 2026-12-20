package com.misbaha.app

import android.app.Application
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

class MisbahaViewModel(app: Application) : AndroidViewModel(app) {

    private val storage = Storage(app)

    private val _state = MutableStateFlow(storage.load())
    val state: StateFlow<AppState> = _state.asStateFlow()

    private val _tab = MutableStateFlow(0)
    val tab: StateFlow<Int> = _tab.asStateFlow()

    private var saveJob: Job? = null

    fun setTab(index: Int) {
        _tab.value = index
    }

    /** Retourne vrai si cette pression vient d'atteindre la cible. */
    fun tap(): Boolean {
        var completed = false
        _state.update { current ->
            val result = Logic.tap(current, today())
            completed = result.completed
            result.state
        }
        scheduleSave()
        return completed
    }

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
        _state.value = initialState()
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
