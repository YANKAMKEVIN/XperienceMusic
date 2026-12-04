package com.xperiencemusic.shared.data.local

import com.xperiencemusic.shared.domain.repository.FileStore
import com.xperiencemusic.shared.domain.repository.KnownSetlistsStore
import kotlinx.datetime.LocalDate

/** Next to the announced months, so signing out forgets both (see [DeviceDataStore]). */
class FileKnownSetlistsStore(private val files: FileStore) : KnownSetlistsStore {
    override fun load(): Set<LocalDate>? =
        files.readText(PATH)?.lines()?.mapNotNull { runCatching { LocalDate.parse(it.trim()) }.getOrNull() }?.toSet()

    override fun save(serviceDates: Set<LocalDate>) = files.writeText(PATH, serviceDates.sorted().joinToString("\n"))

    private companion object {
        const val PATH = "${FileAnnouncedMonthsStore.DIRECTORY}/setlists.txt"
    }
}
