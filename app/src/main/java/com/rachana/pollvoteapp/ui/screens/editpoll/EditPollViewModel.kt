package com.rachana.pollvoteapp.ui.screens.editpoll

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rachana.pollvoteapp.data.model.Poll
import com.rachana.pollvoteapp.data.model.PollCategory
import com.rachana.pollvoteapp.data.model.PollEdit
import com.rachana.pollvoteapp.data.model.PollStatus
import com.rachana.pollvoteapp.data.repository.AuthRepository
import com.rachana.pollvoteapp.data.repository.PollRepository
import com.rachana.pollvoteapp.domain.PollValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditPollUiState(
    val isLoading: Boolean = true,
    /** Set when the poll can't be edited (missing, not yours, or closed). */
    val blockedReason: String? = null,
    val original: Poll? = null,
    val title: String = "",
    val description: String = "",
    val category: PollCategory = PollCategory.GENERAL,
    val expiresAt: Long? = null,
    val titleError: String? = null,
    val descriptionError: String? = null,
    val expiryError: String? = null,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val isSaved: Boolean = false
) {
    val hasChanges get() = original != null && (
        title.trim() != original.title || description.trim() != original.description ||
            category != original.category || expiresAt != original.expiresAt
        )
}

/**
 * Edits a poll's descriptive fields. Options are deliberately not editable: changing them after
 * people have voted would silently change what those votes mean.
 */
class EditPollViewModel(
    private val pollId: String,
    private val pollRepository: PollRepository,
    private val authRepository: AuthRepository,
    private val clock: () -> Long = System::currentTimeMillis
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditPollUiState())
    val uiState: StateFlow<EditPollUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        _uiState.update { it.copy(isLoading = true, blockedReason = null) }
        viewModelScope.launch {
            val poll = try {
                pollRepository.observePoll(pollId).first()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, blockedReason = e.message ?: "Couldn't load this poll.") }
                return@launch
            }
            val blocked = when {
                poll == null -> "This poll no longer exists."
                !poll.isCreatedBy(authRepository.currentUserId) -> "Only the creator can edit this poll."
                poll.status(clock()) == PollStatus.CLOSED -> "Closed polls can't be edited."
                else -> null
            }
            _uiState.update {
                if (poll == null || blocked != null) {
                    it.copy(isLoading = false, blockedReason = blocked)
                } else {
                    it.copy(
                        isLoading = false,
                        original = poll,
                        title = poll.title,
                        description = poll.description,
                        category = poll.category,
                        expiresAt = poll.expiresAt
                    )
                }
            }
        }
    }

    fun onTitleChange(value: String) = _uiState.update { it.copy(title = value, titleError = null) }

    fun onDescriptionChange(value: String) = _uiState.update { it.copy(description = value, descriptionError = null) }

    fun onCategoryChange(category: PollCategory) = _uiState.update { it.copy(category = category) }

    fun onExpiryChange(expiresAt: Long?) = _uiState.update { it.copy(expiresAt = expiresAt, expiryError = null) }

    fun save() {
        val state = _uiState.value
        val original = state.original ?: return
        if (state.isSaving) return
        if (!state.hasChanges) {
            _uiState.update { it.copy(isSaved = true) }
            return
        }
        // An unchanged end time is kept even if it has passed; a new one must be in the future.
        val expiryChanged = state.expiresAt != original.expiresAt
        val validated = state.copy(
            titleError = PollValidator.validateTitle(state.title),
            descriptionError = PollValidator.validateDescription(state.description),
            expiryError = if (expiryChanged) PollValidator.validateExpiry(state.expiresAt, clock()) else null
        )
        if (validated.titleError != null || validated.descriptionError != null || validated.expiryError != null) {
            _uiState.value = validated
            return
        }
        _uiState.value = validated.copy(isSaving = true, errorMessage = null)
        viewModelScope.launch {
            pollRepository.updatePoll(pollId, PollEdit(state.title, state.description, state.category, state.expiresAt))
                .onSuccess { _uiState.update { it.copy(isSaving = false, isSaved = true) } }
                .onFailure { e -> _uiState.update { it.copy(isSaving = false, errorMessage = e.message) } }
        }
    }

    fun errorShown() = _uiState.update { it.copy(errorMessage = null) }
}
