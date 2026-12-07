package com.xperiencemusic.shared.data.repository

import com.xperiencemusic.shared.domain.repository.AccountDeletion
import com.xperiencemusic.shared.domain.repository.SessionRepository

/** The demo has no server: deleting the account just ends the session. */
class InMemoryAccountDeletion(private val sessions: SessionRepository) : AccountDeletion {
    override suspend fun deleteMyAccount(memberId: String) = sessions.signOut()
}
