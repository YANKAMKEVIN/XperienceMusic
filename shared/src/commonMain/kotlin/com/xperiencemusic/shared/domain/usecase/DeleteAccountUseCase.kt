package com.xperiencemusic.shared.domain.usecase

import com.xperiencemusic.shared.domain.model.DomainError
import com.xperiencemusic.shared.domain.model.DomainResult
import com.xperiencemusic.shared.domain.repository.AccountDeletion
import com.xperiencemusic.shared.domain.repository.LocalDataStore
import com.xperiencemusic.shared.domain.repository.SessionRepository

/**
 * The member leaves for good: their data on the server, then everything kept on the phone. The
 * phone is only wiped once the server confirmed, so a failure leaves the member signed in, able to
 * try again.
 */
class DeleteAccountUseCase(
    private val sessions: SessionRepository,
    private val deletion: AccountDeletion,
    private val localData: LocalDataStore,
) {
    suspend operator fun invoke(): DomainResult<Unit> {
        val me = sessions.currentMember() ?: return DomainResult.Failure(DomainError.NOT_SIGNED_IN)
        val result = runRemote { deletion.deleteMyAccount(me.id) }
        if (result is DomainResult.Success) localData.clearAll()
        return result
    }
}
