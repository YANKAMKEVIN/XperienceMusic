package com.xperiencemusic.shared.domain.repository

import kotlinx.datetime.LocalDate

/** The services whose setlist the member already knows about, kept on the phone. */
interface KnownSetlistsStore {
    /** Null until the phone has looked once: nothing is announced on that first look. */
    fun load(): Set<LocalDate>?

    fun save(serviceDates: Set<LocalDate>)
}
