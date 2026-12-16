package com.rachana.pollvoteapp.ui.screens.mypolls

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rachana.pollvoteapp.data.model.Poll
import com.rachana.pollvoteapp.data.model.PollStatus
import com.rachana.pollvoteapp.data.repository.AuthRepository
import com.rachana.pollvoteapp.data.repository.PollRepository
import com.rachana.pollvoteapp.utils.LoadState
import com.rachana.pollvoteapp.utils.asLoadState
import com.rachana.pollvoteapp.utils.clockTicks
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

/** Tabs on My Polls. [status] null means "All". */
enum class MyPollsTab(val label: String, val status: PollStatus?) {
    ACTIVE("Active", PollStatus.ACTIVE),
    EXPIRED("Expired", PollStatus.EXPIRED),
    CLOSED("Closed", PollStatus.CLOSED),
    ALL("All", null)
}

data class MyPollsUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val tab: MyPollsTab = MyPollsTab.ACTIVE,
    val polls: List<Poll> = emptyList(),
    val counts: Map<MyPollsTab, Int> = emptyMap(),
    val now: Long = System.currentTimeMillis()
)

@OptIn(ExperimentalCoroutinesApi::class)
class MyPollsViewModel(
    private val pollRepository: PollRepository,
    authRepository: AuthRepository,
    ticks: Flow<Long> = clockTicks()
) : ViewModel() {

    private val tab = MutableStateFlow(MyPollsTab.ACTIVE)
    private val reloads = MutableStateFlow(0)
    private val userId = authRepository.currentUserId

    private val myPolls: Flow<LoadState<List<Poll>>> =
        if (userId == null) {
            flowOf(LoadState.Failed("Your session has expired. Please sign in again."))
        } else {
            reloads.flatMapLatest { pollRepository.observePollsCreatedBy(userId).asLoadState() }
        }

    val uiState: StateFlow<MyPollsUiState> = combine(myPolls, tab, ticks) { load, tab, now ->
        when (load) {
            LoadState.Loading -> MyPollsUiState(isLoading = true, tab = tab, now = now)
            is LoadState.Failed -> MyPollsUiState(isLoading = false, errorMessage = load.message, tab = tab, now = now)
            is LoadState.Loaded -> {
                val byStatus = load.data.groupBy { it.status(now) }
                MyPollsUiState(
                    isLoading = false,
                    tab = tab,
                    polls = tab.status?.let { byStatus[it].orEmpty() } ?: load.data,
                    counts = MyPollsTab.entries.associateWith { t ->
                        t.status?.let { byStatus[it]?.size ?: 0 } ?: load.data.size
                    },
                    now = now
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MyPollsUiState())

    fun onTabSelected(selected: MyPollsTab) = tab.update { selected }

    fun retry() = reloads.update { it + 1 }
}
