package com.xperiencemusic.shared.domain.usecase

import com.xperiencemusic.music.pitch.Pitch
import com.xperiencemusic.music.tuner.TunerInstrument
import com.xperiencemusic.shared.fakes.FakeMicrophone
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ListenToTunerUseCaseTest {
    private fun listen(script: List<Int?>, instrument: TunerInstrument = TunerInstrument.GUITAR) =
        ListenToTunerUseCase(FakeMicrophone(script)).invoke(instrument)

    @Test
    fun `la première lecture attend que la fenêtre soit pleine`() = runTest {
        val frames = listen(List(5) { 50 }).toList()
        // Window = 2 hops: 5 hops give 4 readings.
        assertEquals(4, frames.size)
    }

    @Test
    fun `une note jouée est lue à quelques cents près`() = runTest {
        listOf(40, 50, 59, 64).forEach { midi ->
            val frame = listen(List(6) { midi }).toList().last()
            val hz = assertNotNull(frame.frequencyHz, "midi $midi")
            assertTrue(abs(Pitch.frequencyToMidi(hz) - midi) * 100 < 3, "midi $midi read $hz Hz")
        }
    }

    @Test
    fun `la basse descend jusqu'au Mi grave`() = runTest {
        val frame = listen(List(6) { 28 }, TunerInstrument.BASS).toList().last()
        val hz = assertNotNull(frame.frequencyHz)
        assertTrue(abs(Pitch.frequencyToMidi(hz) - 28) * 100 < 3, "read $hz Hz")
    }

    @Test
    fun `le silence ne donne pas de note et un niveau nul`() = runTest {
        val frames = listen(List(6) { null }).toList()
        assertTrue(frames.all { it.frequencyHz == null && it.level == 0f })
    }

    @Test
    fun `une note donne un niveau audible et la durée d'un pas`() = runTest {
        val frame = listen(List(6) { 50 }).toList().last()
        assertTrue(frame.level > 0.3f, "level=${frame.level}")
        assertEquals(ListenToTunerUseCase.HOP_SIZE.toDouble() / FakeMicrophone.SAMPLE_RATE, frame.seconds)
    }

    @Test
    fun `un micro indisponible remonte l'erreur`() = runTest {
        val failure = runCatching { ListenToTunerUseCase(FakeMicrophone(emptyList(), isUnavailable = true)).invoke(TunerInstrument.GUITAR).toList() }
        assertNull(failure.getOrNull())
        assertTrue(failure.exceptionOrNull() != null)
    }
}
