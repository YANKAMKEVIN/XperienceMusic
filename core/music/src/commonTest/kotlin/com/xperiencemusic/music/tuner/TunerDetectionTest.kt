package com.xperiencemusic.music.tuner

import com.xperiencemusic.music.pitch.Pitch
import com.xperiencemusic.music.pitch.YinPitchDetector
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * The detector is fed what a plucked string really gives: a fundamental plus decaying harmonics,
 * the fundamental sometimes weaker than the second (low strings on a phone microphone).
 */
class TunerDetectionTest {
    private val sampleRate = 44_100
    private val frameSize = 4096

    private fun pluck(frequency: Double, harmonics: List<Double>, offset: Int = 0): FloatArray =
        FloatArray(frameSize) { i ->
            val t = (i + offset).toDouble() / sampleRate
            val decay = exp(-3.0 * t).toFloat()
            var sum = 0.0
            harmonics.forEachIndexed { h, amp -> sum += amp * sin(2 * PI * frequency * (h + 1) * t) }
            (sum * 0.25 * decay).toFloat()
        }

    private fun assertDetects(frequency: Double, instrument: TunerInstrument, harmonics: List<Double>) {
        val detector = YinPitchDetector(sampleRate, instrument.minFrequencyHz)
        assertTrue(detector.minimumFrameSize <= frameSize)
        listOf(0, 1500, 6000).forEach { offset ->
            val estimate = assertNotNull(detector.detect(pluck(frequency, harmonics, offset)), "$frequency Hz at $offset")
            val cents = abs(Pitch.frequencyToMidi(estimate.frequencyHz) - Pitch.frequencyToMidi(frequency)) * 100
            assertTrue(cents < 3, "expected $frequency Hz, got ${estimate.frequencyHz} Hz ($cents cents)")
        }
    }

    private val rich = listOf(1.0, 0.7, 0.5, 0.35, 0.2)
    private val weakFundamental = listOf(0.45, 1.0, 0.6, 0.3, 0.15)

    @Test
    fun `les six cordes de la guitare en accordage standard`() {
        TuningPreset.GUITAR_STANDARD.strings.forEach {
            assertDetects(Pitch.midiToFrequency(it.toDouble()), TunerInstrument.GUITAR, rich)
        }
    }

    @Test
    fun `les cordes graves restent justes quand le fondamental est faible`() {
        listOf(40, 45, 50).forEach {
            assertDetects(Pitch.midiToFrequency(it.toDouble()), TunerInstrument.GUITAR, weakFundamental)
        }
    }

    @Test
    fun `drop D et demi-ton plus bas descendent jusqu'au Ré grave`() {
        assertDetects(Pitch.midiToFrequency(38.0), TunerInstrument.GUITAR, rich)
        assertDetects(Pitch.midiToFrequency(39.0), TunerInstrument.GUITAR, rich)
    }

    @Test
    fun `les quatre cordes de la basse et jusqu'au Mi à 41 Hz`() {
        TuningPreset.BASS_STANDARD.strings.forEach {
            assertDetects(Pitch.midiToFrequency(it.toDouble()), TunerInstrument.BASS, rich)
        }
    }

    @Test
    fun `une corde un peu désaccordée se lit avec son écart`() {
        val detector = YinPitchDetector(sampleRate, TunerInstrument.GUITAR.minFrequencyHz)
        val flat = Pitch.midiToFrequency(50.0 - 0.25)
        val estimate = assertNotNull(detector.detect(pluck(flat, rich)))
        val session = TunerSession(TuningPreset.GUITAR_STANDARD)
        val reading = assertNotNull(session.push(estimate.frequencyHz, 0.05).reading)
        assertTrue(abs(reading.cents + 25) < 3, "cents=${reading.cents}")
        assertTrue(reading.status == TuneStatus.TOO_LOW)
    }
}
