package com.xperiencemusic.shared.data.seed

import com.xperiencemusic.music.chart.ChordChart
import com.xperiencemusic.shared.data.repository.InMemorySessionRepository
import com.xperiencemusic.shared.domain.model.ExerciseStatus
import com.xperiencemusic.shared.domain.model.practiceStreak
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** The demo is the store's shop window: every screen it fills must look like real use. */
class DemoContentTest {
    private val today = LocalDate(2026, 12, 7)
    private val songs = SampleSongs.all(today)

    @Test
    fun `chaque chant de démo a une grille sans accord inconnu`() {
        assertTrue(songs.size >= 6, "a library worth showing")
        songs.forEach { song ->
            val chart = assertNotNull(song.chart, "${song.title} has a chart")
            assertEquals(emptyList(), ChordChart.unknownChords(chart, song.key), song.title)
            assertTrue(chart.lines().count { it.startsWith("#") } >= 1, "${song.title} has sections")
        }
        assertEquals(songs.size, songs.map { it.id }.toSet().size, "ids are unique")
    }

    @Test
    fun `aucune donnée de test ne se voit dans la bibliothèque`() {
        songs.forEach { assertTrue("exemple" !in it.title.lowercase() && "test" !in it.title.lowercase(), it.title) }
    }

    @Test
    fun `les setlists ne citent que des chants qui existent, et ceux de la semaine se jouent`() {
        val ids = songs.associateBy { it.id }
        val setlists = SampleSetlist.around(today)
        setlists.flatMap { it.songIds }.forEach { assertTrue(it in ids, it) }
        setlists.first().songIds.forEach { assertTrue(ids.getValue(it).recordings.isNotEmpty(), "$it can be played") }
    }

    @Test
    fun `la personne qui essaie la démo a déjà une série et des objectifs validés`() {
        val me = InMemorySessionRepository.LOCAL_MEMBER_ID
        assertEquals(5, practiceStreak(SampleProgress.practiceDays(today).getValue(me), today))
        assertTrue(SampleProgress.statuses.getValue(me).values.all { it == ExerciseStatus.VALIDATED })
        val mine = SampleProgress.checks(today).filter { it.memberId == me }
        assertTrue(mine.any { it.objectiveId.startsWith("singer-c") } && mine.any { it.objectiveId.startsWith("singer-p") })
    }
}
