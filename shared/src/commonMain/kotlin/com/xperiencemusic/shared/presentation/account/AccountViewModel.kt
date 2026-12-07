package com.xperiencemusic.shared.presentation.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xperiencemusic.shared.domain.model.DomainError
import com.xperiencemusic.shared.domain.model.DomainResult
import com.xperiencemusic.shared.domain.model.Member
import com.xperiencemusic.shared.domain.usecase.ChangeAvatarUseCase
import com.xperiencemusic.shared.domain.usecase.DeleteAccountUseCase
import com.xperiencemusic.shared.domain.usecase.ObserveCurrentMemberUseCase
import com.xperiencemusic.shared.domain.usecase.ObserveReviewQueueUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AccountViewModel(
    observeCurrentMember: ObserveCurrentMemberUseCase,
    observeReviewQueue: ObserveReviewQueueUseCase,
    private val changeAvatar: ChangeAvatarUseCase,
    private val deleteAccount: DeleteAccountUseCase,
) : ViewModel() {
    private val action = MutableStateFlow(Action())

    /** What waits for the reviewer, as on the Progress tab; nothing for everyone else. */
    private val base = combine(observeCurrentMember(), observeReviewQueue()) { member, queue ->
        deriveAccountState(member).copy(toReviewCount = queue.toReview, toValidateCount = queue.toValidate)
    }

    val state: StateFlow<AccountUiState> = combine(base, action) { state, act ->
        state.copy(
            isSaving = act.isSaving,
            isConfirmingDeletion = act.isConfirmingDeletion,
            isDeleting = act.isDeleting,
            error = act.error,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AccountUiState())

    fun onEvent(event: AccountEvent) {
        when (event) {
            is AccountEvent.PresetChosen -> save { changeAvatar.choosePreset(event.preset) }
            is AccountEvent.PhotoPicked -> {
                val jpeg = event.jpeg
                if (jpeg == null) action.update { it.copy(error = AccountError.PHOTO_UNREADABLE) } else save { changeAvatar.usePhoto(jpeg) }
            }
            AccountEvent.RemoveAvatarClicked -> save { changeAvatar.remove() }
            AccountEvent.ErrorShown -> action.update { it.copy(error = null) }
            AccountEvent.DeleteAccountClicked -> action.update { it.copy(isConfirmingDeletion = true) }
            AccountEvent.DeleteAccountDismissed -> action.update { it.copy(isConfirmingDeletion = false) }
            AccountEvent.DeleteAccountConfirmed -> delete()
        }
    }

    private fun save(block: suspend () -> DomainResult<Member>) {
        if (action.value.isSaving) return
        action.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = block()
            action.update { it.copy(isSaving = false, error = AccountError.SAVE_FAILED.takeIf { result is DomainResult.Failure }) }
        }
    }

    /** On success the session ends and the app leaves this screen on its own. */
    private fun delete() {
        if (action.value.isDeleting) return
        action.update { it.copy(isConfirmingDeletion = false, isDeleting = true) }
        viewModelScope.launch {
            val result = deleteAccount()
            val error = (result as? DomainResult.Failure)?.error?.let { failure ->
                when (failure) {
                    DomainError.LAST_SUPER_ADMIN -> AccountError.LAST_SUPER_ADMIN
                    DomainError.NETWORK -> AccountError.DELETE_OFFLINE
                    else -> AccountError.DELETE_FAILED
                }
            }
            action.update { it.copy(isDeleting = false, error = error) }
        }
    }

    private data class Action(
        val isSaving: Boolean = false,
        val isConfirmingDeletion: Boolean = false,
        val isDeleting: Boolean = false,
        val error: AccountError? = null,
    )
}
