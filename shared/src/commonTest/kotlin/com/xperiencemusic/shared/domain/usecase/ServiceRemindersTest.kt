package com.xperiencemusic.shared.domain.usecase

import com.xperiencemusic.shared.domain.model.PlanningMonth
import com.xperiencemusic.shared.domain.model.Reminder
import com.xperiencemusic.shared.domain.model.ServiceKind
import com.xperiencemusic.shared.domain.model.ServiceSignup
import com.xperiencemusic.shared.domain.model.Setlist
import com.xperiencemusic.shared.domain.model.SetlistSchedule
import com.xperiencemusic.shared.domain.model.WeeklySetlist
import com.xperiencemusic.shared.fakes.member
import com.xperiencemusic.shared.fakes.song
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ServiceRemindersTest {
    private val november = LocalDate(2026, 11, 1)
    private val now = LocalDateTime(2026, 10, 28, 12, 0)
    private val sunday8 = LocalDate(2026, 11, 8)
    private val friday13 = LocalDate(2026, 11, 13)
    private val schedule = SetlistSchedule(
        listOf(WeeklySetlist(Setlist("w", LocalDate(2026, 11, 3), sunday8, listOf("a"), null, "x"), listOf(song("a", "À toi la gloire")))),
        0,
    )

    /** The setlist of the 8th is no news in the tests about the planning. */
    private val known = setOf(sunday8)

    private fun planning(validated: Boolean, answerBy: LocalDate? = null, signups: List<ServiceSignup>) =
        Planning(listOf(PlanningMonth(november, answerBy, validated)), signups, emptyList(), member())

    @Test
    fun `un mois validé annonce les services une seule fois puis rappelle chaque veille`() {
        val signups = listOf(ServiceSignup(sunday8, "me", true), ServiceSignup(friday13, "me", true), ServiceSignup(LocalDate(2026, 11, 15), "me", false))
        val reminders = planServiceReminders(planning(true, signups = signups), schedule, ReminderContext(now, emptySet(), known))
        assertEquals(
            listOf(
                Reminder.MonthValidated(november, listOf(sunday8, friday13), now),
                Reminder.RehearsalEve(sunday8, listOf("À toi la gloire"), LocalDateTime(2026, 11, 2, 19, 0)),
                Reminder.ServiceEve(sunday8, ServiceKind.SUNDAY, LocalDateTime(2026, 11, 7, 19, 0)),
                Reminder.ServiceEve(friday13, ServiceKind.FRIDAY, LocalDateTime(2026, 11, 12, 19, 0)),
            ),
            reminders,
        )
        assertEquals(
            listOf("validated-2026-11-01", "rehearsal-2026-11-08", "eve-2026-11-08", "eve-2026-11-13"),
            reminders.map { it.id },
        )

        val again = planServiceReminders(planning(true, signups = signups), schedule, ReminderContext(now, setOf(november), known))
        assertTrue(again.none { it is Reminder.MonthValidated })
    }

    @Test
    fun `rien n'est rappelé tant que le mois n'est pas validé, sauf les réponses manquantes`() {
        val signups = listOf(ServiceSignup(sunday8, "me", true))
        val reminders = planServiceReminders(planning(false, LocalDate(2026, 10, 30), signups), schedule, ReminderContext(now, emptySet(), known))
        assertEquals(
            listOf(Reminder.AnswersDue(november, missing = 8, answerBy = LocalDate(2026, 10, 30), at = LocalDateTime(2026, 10, 29, 18, 0))),
            reminders,
        )
    }

    @Test
    fun `les rappels passés sont abandonnés`() {
        val late = LocalDateTime(2026, 11, 7, 20, 0)
        val reminders = planServiceReminders(planning(true, signups = listOf(ServiceSignup(sunday8, "me", true))), schedule, ReminderContext(late, setOf(november), known))
        assertTrue(reminders.isEmpty())
    }

    @Test
    fun `la setlist publiée par un autre est annoncée avec ses chants, tant qu'elle n'est pas connue`() {
        val reminders = planServiceReminders(planning(false, signups = emptyList()), schedule, ReminderContext(now, emptySet(), emptySet()))
        assertEquals(listOf(Reminder.SetlistPublished(sunday8, listOf("À toi la gloire"), now)), reminders)
        assertEquals("setlist-2026-11-08", reminders.single().id)

        val again = planServiceReminders(planning(false, signups = emptyList()), schedule, ReminderContext(now, emptySet(), setOf(sunday8)))
        assertTrue(again.isEmpty())
    }

    @Test
    fun `ni ma propre setlist ni celle d'un service passé ne sont annoncées`() {
        val mine = SetlistSchedule(schedule.weeks.map { it.copy(setlist = it.setlist.copy(publisherId = "me")) }, 0)
        assertTrue(planServiceReminders(planning(false, signups = emptyList()), mine, ReminderContext(now, emptySet(), emptySet())).isEmpty())

        val afterService = LocalDateTime(2026, 11, 9, 8, 0)
        assertTrue(planServiceReminders(planning(false, signups = emptyList()), schedule, ReminderContext(afterService, emptySet(), emptySet())).isEmpty())
    }

    @Test
    fun `le jour du service, la setlist publiée le matin même est encore annoncée`() {
        val thatMorning = LocalDateTime(2026, 11, 8, 7, 0)
        val reminders = planServiceReminders(planning(false, signups = emptyList()), schedule, ReminderContext(thatMorning, emptySet(), emptySet()))
        assertEquals(listOf(sunday8), reminders.filterIsInstance<Reminder.SetlistPublished>().map { it.serviceDate })
    }

    @Test
    fun `les setlists à venir sont celles du jour et d'après`() {
        assertEquals(setOf(sunday8), schedule.setlistsAhead(sunday8))
        assertTrue(schedule.setlistsAhead(LocalDate(2026, 11, 9)).isEmpty())
    }
}
