package com.xperiencemusic.shared.domain.usecase

import com.xperiencemusic.shared.domain.model.DomainError
import com.xperiencemusic.shared.domain.model.DomainException
import com.xperiencemusic.shared.domain.model.DomainResult
import com.xperiencemusic.shared.domain.model.SessionState
import com.xperiencemusic.shared.domain.repository.AccountDeletion
import com.xperiencemusic.shared.domain.repository.LocalDataStore
import com.xperiencemusic.shared.fakes.FakeSessionRepository
import com.xperiencemusic.shared.fakes.member
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DeleteAccountUseCaseTest {
    private val sessions = FakeSessionRepository(member())
    private var wipes = 0
    private var failure: Exception? = null
    private val deleted = mutableListOf<String>()

    private val deletion = AccountDeletion { memberId ->
        failure?.let { throw it }
        deleted += memberId
        sessions.state.value = SessionState.SignedOut
    }

    private val deleteAccount = DeleteAccountUseCase(sessions, deletion, LocalDataStore { wipes++ })

    @Test
    fun `le compte du membre est supprimé puis le téléphone est vidé`() = runTest {
        assertEquals(DomainResult.Success(Unit), deleteAccount())
        assertEquals(listOf("me"), deleted)
        assertEquals(1, wipes)
        assertEquals(SessionState.SignedOut, sessions.state.value)
    }

    @Test
    fun `le dernier super admin est refusé et garde tout`() = runTest {
        failure = DomainException(DomainError.LAST_SUPER_ADMIN)
        assertEquals(DomainResult.Failure(DomainError.LAST_SUPER_ADMIN), deleteAccount())
        assertEquals(0, wipes)
        assertTrue(sessions.state.value is SessionState.Ready)
    }

    @Test
    fun `sans réseau rien n'est effacé sur le téléphone`() = runTest {
        failure = IOException("offline")
        assertEquals(DomainResult.Failure(DomainError.NETWORK), deleteAccount())
        assertEquals(0, wipes)
    }

    @Test
    fun `personne de connecté, rien à supprimer`() = runTest {
        sessions.state.value = SessionState.SignedOut
        assertEquals(DomainResult.Failure(DomainError.NOT_SIGNED_IN), deleteAccount())
        assertTrue(deleted.isEmpty())
    }
}
