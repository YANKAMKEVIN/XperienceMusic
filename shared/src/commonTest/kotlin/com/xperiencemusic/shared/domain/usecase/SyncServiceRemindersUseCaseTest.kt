package com.xperiencemusic.shared.domain.usecase

import com.xperiencemusic.shared.data.repository.InMemoryMembersRepository
import com.xperiencemusic.shared.data.repository.InMemoryPlanningRepository
import com.xperiencemusic.shared.domain.model.PlanningMonth
import com.xperiencemusic.shared.domain.model.Reminder
import com.xperiencemusic.shared.domain.model.ServiceSignup
import com.xperiencemusic.shared.domain.model.Setlist
import com.xperiencemusic.shared.fakes.FakeAnnouncedMonthsStore
import com.xperiencemusic.shared.fakes.FakeKnownSetlistsStore
import com.xperiencemusic.shared.fakes.FakeReminderScheduler
import com.xperiencemusic.shared.fakes.FakeSessionRepository
import com.xperiencemusic.shared.fakes.member
import com.xperiencemusic.shared.fakes.schedule
import com.xperiencemusic.shared.fakes.setlistRepository
import com.xperiencemusic.shared.fakes.songRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SyncServiceRemindersUseCaseTest {
    private val november = LocalDate(2026, 11, 1)
    private val sunday8 = LocalDate(2026, 11, 8)
    private val scheduler = FakeReminderScheduler()
    private val sunday15 = LocalDate(2026, 11, 15)
    private val announced = FakeAnnouncedMonthsStore()
    private val known = FakeKnownSetlistsStore()
    private val setlists = setlistRepository()

    private fun setlist(serviceDate: LocalDate, publisherId: String) =
        Setlist("", LocalDate(2026, 11, 3), serviceDate, listOf("a"), null, "Quelqu'un", publisherId)

    private fun sync(): SyncServiceRemindersUseCase {
        val sessions = FakeSessionRepository(member())
        val planning = InMemoryPlanningRepository(
            listOf(PlanningMonth(november, null, isValidated = true)),
            listOf(ServiceSignup(sunday8, "me", true)),
        )
        return SyncServiceRemindersUseCase(
            ObservePlanningUseCase(planning, InMemoryMembersRepository(sessions), ObserveCurrentMemberUseCase(sessions)),
            schedule(setlists, songRepository()),
            scheduler,
            announced,
            known,
        ) { LocalDateTime(2026, 10, 28, 12, 0) }
    }

    @Test
    fun `les rappels sont programmés et le mois validé n'est annoncé qu'une fois`() = runTest {
        val first = assertIs<ReminderSync.Scheduled>(sync()().first())
        assertEquals(setOf(november), first.announcedMonths)
        assertEquals(setOf(november), announced.months)
        assertEquals(first.reminders, scheduler.scheduled)
        assertTrue(first.reminders.any { it is Reminder.MonthValidated })

        val second = assertIs<ReminderSync.Scheduled>(sync()().first())
        assertTrue(second.announcedMonths.isEmpty())
        assertTrue(second.reminders.none { it is Reminder.MonthValidated })
    }

    @Test
    fun `sans notifications rien n'est retenu comme annoncé`() = runTest {
        scheduler.isUnavailable = true
        assertEquals(ReminderSync.Unavailable, sync()().first())
        assertTrue(announced.months.isEmpty())
        assertNull(scheduler.scheduled)
    }

    @Test
    fun `le premier passage n'annonce aucune setlist, la suivante est annoncée une seule fois`() = runTest {
        setlists.publish(setlist(sunday8, "lead"))
        val first = assertIs<ReminderSync.Scheduled>(sync()().first())
        assertTrue(first.announcedSetlists.isEmpty())
        assertEquals(setOf(sunday8), known.serviceDates)

        setlists.publish(setlist(sunday15, "lead"))
        val second = assertIs<ReminderSync.Scheduled>(sync()().first())
        assertEquals(setOf(sunday15), second.announcedSetlists)
        assertEquals(setOf(sunday8, sunday15), known.serviceDates)

        val third = assertIs<ReminderSync.Scheduled>(sync()().first())
        assertTrue(third.announcedSetlists.isEmpty())
    }

    @Test
    fun `ma propre setlist est retenue sans m'être annoncée`() = runTest {
        known.serviceDates = emptySet()
        setlists.publish(setlist(sunday8, "me"))
        val result = assertIs<ReminderSync.Scheduled>(sync()().first())
        assertTrue(result.announcedSetlists.isEmpty())
        assertEquals(setOf(sunday8), known.serviceDates)
    }

    @Test
    fun `une setlist retirée puis republiée est annoncée de nouveau`() = runTest {
        known.serviceDates = setOf(sunday8)
        sync()().first()
        assertEquals(emptySet(), known.serviceDates)

        setlists.publish(setlist(sunday8, "lead"))
        val result = assertIs<ReminderSync.Scheduled>(sync()().first())
        assertEquals(setOf(sunday8), result.announcedSetlists)
    }

    @Test
    fun `sans notifications la setlist reste à annoncer`() = runTest {
        known.serviceDates = emptySet()
        setlists.publish(setlist(sunday8, "lead"))
        scheduler.isUnavailable = true
        assertEquals(ReminderSync.Unavailable, sync()().first())
        assertEquals(emptySet(), known.serviceDates)

        scheduler.isUnavailable = false
        val result = assertIs<ReminderSync.Scheduled>(sync()().first())
        assertEquals(setOf(sunday8), result.announcedSetlists)
    }
}
