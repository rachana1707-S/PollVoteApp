package com.rachana.pollvoteapp.ui.screens.createpoll

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rachana.pollvoteapp.data.model.NewPoll
import com.rachana.pollvoteapp.data.model.PollCategory
import com.rachana.pollvoteapp.data.model.PollVisibility
import com.rachana.pollvoteapp.data.repository.AuthRepository
import com.rachana.pollvoteapp.data.repository.PollRepository
import com.rachana.pollvoteapp.domain.PollValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** An option row in the form. [key] keeps list items stable while options are added/removed. */
data class OptionInput(val key: Long, val text: String = "", val error: String? = null)

data class CreatePollUiState(
    val title: String = "",
    val description: String = "",
    val category: PollCategory = PollCategory.GENERAL,
    val options: List<OptionInput> = listOf(OptionInput(0), OptionInput(1)),
    val expiresAt: Long? = null,
    val visibility: PollVisibility = PollVisibility.PUBLIC,
    val titleError: String? = null,
    val descriptionError: String? = null,
    val optionsError: String? = null,
    val expiryError: String? = null,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    /** Set once the poll is saved; the screen navigates to it. */
    val createdPollId: String? = null
) {
    val canAddOption get() = options.size < PollValidator.MAX_OPTIONS
    val canRemoveOption get() = options.size > PollValidator.MIN_OPTIONS
}

class CreatePollViewModel(
    private val pollRepository: PollRepository,
    private val authRepository: AuthRepository,
    private val clock: () -> Long = System::currentTimeMillis
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreatePollUiState())
    val uiState: StateFlow<CreatePollUiState> = _uiState.asStateFlow()
    private var nextKey = 2L

    fun onTitleChange(value: String) = _uiState.update { it.copy(title = value, titleError = null) }

    fun onDescriptionChange(value: String) =
        _uiState.update { it.copy(description = value, descriptionError = null) }

    fun onCategoryChange(category: PollCategory) = _uiState.update { it.copy(category = category) }

    fun onVisibilityChange(visibility: PollVisibility) = _uiState.update { it.copy(visibility = visibility) }

    fun onExpiryChange(expiresAt: Long?) = _uiState.update { it.copy(expiresAt = expiresAt, expiryError = null) }

    fun onOptionChange(key: Long, text: String) = _uiState.update { state ->
        state.copy(
            options = state.options.map { if (it.key == key) it.copy(text = text, error = null) else it },
            optionsError = null
        )
    }

    fun addOption() = _uiState.update {
        if (it.canAddOption) it.copy(options = it.options + OptionInput(nextKey++), optionsError = null) else it
    }

    fun removeOption(key: Long) = _uiState.update { state ->
        if (state.canRemoveOption) state.copy(options = state.options.filterNot { it.key == key }) else state
    }

    fun publish() {
        val state = _uiState.value
        if (state.isSaving) return

        val userId = authRepository.currentUserId
        if (userId == null) {
            _uiState.update { it.copy(errorMessage = "Your session has expired. Please sign in again.") }
            return
        }

        val optionErrors = PollValidator.validateOptions(state.options.map { it.text })
        val validated = state.copy(
            titleError = PollValidator.validateTitle(state.title),
            descriptionError = PollValidator.validateDescription(state.description),
            expiryError = PollValidator.validateExpiry(state.expiresAt, clock()),
            optionsError = optionErrors.listError,
            options = state.options.mapIndexed { i, option -> option.copy(error = optionErrors.perOption[i]) }
        )
        val hasErrors = validated.titleError != null || validated.descriptionError != null ||
            validated.expiryError != null || optionErrors.hasErrors
        if (hasErrors) {
            _uiState.value = validated
            return
        }

        _uiState.value = validated.copy(isSaving = true, errorMessage = null)
        val newPoll = NewPoll(
            title = state.title,
            description = state.description,
            category = state.category,
            options = PollValidator.cleanOptions(state.options.map { it.text }),
            expiresAt = state.expiresAt,
            visibility = state.visibility
        )
        viewModelScope.launch {
            val creatorName = authRepository.currentUserName.trim().take(40)
            pollRepository.createPoll(newPoll, userId, creatorName)
                .onSuccess { id -> _uiState.update { it.copy(isSaving = false, createdPollId = id) } }
                .onFailure { e -> _uiState.update { it.copy(isSaving = false, errorMessage = e.message) } }
        }
    }

    fun errorShown() = _uiState.update { it.copy(errorMessage = null) }
}
