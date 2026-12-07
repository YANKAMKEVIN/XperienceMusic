package com.xperiencemusic.shared.presentation.signin

import com.xperiencemusic.shared.domain.model.AppEnvironment
import com.xperiencemusic.shared.domain.model.ReviewerAccount
import com.xperiencemusic.shared.domain.model.SessionState
import com.xperiencemusic.shared.domain.usecase.RequestSignInCodeUseCase
import com.xperiencemusic.shared.domain.usecase.SignInLinkInbox
import com.xperiencemusic.shared.domain.usecase.SignInWithPasswordUseCase
import com.xperiencemusic.shared.domain.usecase.VerifySignInCodeUseCase
import com.xperiencemusic.shared.fakes.FakeSessionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class SignInViewModelTest {
    private val sessions = FakeSessionRepository()
    private val links = SignInLinkInbox()
    private lateinit var viewModel: SignInViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = SignInViewModel(
            RequestSignInCodeUseCase(sessions),
            VerifySignInCodeUseCase(sessions),
            SignInWithPasswordUseCase(sessions),
            AppEnvironment(isDemo = true, demoCode = "123456"),
            links,
        )
    }

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `le parcours e-mail puis code connecte le membre`() = runTest {
        viewModel.onEvent(SignInEvent.EmailChanged("Grace@Band.fr"))
        viewModel.onEvent(SignInEvent.SubmitClicked)
        assertEquals(SignInStep.CODE, viewModel.state.value.step)
        assertEquals("grace@band.fr", viewModel.state.value.email)

        viewModel.onEvent(SignInEvent.CodeChanged("12a3 4567"))
        assertEquals("123456", viewModel.state.value.code)
        viewModel.onEvent(SignInEvent.SubmitClicked)
        assertEquals(SessionState.NeedsProfile("grace@band.fr"), sessions.state.value)
    }

    @Test
    fun `le lien de l'e-mail remplit le code et connecte directement`() = runTest {
        links.receive("xperiencemusic://connexion?email=grace%40band.fr&code=123456")
        assertEquals(SessionState.NeedsProfile("grace@band.fr"), sessions.state.value)
        assertEquals("123456", viewModel.state.value.code)
        assertNull(links.link.value, "the link is used once")
    }

    @Test
    fun `un mauvais code affiche une erreur qui disparaît à la saisie`() = runTest {
        viewModel.onEvent(SignInEvent.EmailChanged("g@b.fr"))
        viewModel.onEvent(SignInEvent.SubmitClicked)
        viewModel.onEvent(SignInEvent.CodeChanged("000000"))
        viewModel.onEvent(SignInEvent.SubmitClicked)
        assertEquals(SignInError.INVALID_CODE, viewModel.state.value.error)
        assertEquals("", viewModel.state.value.code, "the refused code is cleared")
        viewModel.onEvent(SignInEvent.CodeChanged("1"))
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun `une panne inattendue n'est pas présentée comme un problème de connexion`() = runTest {
        sessions.failure = IllegalStateException("unexpected answer")
        viewModel.onEvent(SignInEvent.EmailChanged("g@b.fr"))
        viewModel.onEvent(SignInEvent.SubmitClicked)
        assertEquals(SignInError.UNKNOWN, viewModel.state.value.error)

        sessions.failure = kotlinx.io.IOException("offline")
        viewModel.onEvent(SignInEvent.SubmitClicked)
        assertEquals(SignInError.NETWORK, viewModel.state.value.error)
    }

    @Test
    fun `la flèche sans adresse explique quoi faire`() = runTest {
        viewModel.onEvent(SignInEvent.SubmitClicked)
        assertEquals(SignInError.EMPTY_EMAIL, viewModel.state.value.error)
        assertEquals(SignInStep.EMAIL, viewModel.state.value.step)
    }

    @Test
    fun `un nouveau code se demande après le délai d'attente`() = runTest {
        viewModel.onEvent(SignInEvent.EmailChanged("g@b.fr"))
        viewModel.onEvent(SignInEvent.SubmitClicked)
        assertEquals(SignInUiState.RESEND_DELAY_SECONDS, viewModel.state.value.resendInSeconds)
        assertFalse(viewModel.state.value.canResend)

        advanceTimeBy(SignInUiState.RESEND_DELAY_SECONDS * 1_000L + 1)
        assertTrue(viewModel.state.value.canResend)
        viewModel.onEvent(SignInEvent.CodeChanged("12"))
        viewModel.onEvent(SignInEvent.ResendCodeClicked)
        assertTrue(viewModel.state.value.codeResent)
        assertEquals("", viewModel.state.value.code)
        assertEquals(SignInUiState.RESEND_DELAY_SECONDS, viewModel.state.value.resendInSeconds)
    }

    @Test
    fun `changer d'adresse revient à l'étape e-mail`() = runTest {
        viewModel.onEvent(SignInEvent.EmailChanged("g@b.fr"))
        viewModel.onEvent(SignInEvent.SubmitClicked)
        viewModel.onEvent(SignInEvent.ChangeEmailClicked)
        assertEquals(SignInStep.EMAIL, viewModel.state.value.step)
        assertEquals("123456", viewModel.state.value.demoCode)
    }

    @Test
    fun `le compte des stores demande un mot de passe au lieu d'envoyer un code`() = runTest {
        viewModel.onEvent(SignInEvent.EmailChanged("  Revue-Stores@XperienceMusic.app "))
        viewModel.onEvent(SignInEvent.SubmitClicked)
        assertEquals(SignInStep.PASSWORD, viewModel.state.value.step)
        assertEquals(ReviewerAccount.EMAIL, viewModel.state.value.email)
        assertEquals(emptyList(), sessions.requestedCodes, "no e-mail is sent to the reviewers' account")

        assertFalse(viewModel.state.value.canSubmit, "an empty password cannot be sent")
        viewModel.onEvent(SignInEvent.PasswordChanged("bon-mot-de-passe"))
        viewModel.onEvent(SignInEvent.SubmitClicked)
        assertEquals(SessionState.NeedsProfile(ReviewerAccount.EMAIL), sessions.state.value)
    }

    @Test
    fun `un mauvais mot de passe est effacé et signalé`() = runTest {
        viewModel.onEvent(SignInEvent.EmailChanged(ReviewerAccount.EMAIL))
        viewModel.onEvent(SignInEvent.SubmitClicked)
        viewModel.onEvent(SignInEvent.PasswordChanged("faux"))
        viewModel.onEvent(SignInEvent.SubmitClicked)
        assertEquals(SignInError.INVALID_PASSWORD, viewModel.state.value.error)
        assertEquals("", viewModel.state.value.password)
        assertEquals(SessionState.SignedOut, sessions.state.value)
        viewModel.onEvent(SignInEvent.PasswordChanged("b"))
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun `revenir à l'e-mail oublie le mot de passe`() = runTest {
        viewModel.onEvent(SignInEvent.EmailChanged(ReviewerAccount.EMAIL))
        viewModel.onEvent(SignInEvent.SubmitClicked)
        viewModel.onEvent(SignInEvent.PasswordChanged("bon-mot-de-passe"))
        viewModel.onEvent(SignInEvent.ChangeEmailClicked)
        assertEquals(SignInStep.EMAIL, viewModel.state.value.step)
        assertEquals("", viewModel.state.value.password)
    }
}
