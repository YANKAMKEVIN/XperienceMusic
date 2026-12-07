package com.xperiencemusic.shared.domain.usecase

import com.xperiencemusic.shared.domain.model.DomainError
import com.xperiencemusic.shared.domain.model.DomainResult
import com.xperiencemusic.shared.domain.model.ReviewerAccount
import com.xperiencemusic.shared.domain.repository.SessionRepository

/** Only for [ReviewerAccount]: any other address is refused before reaching the server. */
class SignInWithPasswordUseCase(private val sessions: SessionRepository) {
    suspend operator fun invoke(email: String, password: String): DomainResult<Unit> {
        if (!ReviewerAccount.matches(email)) return DomainResult.Failure(DomainError.INVALID_INPUT)
        if (password.isEmpty()) return DomainResult.Failure(DomainError.INVALID_CREDENTIALS)
        return runRemote { sessions.signInWithPassword(ReviewerAccount.EMAIL, password) }
    }
}
