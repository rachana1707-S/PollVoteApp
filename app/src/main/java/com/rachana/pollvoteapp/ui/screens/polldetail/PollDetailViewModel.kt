package com.rachana.pollvoteapp.ui.screens.polldetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rachana.pollvoteapp.data.model.Poll
import com.rachana.pollvoteapp.data.model.PollStatus
import com.rachana.pollvoteapp.data.model.PollVisibility
import com.rachana.pollvoteapp.data.repository.AuthRepository
import com.rachana.pollvoteapp.data.repository.PollRepository
import com.rachana.pollvoteapp.data.repository.VoteRepository
import com.rachana.pollvoteapp.domain.AccessCode
import com.rachana.pollvoteapp.utils.LoadState
import com.rachana.pollvoteapp.utils.asLoadState
import com.rachana.pollvoteapp.utils.clockTicks
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the poll detail screen shows as its main content. */
enum class DetailContent { LOADING, POLL, NOT_FOUND, ACCESS_REQUIRED, ERROR }

data class PollDetailUiState(
    val content: DetailContent = DetailContent.LOADING,
    val poll: Poll? = null,
    val loadError: String? = null,
    /** The option the current user voted for, or null if they haven't voted. */
    val userVoteOptionId: String? = null,
    val selectedOptionId: String? = null,
    val isVoting: Boolean = false,
    val accessCodeInput: String = "",
    val accessCodeError: String? = null,
    val isJoining: Boolean = false,
    /** One-off snackbar message. */
    val message: String? = null,
    val isCreator: Boolean = false,
    /** Private poll access code; only available to the creator. */
    val accessCode: String? = null,
    /** A close/delete request is in flight. */
    val isManaging: Boolean = false,
    /** Set after the creator deletes the poll; the screen navigates away. */
    val isDeleted: Boolean = false,
    val now: Long = System.currentTimeMillis()
) {
    /** Creators may edit and close a poll until it is closed; they may always delete it. */
    val canEdit get() = isCreator && status != null && status != PollStatus.CLOSED
    val canClose get() = isCreator && status == PollStatus.ACTIVE

    val status: PollStatus? get() = poll?.status(now)
    val hasVoted get() = userVoteOptionId != null
    /** Voting is offered only while the poll is open and the user hasn't voted yet. */
    val canVote get() = poll != null && status == PollStatus.ACTIVE && !hasVoted
    /** Results are revealed after voting, once voting has ended, and always to the creator. */
    val showResults get() = poll != null && (hasVoted || status != PollStatus.ACTIVE || isCreator)
}

/** Form and action state that isn't derived from Firestore streams. */
private data class LocalState(
    val selectedOptionId: String? = null,
    val isVoting: Boolean = false,
    val accessCodeInput: String = "",
    val accessCodeError: String? = null,
    val isJoining: Boolean = false,
    val message: String? = null,
    val isManaging: Boolean = false,
    val isDeleted: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class PollDetailViewModel(
    private val pollId: String,
    private val pollRepository: PollRepository,
    private val voteRepository: VoteRepository,
    private val authRepository: AuthRepository,
    /** Access code carried by an invite link, tried automatically if the poll is private. */
    inviteCode: String? = null,
    ticks: Flow<Long> = clockTicks()
) : ViewModel() {

    private val local = MutableStateFlow(LocalState(accessCodeInput = inviteCode.orEmpty()))
    private val reloads = MutableStateFlow(0)
    private val pendingInviteCode: String? = inviteCode?.takeIf { it.isNotBlank() }

    // Shared so the access-code stream below doesn't open a second listener on the poll.
    private val pollStream = reloads
        .flatMapLatest { pollRepository.observePoll(pollId).asLoadState() }
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), replay = 1)

    /** Only the creator of a private poll can (and needs to) read its access code. */
    private val accessCodeStream: Flow<String?> = pollStream
        .map { load ->
            val poll = (load as? LoadState.Loaded)?.data
            poll != null && poll.visibility == PollVisibility.PRIVATE && poll.isCreatedBy(authRepository.currentUserId)
        }
        .distinctUntilChanged()
        .flatMapLatest { canRead ->
            if (canRead) pollRepository.observeAccessCode(pollId).asOptional() else flowOf(null)
        }

    private val voteStream: Flow<String?> = authRepository.currentUserId
        ?.let { uid -> reloads.flatMapLatest { voteRepository.observeUserVote(pollId, uid).asOptional() } }
        ?: flowOf(null)

    val uiState: StateFlow<PollDetailUiState> =
        combine(pollStream, voteStream, accessCodeStream, local, ticks) { pollLoad, userVote, accessCode, local, now ->
            val base = PollDetailUiState(
                userVoteOptionId = userVote,
                selectedOptionId = local.selectedOptionId,
                isVoting = local.isVoting,
                accessCodeInput = local.accessCodeInput,
                accessCodeError = local.accessCodeError,
                isJoining = local.isJoining,
                message = local.message,
                accessCode = accessCode,
                isManaging = local.isManaging,
                isDeleted = local.isDeleted,
                now = now
            )
            when (pollLoad) {
                LoadState.Loading -> base
                is LoadState.Failed ->
                    if (pollLoad.accessDenied) {
                        base.copy(content = DetailContent.ACCESS_REQUIRED)
                    } else {
                        base.copy(content = DetailContent.ERROR, loadError = pollLoad.message)
                    }
                is LoadState.Loaded -> {
                    val poll = pollLoad.data
                    if (poll == null) {
                        base.copy(content = DetailContent.NOT_FOUND)
                    } else {
                        base.copy(
                            content = DetailContent.POLL,
                            poll = poll,
                            isCreator = poll.isCreatedBy(authRepository.currentUserId)
                        )
                    }
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PollDetailUiState())

    init {
        // An invite link's code is submitted automatically if the poll turns out to need one.
        // This is a one-shot check, so it doesn't keep a listener alive in the background.
        pendingInviteCode?.let { code ->
            viewModelScope.launch {
                val first = pollRepository.observePoll(pollId).asLoadState().first { it !is LoadState.Loading }
                if (first is LoadState.Failed && first.accessDenied) join(code)
            }
        }
    }

    fun onOptionSelected(optionId: String) {
        if (uiState.value.canVote && !local.value.isVoting) local.update { it.copy(selectedOptionId = optionId) }
    }

    fun submitVote() {
        val state = uiState.value
        val optionId = state.selectedOptionId
        val userId = authRepository.currentUserId
        when {
            state.isVoting -> return
            userId == null -> return showMessage("Your session has expired. Please sign in again.")
            optionId == null -> return showMessage("Choose an option first.")
            !state.canVote -> return showMessage(
                if (state.hasVoted) "You have already voted in this poll." else "This poll is no longer accepting votes."
            )
        }
        local.update { it.copy(isVoting = true) }
        viewModelScope.launch {
            voteRepository.castVote(pollId, optionId!!, userId!!)
                .onSuccess { local.update { it.copy(isVoting = false, selectedOptionId = null, message = "Your vote has been counted.") } }
                .onFailure { e -> local.update { it.copy(isVoting = false, message = e.message) } }
        }
    }

    fun onAccessCodeChange(value: String) =
        local.update { it.copy(accessCodeInput = value.take(12), accessCodeError = null) }

    fun submitAccessCode() = join(local.value.accessCodeInput)

    private fun join(rawCode: String) {
        val userId = authRepository.currentUserId ?: return
        if (local.value.isJoining) return
        val code = AccessCode.normalize(rawCode)
        if (!AccessCode.isWellFormed(code)) {
            local.update { it.copy(accessCodeInput = rawCode, accessCodeError = "That doesn't look like an access code. Check it and try again.") }
            return
        }
        local.update { it.copy(accessCodeInput = code, isJoining = true, accessCodeError = null) }
        viewModelScope.launch {
            pollRepository.joinPrivatePoll(pollId, userId, code)
                .onSuccess {
                    local.update { it.copy(isJoining = false) }
                    reloads.update { it + 1 } // the earlier listener was rejected; listen again
                }
                .onFailure { e -> local.update { it.copy(isJoining = false, accessCodeError = e.message) } }
        }
    }

    fun closePoll() = manage(successMessage = "Poll closed. Final results are now shown.") {
        pollRepository.closePoll(pollId)
    }

    fun deletePoll() = manage(successMessage = null, onSuccess = { local.update { it.copy(isDeleted = true) } }) {
        pollRepository.deletePoll(pollId)
    }

    private fun manage(
        successMessage: String?,
        onSuccess: () -> Unit = {},
        action: suspend () -> Result<Unit>
    ) {
        if (!uiState.value.isCreator || local.value.isManaging) return
        local.update { it.copy(isManaging = true) }
        viewModelScope.launch {
            action()
                .onSuccess {
                    local.update { it.copy(isManaging = false, message = successMessage) }
                    onSuccess()
                }
                .onFailure { e -> local.update { it.copy(isManaging = false, message = e.message) } }
        }
    }

    fun retry() = reloads.update { it + 1 }

    fun messageShown() = local.update { it.copy(message = null) }

    private fun showMessage(text: String) = local.update { it.copy(message = text) }

    /** The user's vote is secondary information; if it can't be read, treat it as "not voted". */
    private fun Flow<String?>.asOptional(): Flow<String?> =
        kotlinx.coroutines.flow.flow {
            try {
                collect { emit(it) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                emit(null)
            }
        }
}
