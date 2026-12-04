package com.xperiencemusic.shared.domain.usecase

import com.xperiencemusic.shared.domain.model.SessionState
import com.xperiencemusic.shared.domain.repository.SetlistRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** What one background look at the server came to. */
enum class NewsCheck {
    /** The server answered and the phone's notifications follow it. */
    DONE,

    /** Nobody is signed in on this phone: there is nothing to look for. */
    NOBODY,

    /** The server could not be reached in time: worth another try before the next round. */
    UNREACHABLE,
}

/**
 * One look at the server while the app is closed: fetches the setlists, then lets
 * [SyncServiceRemindersUseCase] announce what is new. The phone asks on its own from time to time,
 * so a new setlist is told about without the app being opened, and without a push service.
 */
class CheckForNewsUseCase(
    private val observeSession: ObserveSessionUseCase,
    private val setlists: SetlistRepository,
    private val syncReminders: SyncServiceRemindersUseCase,
) {
    suspend operator fun invoke(patience: Duration = PATIENCE): NewsCheck =
        when (withTimeoutOrNull(patience) { observeSession().first { it !is SessionState.Loading } }) {
            is SessionState.Ready -> {
                val isAnnounced = hasFetchedSetlists() && withTimeoutOrNull(patience) { syncReminders().first() } != null
                if (isAnnounced) NewsCheck.DONE else NewsCheck.UNREACHABLE
            }
            null, SessionState.Unreachable -> NewsCheck.UNREACHABLE
            else -> NewsCheck.NOBODY
        }

    private suspend fun hasFetchedSetlists(): Boolean =
        try {
            setlists.refresh()
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }

    private companion object {
        val PATIENCE = 45.seconds
    }
}
