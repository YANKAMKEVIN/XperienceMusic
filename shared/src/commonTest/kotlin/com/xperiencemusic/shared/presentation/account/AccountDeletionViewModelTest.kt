package com.xperiencemusic.shared.presentation.account

import com.xperiencemusic.shared.data.repository.InMemoryAvatarStorage
import com.xperiencemusic.shared.data.repository.InMemoryGrowthRepository
import com.xperiencemusic.shared.data.repository.InMemoryMembersRepository
import com.xperiencemusic.shared.data.repository.InMemoryVoiceSubmissionRepository
import com.xperiencemusic.shared.domain.model.DomainError
import com.xperiencemusic.shared.domain.model.DomainException
import com.xperiencemusic.shared.domain.model.SessionState
import com.xperiencemusic.shared.domain.repository.AccountDeletion
import com.xperiencemusic.shared.domain.repository.DateProvider
import com.xperiencemusic.shared.domain.repository.LocalDataStore
import com.xperiencemusic.shared.domain.usecase.ChangeAvatarUseCase
import com.xperiencemusic.shared.domain.usecase.DeleteAccountUseCase
import com.xperiencemusic.shared.domain.usecase.ObserveCurrentMemberUseCase
import com.xperiencemusic.shared.domain.usecase.ObserveReviewQueueUseCase
import com.xperiencemusic.shared.fakes.FakeSessionRepository
import com.xperiencemusic.shared.fakes.member
import com.xperiencemusic.shared.fakes.songRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.io.IOException
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AccountDeletionViewModelTest {
    private val sessions = FakeSessionRepository(member())
    private var failure: Exception? = null
    private var gate: CompletableDeferred<Unit>? = null
    private var calls = 0

    private val deletion = AccountDeletion {
        calls++
        gate?.await()
        failure?.let { throw it }
        sessions.state.value = SessionState.SignedOut
    }

    private lateinit var viewModel: AccountViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val today = DateProvider { LocalDate(2026, 12, 7) }
        val currentMember = ObserveCurrentMemberUseCase(sessions)
        viewModel = AccountViewModel(
            currentMember,
            ObserveReviewQueueUseCase(
                currentMember,
                InMemoryVoiceSubmissionRepository(sessions, songRepository(), today, emptyList()),
                InMemoryGrowthRepository(sessions, InMemoryMembersRepository(sessions), today, emptyList(), emptyList()),
            ),
            ChangeAvatarUseCase(sessions, InMemoryAvatarStorage()),
            DeleteAccountUseCase(sessions, deletion, LocalDataStore {}),
        )
    }

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `supprimer demande confirmation, et annuler ne supprime rien`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        viewModel.onEvent(AccountEvent.DeleteAccountClicked)
        assertTrue(viewModel.state.value.isConfirmingDeletion)

        viewModel.onEvent(AccountEvent.DeleteAccountDismissed)
        assertFalse(viewModel.state.value.isConfirmingDeletion)
        assertEquals(0, calls)
    }

    @Test
    fun `confirmer supprime une seule fois, même touché deux fois`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        gate = CompletableDeferred()
        viewModel.onEvent(AccountEvent.DeleteAccountClicked)
        viewModel.onEvent(AccountEvent.DeleteAccountConfirmed)
        viewModel.onEvent(AccountEvent.DeleteAccountConfirmed)
        assertTrue(viewModel.state.value.isDeleting)
        assertFalse(viewModel.state.value.isConfirmingDeletion)

        gate!!.complete(Unit)
        assertEquals(1, calls)
        assertEquals(SessionState.SignedOut, sessions.state.value)
    }

    @Test
    fun `chaque refus a son message`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        val cases = listOf(
            DomainException(DomainError.LAST_SUPER_ADMIN) to AccountError.LAST_SUPER_ADMIN,
            IOException("offline") to AccountError.DELETE_OFFLINE,
            DomainException(DomainError.UNKNOWN) to AccountError.DELETE_FAILED,
        )
        cases.forEach { (thrown, shown) ->
            failure = thrown
            viewModel.onEvent(AccountEvent.DeleteAccountConfirmed)
            assertEquals(shown, viewModel.state.value.error)
            assertFalse(viewModel.state.value.isDeleting)
            viewModel.onEvent(AccountEvent.ErrorShown)
            assertNull(viewModel.state.value.error)
        }
        assertTrue(sessions.state.value is SessionState.Ready)
    }
}
