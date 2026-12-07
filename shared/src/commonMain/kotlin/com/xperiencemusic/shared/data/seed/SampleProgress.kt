package com.xperiencemusic.shared.data.seed

import com.xperiencemusic.shared.data.repository.InMemorySessionRepository
import com.xperiencemusic.shared.domain.model.ExerciseStatus
import com.xperiencemusic.shared.domain.model.Instrument
import com.xperiencemusic.shared.domain.model.ObjectiveCheck
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/**
 * Demo mode: the person trying the app is already on their way, so the progress screens show
 * what they look like in use. Today is left undone: the day's exercise is still there to try.
 */
internal object SampleProgress {
    private const val ME = InMemorySessionRepository.LOCAL_MEMBER_ID

    /** The first tier is done. */
    val statuses: Map<String, Map<String, ExerciseStatus>> = mapOf(
        ME to listOf("t1-hold-5", "t1-hold-10", "t1-breath-15", "t1-challenge").associateWith { ExerciseStatus.VALIDATED },
    )

    /** Practised the five days before today. */
    fun practiceDays(today: LocalDate): Map<String, Set<LocalDate>> =
        mapOf(ME to (1..STREAK_DAYS).map { today.minus(DatePeriod(days = it)) }.toSet())

    /**
     * Objectives already validated for both next levels, so the ring shows progress whichever
     * level was picked at sign-up. Validated only: nothing of the visitor's waits in their own review queue.
     */
    fun checks(today: LocalDate): List<ObjectiveCheck> =
        listOf("singer-c1", "singer-c2", "singer-c3", "singer-c4", "singer-p1", "singer-p2", "singer-p3").mapIndexed { index, id ->
            ObjectiveCheck(ME, "", Instrument.SINGER, id, ExerciseStatus.VALIDATED, null, today.minus(DatePeriod(days = 3 + index * 4)))
        }

    private const val STREAK_DAYS = 5
}
