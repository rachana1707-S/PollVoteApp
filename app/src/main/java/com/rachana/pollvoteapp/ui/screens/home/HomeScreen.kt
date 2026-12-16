package com.rachana.pollvoteapp.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.HowToVote
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rachana.pollvoteapp.data.model.PollCategory
import com.rachana.pollvoteapp.domain.StatusFilter
import com.rachana.pollvoteapp.ui.components.ErrorState
import com.rachana.pollvoteapp.ui.components.LoadingState
import com.rachana.pollvoteapp.ui.components.MessageState
import com.rachana.pollvoteapp.ui.components.PollCard

/** Discovery feed of public polls with search, status and category filters. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenPoll: (String) -> Unit,
    onCreatePoll: () -> Unit,
    topBarActions: @Composable RowScope.() -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Discover") },
                actions = topBarActions
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreatePoll,
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text("New poll") }
            )
        },
        contentWindowInsets = WindowInsets(0)
    ) { padding ->
    Box(
        Modifier
            .fillMaxSize()
            .padding(padding)
            .consumeWindowInsets(padding),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
        ) {
            FilterBar(
                filters = state.filters,
                onQueryChange = viewModel::onQueryChange,
                onStatusChange = viewModel::onStatusFilterChange,
                onCategorySelected = viewModel::onCategorySelected
            )
            when {
                state.isLoading -> LoadingState()
                state.errorMessage != null -> ErrorState(state.errorMessage!!, onRetry = viewModel::retry)
                !state.hasAnyPolls -> MessageState(
                    icon = Icons.Outlined.HowToVote,
                    title = "No polls yet",
                    message = "Be the first to ask the community something.",
                    actionLabel = "Create a poll",
                    onAction = onCreatePoll
                )
                state.polls.isEmpty() -> MessageState(
                    icon = Icons.Outlined.SearchOff,
                    title = "No matching polls",
                    message = if (state.filters.isFiltering) {
                        "Try a different search or category."
                    } else {
                        "There are no ${state.filters.status.label.lowercase()} polls right now."
                    },
                    actionLabel = if (state.filters.isFiltering) "Clear filters" else null,
                    onAction = viewModel::clearFilters
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.polls, key = { it.id }) { poll ->
                        PollCard(
                            poll = poll,
                            now = state.now,
                            onClick = { onOpenPoll(poll.id) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }
    }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterBar(
    filters: HomeFilters,
    onQueryChange: (String) -> Unit,
    onStatusChange: (StatusFilter) -> Unit,
    onCategorySelected: (PollCategory?) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 12.dp)) {
        OutlinedTextField(
            value = filters.query,
            onValueChange = onQueryChange,
            placeholder = { Text("Search polls") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                if (filters.query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )
        SingleChoiceSegmentedButtonRow(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            StatusFilter.entries.forEachIndexed { index, status ->
                SegmentedButton(
                    selected = filters.status == status,
                    onClick = { onStatusChange(status) },
                    shape = SegmentedButtonDefaults.itemShape(index, StatusFilter.entries.size)
                ) { Text(status.label) }
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = filters.category == null,
                    onClick = { onCategorySelected(null) },
                    label = { Text("All topics") }
                )
            }
            items(PollCategory.entries) { category ->
                FilterChip(
                    selected = filters.category == category,
                    onClick = { onCategorySelected(category) },
                    label = { Text(category.label) }
                )
            }
        }
    }
}
