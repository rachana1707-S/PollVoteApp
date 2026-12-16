package com.rachana.pollvoteapp.ui.screens.mypolls

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rachana.pollvoteapp.ui.components.ErrorState
import com.rachana.pollvoteapp.ui.components.LoadingState
import com.rachana.pollvoteapp.ui.components.MessageState
import com.rachana.pollvoteapp.ui.components.PollCard

/** The signed-in user's own polls, grouped by status. Management actions live on the poll screen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyPollsScreen(
    viewModel: MyPollsViewModel,
    onOpenPoll: (String) -> Unit,
    onCreatePoll: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { TopAppBar(title = { Text("My polls") }) },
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
                PrimaryTabRow(selectedTabIndex = state.tab.ordinal) {
                    MyPollsTab.entries.forEach { tab ->
                        val count = state.counts[tab]
                        Tab(
                            selected = state.tab == tab,
                            onClick = { viewModel.onTabSelected(tab) },
                            text = { Text(if (count != null) "${tab.label} ($count)" else tab.label, maxLines = 1) }
                        )
                    }
                }
                when {
                    state.isLoading -> LoadingState()
                    state.errorMessage != null -> ErrorState(state.errorMessage!!, onRetry = viewModel::retry)
                    state.polls.isEmpty() && state.counts[MyPollsTab.ALL] == 0 -> MessageState(
                        icon = Icons.Outlined.Inventory2,
                        title = "You haven't created any polls",
                        message = "Polls you create appear here, including private ones.",
                        actionLabel = "Create your first poll",
                        onAction = onCreatePoll
                    )
                    state.polls.isEmpty() -> MessageState(
                        icon = Icons.Outlined.Inventory2,
                        title = "Nothing here",
                        message = "You have no ${state.tab.label.lowercase()} polls."
                    )
                    else -> LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(state.polls, key = { it.id }) { poll ->
                            PollCard(
                                poll = poll,
                                now = state.now,
                                showCreator = false,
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
