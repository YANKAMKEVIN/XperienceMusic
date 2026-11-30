package com.xperiencemusic.shared.presentation.week

import com.xperiencemusic.shared.domain.model.BandWeek
import com.xperiencemusic.shared.domain.model.SetlistSchedule
import com.xperiencemusic.shared.domain.model.WeeklySetlist
import com.xperiencemusic.shared.domain.model.monthStart
import com.xperiencemusic.shared.domain.model.serviceKind
import com.xperiencemusic.shared.domain.usecase.Planning
import com.xperiencemusic.shared.presentation.common.shortLabel
import kotlinx.datetime.LocalDate

/**
 * The weeks as tabs, and the one to show: [selected] when it is still kept, the week of
 * [comingService] otherwise (the band week, its Sunday today or ahead).
 *
 * The week of [comingService] always has its tab once anything was published: with no setlist for
 * it yet, it is shown empty ("Pas encore de setlist") rather than an older setlist, which members
 * took for this week's. Past weeks stay one tap away in the row of weeks.
 * [playingRecordingPath] marks the song whose reference is playing.
 */
fun deriveWeekState(
    schedule: SetlistSchedule,
    selected: LocalDate?,
    playingRecordingPath: String?,
    comingService: LocalDate,
): WeekUiState {
    val published = schedule.weeks.associateBy { it.setlist.serviceDate }
    val dates = if (published.isEmpty()) emptyList() else (published.keys + comingService).sorted()
    val shown = selected?.takeIf { it in published } ?: comingService
    fun timingOf(date: LocalDate) = when {
        date < comingService -> WeekTiming.PAST
        date == comingService -> WeekTiming.CURRENT
        else -> WeekTiming.AHEAD
    }
    return WeekUiState(
        isLoading = false,
        weeks = dates.map { date -> WeekTabUi(serviceDate = date, timing = timingOf(date), isSelected = date == shown) },
        setlist = published[shown]?.toUi(timingOf(shown), playingRecordingPath),
        shownWeek = if (dates.isEmpty()) {
            null
        } else {
            published[shown]?.let { BandWeek(it.setlist.rehearsalDate, shown) } ?: BandWeek.startingFrom(shown)
        },
    )
}

private fun WeeklySetlist.toUi(timing: WeekTiming, playingRecordingPath: String?) = WeekSetlistUi(
    serviceDate = setlist.serviceDate,
    timing = timing,
    rehearsalDate = setlist.rehearsalDate,
    message = setlist.message?.takeIf { it.isNotBlank() },
    publishedBy = setlist.publishedBy,
    songs = songs.mapIndexed { index, song ->
        val reference = song.referenceRecording
        WeekSongUi(
            id = song.id,
            position = index + 1,
            title = song.title,
            keyLabel = song.key.shortLabel(),
            hasReference = reference != null,
            isPlaying = reference != null && reference.audioPath == playingRecordingPath,
        )
    },
)

/**
 * The services the signed-in member said "je sers" for, from [today] to the Sunday of the band week
 * (the Friday drops out once it is behind). Confirmed once every month concerned is validated.
 */
fun deriveServingThisWeek(planning: Planning, today: LocalDate): ServingThisWeekUi? {
    val myId = planning.me?.id ?: return null
    val sunday = BandWeek.startingFrom(today).serviceDate
    val dates = planning.signups
        .filter { it.memberId == myId && it.serves && it.serviceDate in today..sunday && it.serviceDate.serviceKind() != null }
        .map { it.serviceDate }
        .distinct()
        .sorted()
    if (dates.isEmpty()) return null
    val validated = planning.months.filter { it.isValidated }.map { it.monthStart }.toSet()
    return ServingThisWeekUi(dates, isConfirmed = dates.all { it.monthStart() in validated })
}
