package com.rachana.pollvoteapp.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rachana.pollvoteapp.data.model.Poll
import com.rachana.pollvoteapp.data.model.PollCategory
import com.rachana.pollvoteapp.data.repository.PollRepository
import com.rachana.pollvoteapp.domain.PollFilter
import com.rachana.pollvoteapp.domain.StatusFilter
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class HomeFilters(
    val query: String = "",
    val status: StatusFilter = StatusFilter.ACTIVE,
    val category: PollCategory? = null
) {
    val isFiltering get() = query.isNotBlank() || category != null
}

data class HomeUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val filters: HomeFilters = HomeFilters(),
    /** Polls matching the current filters. */
    val polls: List<Poll> = emptyList(),
    /** Whether any public poll exists at all (distinguishes "no polls yet" from "no matches"). */
    val hasAnyPolls: Boolean = false,
    val now: Long = System.currentTimeMillis()
)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val pollRepository: PollRepository,
    ticks: Flow<Long> = clockTicks()
) : ViewModel() {

    private val filters = MutableStateFlow(HomeFilters())
    private val reloads = MutableStateFlow(0)

    private val polls = reloads.flatMapLatest { pollRepository.observePublicPolls().asLoadState() }

    val uiState: StateFlow<HomeUiState> = combine(polls, filters, ticks) { load, filters, now ->
        when (load) {
            LoadState.Loading -> HomeUiState(isLoading = true, filters = filters, now = now)
            is LoadState.Failed -> HomeUiState(isLoading = false, errorMessage = load.message, filters = filters, now = now)
            is LoadState.Loaded -> HomeUiState(
                isLoading = false,
                filters = filters,
                polls = PollFilter.apply(load.data, filters.query, filters.status, filters.category, now),
                hasAnyPolls = load.data.isNotEmpty(),
                now = now
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun onQueryChange(query: String) = filters.update { it.copy(query = query) }

    fun onStatusFilterChange(status: StatusFilter) = filters.update { it.copy(status = status) }

    /** Selecting the active category again clears it. */
    fun onCategorySelected(category: PollCategory?) =
        filters.update { it.copy(category = if (it.category == category) null else category) }

    fun clearFilters() = filters.update { HomeFilters(status = it.status) }

    fun retry() = reloads.update { it + 1 }
}
