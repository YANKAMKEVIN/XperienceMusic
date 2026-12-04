package com.xperiencemusic.shared.domain.usecase

import com.xperiencemusic.shared.domain.model.Reminder
import com.xperiencemusic.shared.domain.repository.AnnouncedMonthsStore
import com.xperiencemusic.shared.domain.repository.KnownSetlistsStore
import com.xperiencemusic.shared.domain.repository.ReminderScheduler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.mapLatest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.coroutines.cancellation.CancellationException

/** What one pass of [SyncServiceRemindersUseCase] did. */
sealed interface ReminderSync {
    /** The phone now holds [reminders]; [announcedMonths] and [announcedSetlists] were told about for the first time. */
    data class Scheduled(
        val reminders: List<Reminder>,
        val announcedMonths: Set<LocalDate>,
        val announcedSetlists: Set<LocalDate> = emptySet(),
    ) : ReminderSync

    /** Notifications refused or unavailable: nothing changed, the planning itself still works. */
    data object Unavailable : ReminderSync
}

/**
 * Keeps the phone's reminders in step with the planning and the setlists: each time either
 * changes, the reminders are planned again from scratch (see [planServiceReminders]). A month's
 * validation is announced once: it is remembered as announced as soon as it is scheduled. So is a
 * setlist published by someone else, except that the first look on a phone announces none: the
 * setlists already there are not news.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SyncServiceRemindersUseCase(
    private val observePlanning: ObservePlanningUseCase,
    private val observeSchedule: ObserveSetlistScheduleUseCase,
    private val scheduler: ReminderScheduler,
    private val announced: AnnouncedMonthsStore,
    private val knownSetlists: KnownSetlistsStore,
    private val now: () -> LocalDateTime,
) {
    operator fun invoke(): Flow<ReminderSync> =
        combine(observePlanning(), observeSchedule(), ::Pair).mapLatest { (planning, schedule) ->
            val moment = now()
            val ahead = schedule.setlistsAhead(moment.date)
            val known = knownSetlists.load()
            val reminders = planServiceReminders(planning, schedule, ReminderContext(moment, announced.load(), known ?: ahead))
            try {
                scheduler.replaceAll(reminders)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return@mapLatest ReminderSync.Unavailable
            }
            val months = reminders.filterIsInstance<Reminder.MonthValidated>().map { it.month }.toSet()
            if (months.isNotEmpty()) announced.save(announced.load() + months)
            // Without a member the plan is empty: the setlists stay news until someone is there to tell.
            if (planning.me != null && ahead != known) knownSetlists.save(ahead)
            val setlists = reminders.filterIsInstance<Reminder.SetlistPublished>().map { it.serviceDate }.toSet()
            ReminderSync.Scheduled(reminders, months, setlists)
        }
}
