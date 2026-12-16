package com.rachana.pollvoteapp.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.HowToVote
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rachana.pollvoteapp.data.model.Participation
import com.rachana.pollvoteapp.data.repository.ThemeMode
import com.rachana.pollvoteapp.domain.ProfileValidator
import com.rachana.pollvoteapp.ui.components.AppTextField
import com.rachana.pollvoteapp.ui.components.ConfirmDialog
import com.rachana.pollvoteapp.ui.components.ErrorState
import com.rachana.pollvoteapp.ui.components.LoadingButton
import com.rachana.pollvoteapp.ui.components.LoadingState
import com.rachana.pollvoteapp.ui.components.PollCard
import com.rachana.pollvoteapp.utils.TimeFormat
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.text.input.KeyboardCapitalization

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onOpenPoll: (String) -> Unit,
    onSeeAllPolls: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var confirmLogout by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.messageShown()
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Profile") }) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0)
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            when {
                state.isLoading -> LoadingState()
                state.errorMessage != null -> ErrorState(state.errorMessage!!, onRetry = viewModel::retry)
                else -> LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item { ProfileHeader(state, onEdit = viewModel::startEditing) }
                    item { StatsRow(state.stats) }

                    item { SectionTitle("Your polls", actionLabel = if (state.stats.pollsCreated > 0) "See all" else null, onAction = onSeeAllPolls) }
                    if (state.recentPolls.isEmpty()) {
                        item { EmptyHint("Polls you create will appear here.") }
                    } else {
                        items(state.recentPolls, key = { "poll-${it.id}" }) { poll ->
                            PollCard(poll = poll, showCreator = false, onClick = { onOpenPoll(poll.id) })
                        }
                    }

                    item { SectionTitle("Voting history") }
                    if (state.history.isEmpty()) {
                        item { EmptyHint("Polls you vote in will appear here.") }
                    } else {
                        items(state.history, key = { "vote-${it.pollId}" }) { participation ->
                            HistoryItem(participation, onClick = { onOpenPoll(participation.pollId) })
                        }
                    }

                    item { SectionTitle("Appearance") }
                    item { ThemePicker(state.themeMode, viewModel::setThemeMode) }

                    item {
                        OutlinedButton(
                            onClick = { confirmLogout = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(top = 12.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
                            Text("Sign out", modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            }
        }
    }

    state.edit?.let { edit ->
        EditProfileDialog(
            edit = edit,
            onNameChange = viewModel::onEditNameChange,
            onBioChange = viewModel::onEditBioChange,
            onSave = viewModel::saveProfile,
            onDismiss = viewModel::cancelEditing
        )
    }
    if (confirmLogout) {
        ConfirmDialog(
            title = "Sign out?",
            message = "You'll need to sign in again to vote or manage your polls.",
            confirmLabel = "Sign out",
            onConfirm = viewModel::logout,
            onDismiss = { confirmLogout = false }
        )
    }
}

@Composable
private fun ProfileHeader(state: ProfileUiState, onEdit: () -> Unit) {
    val user = state.user ?: return
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
        Box(
            Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                initials(user.displayName),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = 16.dp)
        ) {
            Text(user.displayName.ifBlank { "PollVote user" }, style = MaterialTheme.typography.titleLarge)
            if (user.email.isNotBlank()) {
                Text(user.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (user.bio.isNotBlank()) {
                Text(user.bio, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
            }
        }
        TextButton(onClick = onEdit) {
            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
            Text("Edit", modifier = Modifier.padding(start = 6.dp))
        }
    }
}

@Composable
private fun StatsRow(stats: ProfileStats) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        StatTile("Polls created", stats.pollsCreated.toString(), Modifier.weight(1f))
        StatTile("Votes cast", stats.votesSubmitted.toString(), Modifier.weight(1f))
        StatTile("Votes received", stats.votesReceived.toString(), Modifier.weight(1f))
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 14.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SectionTitle(title: String, actionLabel: String? = null, onAction: () -> Unit = {}) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 12.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        if (actionLabel != null) TextButton(onClick = onAction) { Text(actionLabel) }
    }
}

@Composable
private fun EmptyHint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun HistoryItem(participation: Participation, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        ListItem(
            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            leadingContent = { Icon(Icons.Outlined.HowToVote, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            headlineContent = { Text(participation.pollTitle.ifBlank { "Untitled poll" }, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            supportingContent = {
                val time = participation.votedAt?.let { " · ${TimeFormat.ago(it)}" }.orEmpty()
                Text("You chose \"${participation.optionText}\"$time", maxLines = 2, overflow = TextOverflow.Ellipsis)
            },
            trailingContent = { Icon(Icons.Outlined.ChevronRight, contentDescription = null) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemePicker(selected: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        ThemeMode.entries.forEachIndexed { index, mode ->
            SegmentedButton(
                selected = mode == selected,
                onClick = { onSelect(mode) },
                shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size)
            ) { Text(mode.label) }
        }
    }
}

@Composable
private fun EditProfileDialog(
    edit: ProfileEditState,
    onNameChange: (String) -> Unit,
    onBioChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppTextField(
                    value = edit.displayName,
                    onValueChange = onNameChange,
                    label = "Display name",
                    error = edit.nameError,
                    capitalization = KeyboardCapitalization.Words,
                    enabled = !edit.isSaving
                )
                AppTextField(
                    value = edit.bio,
                    onValueChange = onBioChange,
                    label = "Bio (optional)",
                    error = edit.bioError,
                    supportingText = "${edit.bio.trim().length}/${ProfileValidator.MAX_BIO}",
                    singleLine = false,
                    minLines = 2,
                    capitalization = KeyboardCapitalization.Sentences,
                    enabled = !edit.isSaving
                )
                Text(
                    "Your name appears on polls you create from now on.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            LoadingButton(text = "Save", onClick = onSave, isLoading = edit.isSaving, modifier = Modifier.widthIn(max = 140.dp))
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !edit.isSaving) { Text("Cancel") } }
    )
}

/** Up to two initials for the avatar, e.g. "Ada Lovelace" -> "AL". */
fun initials(name: String): String =
    name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "?" }
