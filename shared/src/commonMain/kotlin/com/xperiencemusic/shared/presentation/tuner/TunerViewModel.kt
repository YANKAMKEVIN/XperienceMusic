package com.xperiencemusic.shared.presentation.tuner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xperiencemusic.music.tuner.TunerSession
import com.xperiencemusic.music.tuner.TuningPreset
import com.xperiencemusic.shared.domain.usecase.ListenToTunerUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update

/** The tuner: the screen listens while it is in front, and only then. */
class TunerViewModel(private val listen: ListenToTunerUseCase) : ViewModel() {
    private val _state = MutableStateFlow(TunerUiState())
    val state: StateFlow<TunerUiState> = _state.asStateFlow()

    private var listening: Job? = null
    private var session = TunerSession(_state.value.tuning)

    fun start() {
        if (listening?.isActive == true) return
        val current = _state.value
        session = TunerSession(current.tuning, current.lockedString)
        _state.update { it.copy(phase = TunerPhase.LISTENING, error = null, tunedStrings = emptySet()) }
        val running = session
        listening = listen(current.tuning.instrument)
            .onEach { frame ->
                val snapshot = running.push(frame.frequencyHz, frame.seconds)
                _state.update {
                    it.copy(reading = snapshot.reading, tunedStrings = snapshot.tunedStrings, level = frame.level)
                }
            }
            // Refused permission, microphone used by a call… all end the listening the same way.
            .catch { _state.update { it.copy(phase = TunerPhase.IDLE, reading = null, level = 0f, error = TunerError.MICROPHONE_UNAVAILABLE) } }
            .launchIn(viewModelScope)
    }

    fun stop() {
        listening?.cancel()
        listening = null
        _state.update { it.copy(phase = TunerPhase.IDLE, reading = null, level = 0f) }
    }

    fun permissionDenied() {
        _state.update { it.copy(phase = TunerPhase.IDLE, error = TunerError.MICROPHONE_DENIED) }
    }

    /** Another tuning: the strings change, so does the lowest note to look for, and the checks start over. */
    fun selectTuning(tuning: TuningPreset) {
        if (tuning == _state.value.tuning) return
        val wasListening = _state.value.isListening
        stop()
        _state.update { it.copy(tuning = tuning, lockedString = null, tunedStrings = emptySet()) }
        if (wasListening) start()
    }

    /** Tunes one string only; choosing the same string again goes back to following the one played. */
    fun lockString(index: Int) {
        val locked = index.takeIf { it != _state.value.lockedString && it in _state.value.tuning.strings.indices }
        session.lock(locked)
        _state.update { it.copy(lockedString = locked, reading = null) }
    }

    override fun onCleared() {
        listening?.cancel()
    }
}
