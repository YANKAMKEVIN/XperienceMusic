package com.xperiencemusic.shared.domain.usecase

import com.xperiencemusic.shared.domain.repository.PushRegistration
import com.xperiencemusic.shared.domain.repository.PushTokenSource
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.cancellation.CancellationException

/**
 * Tells the server which phone the signed-in member is on, so it can send notifications there. Run at
 * each start and whenever the phone gets a new identifier. A failure changes nothing for the member:
 * it is tried again at the next start.
 */
class SyncPushTokenUseCase(
    private val source: PushTokenSource,
    private val registration: PushRegistration,
) {
    suspend operator fun invoke() {
        val token = try {
            source.currentToken()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        } ?: return
        try {
            registration.register(token, source.platform)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Offline or not signed in yet: nothing to undo.
        }
    }
}

/**
 * Before signing out: the phone stops receiving this member's notifications. Quick and best effort,
 * so that signing out never waits for a dead network; a phone left registered simply changes owner
 * when someone else signs in on it.
 */
class ForgetPushTokenUseCase(
    private val source: PushTokenSource,
    private val registration: PushRegistration,
) {
    suspend operator fun invoke() {
        withTimeoutOrNull(FORGET_TIMEOUT_MILLIS) {
            try {
                source.currentToken()?.let { registration.forget(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // See above.
            }
        }
    }

    private companion object {
        const val FORGET_TIMEOUT_MILLIS = 3_000L
    }
}
