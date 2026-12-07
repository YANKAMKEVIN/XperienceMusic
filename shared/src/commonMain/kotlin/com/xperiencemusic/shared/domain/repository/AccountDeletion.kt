package com.xperiencemusic.shared.domain.repository

/** Deleting the signed-in member's account, required by the app stores. */
fun interface AccountDeletion {
    /**
     * Erases on the server everything [memberId] owns (their files included), then their sign-in
     * account, and ends the session. Throws when the server refuses or cannot be reached; called
     * again after a failure, it picks up where it stopped.
     */
    suspend fun deleteMyAccount(memberId: String)
}
