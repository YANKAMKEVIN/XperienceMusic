package com.xperiencemusic.shared.data.local

import com.xperiencemusic.shared.fakes.FakeFileStore
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FileKnownSetlistsStoreTest {
    private val files = FakeFileStore()
    private val store = FileKnownSetlistsStore(files)

    @Test
    fun aPhoneThatNeverLookedKnowsNothingYet() {
        assertNull(store.load())
    }

    @Test
    fun whatWasSavedIsReadBackEvenWhenEmpty() {
        store.save(emptySet())
        assertEquals(emptySet(), store.load())

        val dates = setOf(LocalDate(2026, 11, 15), LocalDate(2026, 11, 8))
        store.save(dates)
        assertEquals(dates, FileKnownSetlistsStore(files).load())
    }

    @Test
    fun aDamagedLineIsSkipped() {
        files.writeText("reminders/setlists.txt", "2026-11-08\nnonsense\n")
        assertEquals(setOf(LocalDate(2026, 11, 8)), store.load())
    }

    @Test
    fun signingOutForgetsThemWithTheAnnouncedMonths() {
        store.save(setOf(LocalDate(2026, 11, 8)))
        files.delete(FileAnnouncedMonthsStore.DIRECTORY)
        assertNull(store.load())
    }
}
