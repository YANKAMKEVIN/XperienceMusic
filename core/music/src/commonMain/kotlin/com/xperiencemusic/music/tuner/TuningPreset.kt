package com.xperiencemusic.music.tuner

/** What is being tuned: sets how low the pitch detector has to listen. */
enum class TunerInstrument(val minFrequencyHz: Double) {
    GUITAR(minFrequencyHz = 60.0),
    BASS(minFrequencyHz = 30.0),
}

/**
 * The tunings the tuner offers. [strings] are MIDI notes from the lowest string to the highest;
 * [useFlats] spells them the way players write them (E♭ standard, not D♯).
 */
enum class TuningPreset(
    val instrument: TunerInstrument,
    val strings: List<Int>,
    val useFlats: Boolean = false,
) {
    GUITAR_STANDARD(TunerInstrument.GUITAR, listOf(40, 45, 50, 55, 59, 64)),
    GUITAR_DROP_D(TunerInstrument.GUITAR, listOf(38, 45, 50, 55, 59, 64)),
    GUITAR_HALF_STEP_DOWN(TunerInstrument.GUITAR, listOf(39, 44, 49, 54, 58, 63), useFlats = true),
    BASS_STANDARD(TunerInstrument.BASS, listOf(28, 33, 38, 43)),
}
