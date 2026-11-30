package com.xperiencemusic.shared.presentation.week

import com.xperiencemusic.shared.domain.model.BandWeek
import com.xperiencemusic.shared.domain.model.Setlist
import com.xperiencemusic.shared.domain.model.SetlistSchedule
import com.xperiencemusic.shared.domain.model.WeeklySetlist
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WeekCurrentWeekTest {
    private val nov15 = LocalDate(2026, 11, 15)
    private val nov22 = LocalDate(2026, 11, 22)
    private val dec6 = LocalDate(2026, 12, 6)
    private val dec13 = LocalDate(2026, 12, 13)

    private fun week(service: LocalDate) =
        WeeklySetlist(Setlist(service.toString(), service.minus(DatePeriod(days = 5)), service, emptyList(), null, "x"), emptyList())

    private fun state(today: LocalDate, vararg services: LocalDate, selected: LocalDate? = null) =
        deriveWeekState(
            SetlistSchedule.of(services.map(::week), today),
            selected,
            null,
            comingService = BandWeek.startingFrom(today).serviceDate,
        )

    @Test
    fun `sans setlist pour le prochain dimanche, la semaine est vide au lieu de montrer une ancienne`() {
        // Kevin, 30 November: the Week tab still showed the setlist of 15 November.
        val state = state(today = LocalDate(2026, 11, 30), nov15, nov22)
        assertNull(state.setlist)
        assertEquals(BandWeek(LocalDate(2026, 12, 1), dec6), state.shownWeek)
        assertEquals(listOf(nov15, nov22, dec6), state.weeks.map { it.serviceDate })
        assertEquals(listOf(WeekTiming.PAST, WeekTiming.PAST, WeekTiming.CURRENT), state.weeks.map { it.timing })
        assertEquals(listOf(false, false, true), state.weeks.map { it.isSelected })
    }

    @Test
    fun `les semaines passées restent lisibles d'un appui`() {
        val state = state(today = LocalDate(2026, 11, 30), nov15, nov22, selected = nov15)
        assertEquals(nov15, state.setlist?.serviceDate)
        assertEquals(WeekTiming.PAST, state.setlist?.timing)
        assertEquals(BandWeek(LocalDate(2026, 11, 10), nov15), state.shownWeek)
    }

    @Test
    fun `la setlist du prochain dimanche est la semaine en cours`() {
        val state = state(today = LocalDate(2026, 11, 17), nov15, nov22)
        assertEquals(nov22, state.setlist?.serviceDate)
        assertEquals(WeekTiming.CURRENT, state.setlist?.timing)
        assertEquals(listOf(nov15, nov22), state.weeks.map { it.serviceDate })
    }

    @Test
    fun `le dimanche même, sa setlist reste celle de la semaine`() {
        val state = state(today = nov22, nov15, nov22)
        assertEquals(nov22, state.setlist?.serviceDate)
        assertEquals(WeekTiming.CURRENT, state.setlist?.timing)
    }

    @Test
    fun `une setlist envoyée en avance ne remplace pas la semaine en cours vide`() {
        val state = state(today = LocalDate(2026, 11, 30), nov22, dec13)
        assertNull(state.setlist)
        assertEquals(listOf(nov22, dec6, dec13), state.weeks.map { it.serviceDate })
        assertEquals(listOf(WeekTiming.PAST, WeekTiming.CURRENT, WeekTiming.AHEAD), state.weeks.map { it.timing })
    }

    @Test
    fun `rien de publié, ni onglets ni dates`() {
        val state = state(today = LocalDate(2026, 11, 30))
        assertEquals(emptyList(), state.weeks)
        assertNull(state.setlist)
        assertNull(state.shownWeek)
    }
}
