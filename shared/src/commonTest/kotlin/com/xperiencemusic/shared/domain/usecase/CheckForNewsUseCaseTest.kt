package com.xperiencemusic.shared.domain.usecase

import com.xperiencemusic.shared.data.repository.InMemoryMembersRepository
import com.xperiencemusic.shared.data.repository.InMemoryPlanningRepository
import com.xperiencemusic.shared.domain.model.Reminder
import com.xperiencemusic.shared.domain.model.SessionState
import com.xperiencemusic.shared.domain.model.Setlist
import com.xperiencemusic.shared.domain.repository.SetlistRepository
import com.xperiencemusic.shared.fakes.FakeAnnouncedMonthsStore
import com.xperiencemusic.shared.fakes.FakeKnownSetlistsStore
import com.xperiencemusic.shared.fakes.FakeReminderScheduler
import com.xperiencemusic.shared.fakes.FakeSessionRepository
import com.xperiencemusic.shared.fakes.member
import com.xperiencemusic.shared.fakes.schedule
import com.xperiencemusic.shared.fakes.setlistRepository
import com.xperiencemusic.shared.fakes.songRepository
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds

class CheckForNewsUseCaseTest {
    private val sunday8 = LocalDate(2026, 11, 8)
    private val now = LocalDateTime(2026, 10, 28, 12, 0)
    private val sessions = FakeSessionRepository(member())
    private val stored = setlistRepository()
    private val scheduler = FakeReminderScheduler()
    private val known = FakeKnownSetlistsStore(emptySet())
    private var refreshes = 0
    private var isOffline = false

    private val setlists = object : SetlistRepository by stored {
        override suspend fun refresh() {
            if (isOffline) error("offline")
            refreshes++
        }
    }

    private fun check() = CheckForNewsUseCase(
        ObserveSessionUseCase(sessions),
        setlists,
        SyncServiceRemindersUseCase(
            ObservePlanningUseCase(InMemoryPlanningRepository(), InMemoryMembersRepository(sessions), ObserveCurrentMemberUseCase(sessions)),
            schedule(setlists, songRepository()),
            scheduler,
            FakeAnnouncedMonthsStore(),
            known,
        ) { now },
    )

    @Test
    fun `une setlist publiée pendant que l'app est fermée est annoncée après un passage`() = runTest {
        stored.publish(Setlist("", LocalDate(2026, 11, 3), sunday8, listOf("a"), null, "Lead", "lead"))

        assertEquals(NewsCheck.DONE, check()(5.seconds))

        assertEquals(1, refreshes)
        assertEquals(listOf<Reminder>(Reminder.SetlistPublished(sunday8, emptyList(), now)), scheduler.scheduled)
        assertEquals(setOf(sunday8), known.serviceDates)
    }

    @Test
    fun `personne de connecté, rien à chercher`() = runTest {
        sessions.state.value = SessionState.SignedOut
        assertEquals(NewsCheck.NOBODY, check()(5.seconds))
        assertEquals(0, refreshes)
        assertNull(scheduler.scheduled)
    }

    @Test
    fun `une session qui ne se charge pas ou un serveur injoignable valent un nouvel essai`() = runTest {
        sessions.state.value = SessionState.Loading
        assertEquals(NewsCheck.UNREACHABLE, check()(5.seconds))

        sessions.state.value = SessionState.Unreachable
        assertEquals(NewsCheck.UNREACHABLE, check()(5.seconds))

        sessions.state.value = SessionState.Ready(member())
        isOffline = true
        assertEquals(NewsCheck.UNREACHABLE, check()(5.seconds))
        assertNull(scheduler.scheduled)
    }
}
