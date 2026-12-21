package com.xperiencemusic.shared.presentation.tuner

import com.xperiencemusic.music.tuner.TunerReading
import com.xperiencemusic.music.tuner.TuningPreset

data class TunerUiState(
    val tuning: TuningPreset = TuningPreset.GUITAR_STANDARD,
    /** The string the member chose to tune (0 = lowest); null follows whichever string is played. */
    val lockedString: Int? = null,
    val phase: TunerPhase = TunerPhase.IDLE,
    val reading: TunerReading? = null,
    val tunedStrings: Set<Int> = emptySet(),
    /** 0..1, how loud the microphone hears the instrument. */
    val level: Float = 0f,
    val error: TunerError? = null,
) {
    val isListening: Boolean get() = phase == TunerPhase.LISTENING

    val allTuned: Boolean get() = tunedStrings.size == tuning.strings.size

    /** The needle's place, -1..1 for -50..+50 cents; null when no string is heard. */
    val needle: Float? get() = reading?.let { (it.cents / GAUGE_RANGE_CENTS).coerceIn(-1.0, 1.0).toFloat() }

    companion object {
        const val GAUGE_RANGE_CENTS = 50.0
    }
}

enum class TunerPhase { IDLE, LISTENING }

enum class TunerError { MICROPHONE_DENIED, MICROPHONE_UNAVAILABLE }
