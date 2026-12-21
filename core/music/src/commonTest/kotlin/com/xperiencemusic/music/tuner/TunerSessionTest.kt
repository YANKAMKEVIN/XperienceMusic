package com.xperiencemusic.music.tuner

import com.xperiencemusic.music.pitch.Pitch
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TunerSessionTest {
    private val frame = 0.05

    private fun hz(midi: Double) = Pitch.midiToFrequency(midi)

    /** Feeds [times] frames of a note [offsetCents] away from [midi]; returns the last snapshot. */
    private fun TunerSession.play(midi: Int, offsetCents: Double = 0.0, times: Int = 1): TunerSnapshot {
        var last = push(hz(midi + offsetCents / 100), frame)
        repeat(times - 1) { last = push(hz(midi + offsetCents / 100), frame) }
        return last
    }

    @Test
    fun `chaque accordage a ses cordes du grave à l'aigu`() {
        assertEquals(listOf(40, 45, 50, 55, 59, 64), TuningPreset.GUITAR_STANDARD.strings)
        assertEquals(38, TuningPreset.GUITAR_DROP_D.strings.first())
        assertEquals(TuningPreset.GUITAR_STANDARD.strings.map { it - 1 }, TuningPreset.GUITAR_HALF_STEP_DOWN.strings)
        assertEquals(listOf(28, 33, 38, 43), TuningPreset.BASS_STANDARD.strings)
        TuningPreset.entries.forEach { assertEquals(it.strings.sorted(), it.strings) }
    }

    @Test
    fun `la corde la plus proche est suivie et l'écart est en cents`() {
        val session = TunerSession(TuningPreset.GUITAR_STANDARD)
        val reading = assertNotNull(session.play(55, offsetCents = -20.0, times = 3).reading)
        assertEquals(3, reading.stringIndex)
        assertTrue(abs(reading.cents + 20) < 0.5, "cents=${reading.cents}")
        assertEquals(TuneStatus.TOO_LOW, reading.status)
    }

    @Test
    fun `trop haut et juste et trop bas`() {
        assertEquals(TuneStatus.TOO_HIGH, assertNotNull(TunerSession(TuningPreset.GUITAR_STANDARD).play(50, 30.0, 3).reading).status)
        assertEquals(TuneStatus.IN_TUNE, assertNotNull(TunerSession(TuningPreset.GUITAR_STANDARD).play(50, 3.0, 3).reading).status)
        assertEquals(TuneStatus.TOO_LOW, assertNotNull(TunerSession(TuningPreset.GUITAR_STANDARD).play(50, -30.0, 3).reading).status)
    }

    @Test
    fun `en drop D la corde grave est un Ré et et un Mi grave se lit comme un Ré trop haut`() {
        val session = TunerSession(TuningPreset.GUITAR_DROP_D)
        val open = assertNotNull(session.play(38, 0.0, 3).reading)
        assertEquals(0, open.stringIndex)
        assertEquals(TuneStatus.IN_TUNE, open.status)

        val standardLow = assertNotNull(TunerSession(TuningPreset.GUITAR_DROP_D).play(40, 0.0, 3).reading)
        assertEquals(0, standardLow.stringIndex)
        assertEquals(TuneStatus.TOO_HIGH, standardLow.status)
        assertTrue(standardLow.cents in 195.0..205.0)
    }

    @Test
    fun `un demi-ton plus bas et la corde de Mi est un Mi bémol`() {
        val reading = assertNotNull(TunerSession(TuningPreset.GUITAR_HALF_STEP_DOWN).play(39, 0.0, 3).reading)
        assertEquals(0, reading.stringIndex)
        assertEquals(TuneStatus.IN_TUNE, reading.status)
        // Played at the standard pitch, the same string is a semitone too high.
        val tooHigh = assertNotNull(TunerSession(TuningPreset.GUITAR_HALF_STEP_DOWN).play(40, 0.0, 3).reading)
        assertEquals(0, tooHigh.stringIndex)
        assertEquals(TuneStatus.TOO_HIGH, tooHigh.status)
    }

    @Test
    fun `corde verrouillée et toute note se lit contre cette corde`() {
        val session = TunerSession(TuningPreset.GUITAR_STANDARD, lockedString = 5)
        val reading = assertNotNull(session.play(64, -35.0, 3).reading)
        assertEquals(5, reading.stringIndex)
        assertEquals(TuneStatus.TOO_LOW, reading.status)
        // Another string played: still measured against the locked one, far too low.
        val other = assertNotNull(TunerSession(TuningPreset.GUITAR_STANDARD, lockedString = 5).play(59, 0.0, 3).reading)
        assertEquals(5, other.stringIndex)
        assertEquals(TuneStatus.TOO_LOW, other.status)
    }

    @Test
    fun `un verrou hors des cordes est ignoré`() {
        assertNull(TunerSession(TuningPreset.BASS_STANDARD, lockedString = 6).lockedString)
    }

    @Test
    fun `un son très loin de toute corde n'est pas une corde`() {
        val session = TunerSession(TuningPreset.GUITAR_STANDARD)
        assertNull(session.push(1500.0, frame).reading)
    }

    @Test
    fun `une détection isolée n'est pas suivie et deux de suite changent de corde`() {
        val session = TunerSession(TuningPreset.GUITAR_STANDARD)
        session.play(45, 0.0, 5)
        // One frame an octave off (a classic slip): the needle stays on the A string.
        val stray = assertNotNull(session.push(hz(57.0), frame).reading)
        assertEquals(1, stray.stringIndex)
        session.play(45, 0.0, 2)
        // A new string played: the switch is made after the second frame.
        session.play(55, 0.0, 1)
        assertEquals(3, assertNotNull(session.play(55, 0.0, 1).reading).stringIndex)
    }

    @Test
    fun `l'aiguille se stabilise malgré un tremblement de quelques cents`() {
        val session = TunerSession(TuningPreset.GUITAR_STANDARD)
        listOf(2.0, -3.0, 4.0, -2.0, 3.0, -4.0, 2.0).forEach { session.play(50, it) }
        val reading = assertNotNull(session.play(50, 1.0).reading)
        assertTrue(abs(reading.cents) <= 3.0, "cents=${reading.cents}")
    }

    @Test
    fun `pas de bascule entre juste et pas juste autour du seuil`() {
        val session = TunerSession(TuningPreset.GUITAR_STANDARD)
        session.play(50, 4.0, 5)
        // 7 cents: not in tune when entering, but once in tune it stays so up to 8 cents.
        assertEquals(TuneStatus.IN_TUNE, assertNotNull(session.play(50, 7.0, 5).reading).status)
        assertEquals(TuneStatus.TOO_HIGH, assertNotNull(session.play(50, 12.0, 5).reading).status)
        assertEquals(TuneStatus.TOO_HIGH, assertNotNull(session.play(50, 7.0, 5).reading).status)
    }

    @Test
    fun `une corde tenue juste assez longtemps est marquée accordée et une seule fois`() {
        val session = TunerSession(TuningPreset.GUITAR_STANDARD)
        val needed = (TunerSession.HOLD_IN_TUNE_SECONDS / frame).toInt()
        val early = session.play(50, 0.0, needed - 2)
        assertTrue(early.tunedStrings.isEmpty())
        val events = (1..6).map { session.play(50, 0.0).justTuned }
        assertEquals(listOf(2), events.filterNotNull())
        assertEquals(setOf(2), session.play(50, 0.0).tunedStrings)
    }

    @Test
    fun `une corde seulement effleurée n'est pas marquée accordée`() {
        val session = TunerSession(TuningPreset.GUITAR_STANDARD)
        session.play(50, 0.0, 5)
        session.play(50, 25.0, 5)
        session.play(50, 0.0, 5)
        assertTrue(session.push(hz(50.0), frame).tunedStrings.isEmpty())
    }

    @Test
    fun `une corde marquée accordée qui se désaccorde perd sa marque`() {
        val session = TunerSession(TuningPreset.GUITAR_STANDARD)
        assertEquals(setOf(2), session.play(50, 0.0, 30).tunedStrings)
        assertTrue(session.play(50, 40.0, 6).tunedStrings.isEmpty())
    }

    @Test
    fun `le silence garde l'aiguille un instant puis l'efface et sans perdre les cordes accordées`() {
        val session = TunerSession(TuningPreset.GUITAR_STANDARD)
        session.play(50, 0.0, 30)
        assertNotNull(session.push(null, 0.3).reading)
        val silent = session.push(null, 0.5)
        assertNull(silent.reading)
        assertEquals(setOf(2), silent.tunedStrings)
    }

    @Test
    fun `changer de corde verrouillée remet l'aiguille à zéro`() {
        val session = TunerSession(TuningPreset.GUITAR_STANDARD)
        session.play(50, 0.0, 5)
        session.lock(0)
        assertNull(session.push(null, 0.0).reading)
        assertEquals(0, session.lockedString)
        session.lock(null)
        assertNull(session.lockedString)
    }
}
