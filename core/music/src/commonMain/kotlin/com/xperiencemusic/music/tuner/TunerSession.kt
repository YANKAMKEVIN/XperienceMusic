package com.xperiencemusic.music.tuner

import com.xperiencemusic.music.pitch.Pitch
import kotlin.math.abs

enum class TuneStatus { TOO_LOW, IN_TUNE, TOO_HIGH }

/**
 * What the tuner shows: the string being tuned ([stringIndex], 0 = lowest) and how far the note
 * is from it, in cents (negative = too low).
 */
data class TunerReading(val stringIndex: Int, val cents: Double, val status: TuneStatus)

/** [justTuned] is set on the single update where a string has just been held in tune long enough. */
data class TunerSnapshot(
    val reading: TunerReading?,
    val tunedStrings: Set<Int>,
    val justTuned: Int? = null,
)

/**
 * Turns the stream of detected pitches into a steady reading for one tuning. Pure logic: it is fed a
 * frequency (or null for silence) and the seconds it covers, and decides which string is meant,
 * smooths the needle and remembers which strings have been held in tune.
 *
 * With [lockedString] null the nearest string is followed; otherwise every note is read against that
 * string.
 */
class TunerSession(val tuning: TuningPreset, lockedString: Int? = null) {
    var lockedString: Int? = lockedString?.takeIf { it in tuning.strings.indices }
        private set

    private val recent = ArrayDeque<Double>()
    private var outliers = 0
    private var silence = 0.0
    private var lastReading: TunerReading? = null
    private var inTune = false
    private var inTuneSeconds = 0.0
    private val tuned = mutableSetOf<Int>()

    /** Aims at one string (null: follow whichever string is played). Keeps the strings already tuned. */
    fun lock(stringIndex: Int?) {
        lockedString = stringIndex?.takeIf { it in tuning.strings.indices }
        clearNeedle()
    }

    fun push(frequencyHz: Double?, seconds: Double): TunerSnapshot {
        if (frequencyHz == null || frequencyHz <= 0.0) return silent(seconds)
        silence = 0.0
        val midi = Pitch.frequencyToMidi(frequencyHz)
        if (!accept(midi)) return snapshot(lastReading)
        val reading = read(medianMidi()) ?: return silent(seconds)
        lastReading = reading
        return snapshot(reading, justTuned = followTuning(reading, seconds))
    }

    private fun silent(seconds: Double): TunerSnapshot {
        silence += seconds
        if (silence >= HOLD_AFTER_SILENCE_SECONDS) clearNeedle()
        return snapshot(lastReading)
    }

    private fun clearNeedle() {
        recent.clear()
        outliers = 0
        lastReading = null
        inTune = false
        inTuneSeconds = 0.0
    }

    /**
     * A note far from the recent ones is first doubted (one stray detection, an octave slip): it
     * only replaces the history once heard twice in a row, which is a new string being played.
     */
    private fun accept(midi: Double): Boolean {
        if (recent.isNotEmpty() && abs(midi - medianMidi()) * CENTS_PER_SEMITONE > JUMP_CENTS) {
            outliers++
            if (outliers < JUMPS_TO_SWITCH) return false
            recent.clear()
            inTune = false
            inTuneSeconds = 0.0
        }
        outliers = 0
        recent.addLast(midi)
        if (recent.size > SMOOTHING_WINDOW) recent.removeFirst()
        return true
    }

    private fun medianMidi(): Double = recent.sorted().let { it[it.size / 2] }

    private fun read(midi: Double): TunerReading? {
        val target = lockedString ?: nearestString(midi)
        val cents = (midi - tuning.strings[target]) * CENTS_PER_SEMITONE
        // Far outside the instrument's range (a whistle, the room): not a string.
        if (lockedString == null && abs(cents) > MAX_AUTO_CENTS) return null
        val limit = if (inTune) LEAVE_TUNE_CENTS else ENTER_TUNE_CENTS
        val status = when {
            abs(cents) <= limit -> TuneStatus.IN_TUNE
            cents < 0 -> TuneStatus.TOO_LOW
            else -> TuneStatus.TOO_HIGH
        }
        return TunerReading(target, cents, status)
    }

    private fun nearestString(midi: Double): Int =
        tuning.strings.indices.minBy { abs(midi - tuning.strings[it]) }

    /** Returns the string that has just been held in tune long enough, if any. */
    private fun followTuning(reading: TunerReading, seconds: Double): Int? {
        val wasInTune = inTune
        inTune = reading.status == TuneStatus.IN_TUNE
        if (!inTune) {
            inTuneSeconds = 0.0
            if (abs(reading.cents) > UNTUNE_CENTS) tuned.remove(reading.stringIndex)
            return null
        }
        inTuneSeconds = if (wasInTune) inTuneSeconds + seconds else seconds
        if (inTuneSeconds >= HOLD_IN_TUNE_SECONDS && tuned.add(reading.stringIndex)) return reading.stringIndex
        return null
    }

    private fun snapshot(reading: TunerReading?, justTuned: Int? = null) =
        TunerSnapshot(reading, tuned.toSet(), justTuned)

    companion object {
        /** In tune within ±5 cents; once there, it takes more than 8 to count as out again. */
        const val ENTER_TUNE_CENTS = 5.0
        const val LEAVE_TUNE_CENTS = 8.0

        /** Held this long in tune, a string is marked as tuned. */
        const val HOLD_IN_TUNE_SECONDS = 0.8

        private const val CENTS_PER_SEMITONE = 100.0
        private const val SMOOTHING_WINDOW = 5
        private const val JUMP_CENTS = 80.0
        private const val JUMPS_TO_SWITCH = 2
        private const val MAX_AUTO_CENTS = 600.0

        /** A tuned string that drifts this far is no longer marked. */
        private const val UNTUNE_CENTS = 15.0

        /** A short gap (the string decaying) keeps the needle where it was. */
        private const val HOLD_AFTER_SILENCE_SECONDS = 0.6
    }
}
