package com.rachana.pollvoteapp.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rachana.pollvoteapp.data.model.Participation
import com.rachana.pollvoteapp.data.model.Poll
import com.rachana.pollvoteapp.data.model.PollStatus
import com.rachana.pollvoteapp.data.model.User
import com.rachana.pollvoteapp.data.repository.AuthRepository
import com.rachana.pollvoteapp.data.repository.PollRepository
import com.rachana.pollvoteapp.data.repository.SettingsRepository
import com.rachana.pollvoteapp.data.repository.ThemeMode
import com.rachana.pollvoteapp.data.repository.UserRepository
import com.rachana.pollvoteapp.data.repository.VoteRepository
import com.rachana.pollvoteapp.domain.ProfileValidator
import com.rachana.pollvoteapp.utils.LoadState
import com.rachana.pollvoteapp.utils.asLoadState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileStats(
    val pollsCreated: Int = 0,
    val activePolls: Int = 0,
    val votesSubmitted: Int = 0,
    /** Total votes received across all of the user's polls. */
    val votesReceived: Long = 0
)

/** Edit-profile dialog state; null when the dialog is closed. */
data class ProfileEditState(
    val displayName: String,
    val bio: String,
    val nameError: String? = null,
    val bioError: String? = null,
    val isSaving: Boolean = false
)

data class ProfileUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val user: User? = null,
    val stats: ProfileStats = ProfileStats(),
    val recentPolls: List<Poll> = emptyList(),
    val history: List<Participation> = emptyList(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val edit: ProfileEditState? = null,
    val message: String? = null
)

private data class ProfileData(val user: User?, val polls: List<Poll>, val history: List<Participation>)

private data class ProfileLocal(val edit: ProfileEditState? = null, val message: String? = null)

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    pollRepository: PollRepository,
    voteRepository: VoteRepository,
    private val settingsRepository: SettingsRepository,
    private val clock: () -> Long = System::currentTimeMillis
) : ViewModel() {

    private val userId = authRepository.currentUserId
    private val reloads = MutableStateFlow(0)
    private val local = MutableStateFlow(ProfileLocal())

    private val data: Flow<LoadState<ProfileData>> =
        if (userId == null) {
            flowOf(LoadState.Failed("Your session has expired. Please sign in again."))
        } else {
            reloads.flatMapLatest {
                combine(
                    userRepository.observeUser(userId),
                    pollRepository.observePollsCreatedBy(userId),
                    voteRepository.observeParticipations(userId)
                ) { user, polls, history -> ProfileData(user, polls, history) }.asLoadState()
            }
        }

    val uiState: StateFlow<ProfileUiState> =
        combine(data, settingsRepository.themeMode, local) { load, theme, local ->
            val base = ProfileUiState(themeMode = theme, edit = local.edit, message = local.message)
            when (load) {
                LoadState.Loading -> base
                is LoadState.Failed -> base.copy(isLoading = false, errorMessage = load.message)
                is LoadState.Loaded -> {
                    val (user, polls, history) = load.data
                    val now = clock()
                    base.copy(
                        isLoading = false,
                        // Accounts without a profile document still show their Auth details.
                        user = user ?: User(
                            uid = userId.orEmpty(),
                            displayName = authRepository.currentUserName,
                            email = authRepository.currentUserEmail
                        ),
                        stats = ProfileStats(
                            pollsCreated = polls.size,
                            activePolls = polls.count { it.status(now) == PollStatus.ACTIVE },
                            votesSubmitted = history.size,
                            votesReceived = polls.sumOf { it.totalVotes }
                        ),
                        recentPolls = polls.take(RECENT_LIMIT),
                        history = history
                    )
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    fun startEditing() {
        val user = uiState.value.user ?: return
        local.update { it.copy(edit = ProfileEditState(user.displayName, user.bio)) }
    }

    fun cancelEditing() = local.update { if (it.edit?.isSaving == true) it else it.copy(edit = null) }

    fun onEditNameChange(value: String) =
        local.update { it.copy(edit = it.edit?.copy(displayName = value, nameError = null)) }

    fun onEditBioChange(value: String) =
        local.update { it.copy(edit = it.edit?.copy(bio = value, bioError = null)) }

    fun saveProfile() {
        val edit = local.value.edit ?: return
        val uid = userId ?: return
        if (edit.isSaving) return
        val nameError = ProfileValidator.validateDisplayName(edit.displayName)
        val bioError = ProfileValidator.validateBio(edit.bio)
        if (nameError != null || bioError != null) {
            local.update { it.copy(edit = edit.copy(nameError = nameError, bioError = bioError)) }
            return
        }
        local.update { it.copy(edit = edit.copy(isSaving = true)) }
        viewModelScope.launch {
            userRepository.updateProfile(uid, edit.displayName, edit.bio)
                .onSuccess { local.update { it.copy(edit = null, message = "Profile updated") } }
                .onFailure { e -> local.update { it.copy(edit = it.edit?.copy(isSaving = false), message = e.message) } }
        }
    }

    fun setThemeMode(mode: ThemeMode) = settingsRepository.setThemeMode(mode)

    fun logout() = authRepository.logout()

    fun retry() = reloads.update { it + 1 }

    fun messageShown() = local.update { it.copy(message = null) }

    private companion object {
        const val RECENT_LIMIT = 3
    }
}
