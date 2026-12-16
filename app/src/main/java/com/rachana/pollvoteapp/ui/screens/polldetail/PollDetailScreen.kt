package com.rachana.pollvoteapp.ui.screens.polldetail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rachana.pollvoteapp.data.model.Poll
import com.rachana.pollvoteapp.data.model.PollStatus
import com.rachana.pollvoteapp.data.model.PollVisibility
import com.rachana.pollvoteapp.ui.components.AppTextField
import com.rachana.pollvoteapp.ui.components.CategoryPill
import com.rachana.pollvoteapp.ui.components.ErrorState
import com.rachana.pollvoteapp.ui.components.LoadingButton
import com.rachana.pollvoteapp.ui.components.LoadingState
import com.rachana.pollvoteapp.ui.components.MessageState
import com.rachana.pollvoteapp.ui.components.PrivatePill
import com.rachana.pollvoteapp.ui.components.StatusPill
import com.rachana.pollvoteapp.ui.components.votesLabel
import com.rachana.pollvoteapp.utils.TimeFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PollDetailScreen(
    viewModel: PollDetailViewModel,
    onBack: () -> Unit,
    topBarActions: @Composable RowScope.(PollDetailUiState) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.messageShown()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = { topBarActions(state) }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            when (state.content) {
                DetailContent.LOADING -> LoadingState()
                DetailContent.ERROR -> ErrorState(state.loadError.orEmpty(), onRetry = viewModel::retry)
                DetailContent.NOT_FOUND -> MessageState(
                    icon = Icons.Outlined.SearchOff,
                    title = "Poll not found",
                    message = "It may have been deleted by its creator.",
                    actionLabel = "Go back",
                    onAction = onBack
                )
                DetailContent.ACCESS_REQUIRED -> AccessCodePrompt(state, viewModel)
                DetailContent.POLL -> PollContent(state, viewModel)
            }
        }
    }
}

@Composable
private fun PollContent(state: PollDetailUiState, viewModel: PollDetailViewModel) {
    val poll = state.poll ?: return
    Column(
        modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PollHeader(poll, state.now)

        when {
            state.status == PollStatus.CLOSED ->
                InfoBanner(Icons.Outlined.Lock, "The creator closed this poll. Final results are shown below.")
            state.status == PollStatus.EXPIRED ->
                InfoBanner(Icons.Outlined.Info, "Voting ended ${TimeFormat.ago(poll.expiresAt ?: state.now, state.now)}.")
        }

        state.userVoteOptionId?.let { votedId ->
            InfoBanner(
                Icons.Outlined.CheckCircle,
                "You voted for \"${poll.option(votedId)?.text ?: "an option"}\". Votes are final.",
                highlighted = true
            )
        }

        if (state.canVote) {
            VotingSection(state, viewModel)
        }

        if (state.showResults) {
            ResultsList(poll, state.userVoteOptionId)
        } else if (state.canVote) {
            Text(
                "Results are revealed after you vote.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PollHeader(poll: Poll, now: Long) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CategoryPill(poll.category.label)
            if (poll.visibility == PollVisibility.PRIVATE) PrivatePill()
            StatusPill(poll.status(now))
        }
        Text(poll.title, style = MaterialTheme.typography.headlineSmall)
        if (poll.description.isNotBlank()) {
            Text(poll.description, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val meta = buildList {
            if (poll.creatorName.isNotBlank()) add("by ${poll.creatorName}")
            poll.createdAt?.let { add(TimeFormat.ago(it, now)) }
            add(votesLabel(poll.totalVotes))
            add(TimeFormat.pollTiming(poll, now))
        }
        Text(
            meta.joinToString("  ·  "),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun VotingSection(state: PollDetailUiState, viewModel: PollDetailViewModel) {
    val poll = state.poll ?: return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.selectableGroup()) {
        Text("Cast your vote", style = MaterialTheme.typography.titleMedium)
        poll.options.forEach { option ->
            val selected = option.id == state.selectedOptionId
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .selectable(
                        selected = selected,
                        enabled = !state.isVoting,
                        role = Role.RadioButton,
                        onClick = { viewModel.onOptionSelected(option.id) }
                    )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    RadioButton(selected = selected, onClick = null)
                    Text(option.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 12.dp))
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        LoadingButton(
            text = "Submit vote",
            onClick = viewModel::submitVote,
            isLoading = state.isVoting,
            enabled = state.selectedOptionId != null
        )
    }
}

/** Plain results list; replaced by animated result bars in the results phase. */
@Composable
private fun ResultsList(poll: Poll, userVoteOptionId: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Results", style = MaterialTheme.typography.titleMedium)
        poll.options.forEach { option ->
            val marker = if (option.id == userVoteOptionId) "  (your vote)" else ""
            Text("${option.text}: ${votesLabel(option.voteCount)}$marker", style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
fun InfoBanner(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    highlighted: Boolean = false
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (highlighted) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (highlighted) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 12.dp))
        }
    }
}

@Composable
private fun AccessCodePrompt(state: PollDetailUiState, viewModel: PollDetailViewModel) {
    Column(
        modifier = Modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
        Text("This poll is private", style = MaterialTheme.typography.titleLarge)
        Text(
            "Enter the access code from the person who shared it.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        AppTextField(
            value = state.accessCodeInput,
            onValueChange = viewModel::onAccessCodeChange,
            label = "Access code",
            leadingIcon = Icons.Outlined.Key,
            error = state.accessCodeError,
            capitalization = KeyboardCapitalization.Characters,
            imeAction = ImeAction.Done,
            onImeAction = viewModel::submitAccessCode,
            enabled = !state.isJoining
        )
        LoadingButton(text = "Unlock poll", onClick = viewModel::submitAccessCode, isLoading = state.isJoining)
    }
}
