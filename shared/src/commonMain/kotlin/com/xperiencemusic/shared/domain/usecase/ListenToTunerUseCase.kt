package com.xperiencemusic.shared.domain.usecase

import com.xperiencemusic.music.pitch.YinPitchDetector
import com.xperiencemusic.music.tuner.TunerInstrument
import com.xperiencemusic.shared.domain.repository.MicrophoneInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.math.log10
import kotlin.math.sqrt

/** What the microphone heard over the last [seconds]: a pitch, or null when nothing steady was played. */
class TunerFrame(val frequencyHz: Double?, val level: Float, val seconds: Double)

/**
 * Listens to an instrument for the tuner. The microphone delivers short frames; the pitch is read
 * on a longer sliding window (low strings need a few periods) so the needle still moves ~20 times
 * a second. Everything is analysed on the phone and nothing is stored.
 */
class ListenToTunerUseCase(private val microphone: MicrophoneInput) {

    operator fun invoke(instrument: TunerInstrument): Flow<TunerFrame> = flow {
        val window = FloatArray(WINDOW_SIZE)
        var filled = 0
        var detector: YinPitchDetector? = null
        microphone.frames(HOP_SIZE).collect { frame ->
            window.copyInto(window, 0, HOP_SIZE, WINDOW_SIZE)
            frame.samples.copyInto(window, WINDOW_SIZE - HOP_SIZE, 0, HOP_SIZE)
            filled = minOf(filled + HOP_SIZE, WINDOW_SIZE)
            if (filled < WINDOW_SIZE) return@collect
            val yin = detector ?: YinPitchDetector(frame.sampleRate, instrument.minFrequencyHz).also { detector = it }
            val rms = window.rms()
            val frequency = if (rms < SILENCE_RMS) {
                null
            } else {
                yin.detect(window)?.takeIf { it.confidence >= MIN_CONFIDENCE }?.frequencyHz
            }
            emit(TunerFrame(frequency, levelOf(rms), HOP_SIZE.toDouble() / frame.sampleRate))
        }
    }

    private fun FloatArray.rms(): Double = sqrt(sumOf { it.toDouble() * it } / size)

    /** -55 dBFS (a quiet room) reads 0, -10 dBFS (a strummed string close to the phone) reads 1. */
    private fun levelOf(rms: Double): Float =
        if (rms <= 0.0) 0f else ((20 * log10(rms) + 55) / 45).toFloat().coerceIn(0f, 1f)

    companion object {
        /** ~46 ms at 44.1 kHz between two readings. */
        const val HOP_SIZE = 2048

        /** ~93 ms: three periods of a bass E (41 Hz), many more for the other strings. */
        const val WINDOW_SIZE = 4096

        private const val SILENCE_RMS = 0.003
        private const val MIN_CONFIDENCE = 0.85
    }
}
