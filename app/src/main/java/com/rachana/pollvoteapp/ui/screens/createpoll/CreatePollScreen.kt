package com.rachana.pollvoteapp.ui.screens.createpoll

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rachana.pollvoteapp.data.model.PollCategory
import com.rachana.pollvoteapp.data.model.PollVisibility
import com.rachana.pollvoteapp.domain.PollValidator
import com.rachana.pollvoteapp.ui.components.AppTextField
import com.rachana.pollvoteapp.ui.components.ExpiryPicker
import com.rachana.pollvoteapp.ui.components.LoadingButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePollScreen(
    viewModel: CreatePollViewModel,
    onClose: () -> Unit,
    onCreated: (pollId: String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.createdPollId) {
        state.createdPollId?.let(onCreated)
    }
    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.errorShown()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("New poll") },
                navigationIcon = {
                    IconButton(onClick = onClose) { Icon(Icons.Outlined.Close, contentDescription = "Cancel") }
                }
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
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppTextField(
                    value = state.title,
                    onValueChange = viewModel::onTitleChange,
                    label = "Question",
                    error = state.titleError,
                    supportingText = "${state.title.trim().length}/${PollValidator.MAX_TITLE}",
                    singleLine = false,
                    capitalization = KeyboardCapitalization.Sentences,
                    enabled = !state.isSaving
                )
                AppTextField(
                    value = state.description,
                    onValueChange = viewModel::onDescriptionChange,
                    label = "Description (optional)",
                    error = state.descriptionError,
                    singleLine = false,
                    minLines = 2,
                    capitalization = KeyboardCapitalization.Sentences,
                    enabled = !state.isSaving
                )

                SectionHeader("Options")
                OptionsEditor(state = state, viewModel = viewModel)

                SectionHeader("Category")
                CategoryPicker(selected = state.category, onSelect = viewModel::onCategoryChange, enabled = !state.isSaving)

                SectionHeader("Settings")
                ExpiryPicker(
                    expiresAt = state.expiresAt,
                    onExpiryChange = viewModel::onExpiryChange,
                    error = state.expiryError,
                    enabled = !state.isSaving
                )
                HorizontalDivider()
                VisibilityPicker(selected = state.visibility, onSelect = viewModel::onVisibilityChange, enabled = !state.isSaving)

                Spacer(Modifier.height(8.dp))
                LoadingButton(text = "Publish poll", onClick = viewModel::publish, isLoading = state.isSaving)
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
private fun OptionsEditor(state: CreatePollUiState, viewModel: CreatePollViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        state.options.forEachIndexed { index, option ->
            AppTextField(
                value = option.text,
                onValueChange = { viewModel.onOptionChange(option.key, it) },
                label = "Option ${index + 1}",
                error = option.error,
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = if (index == state.options.lastIndex) ImeAction.Done else ImeAction.Next,
                enabled = !state.isSaving,
                trailingIcon = if (state.canRemoveOption) {
                    {
                        IconButton(onClick = { viewModel.removeOption(option.key) }, enabled = !state.isSaving) {
                            Icon(Icons.Outlined.RemoveCircleOutline, contentDescription = "Remove option ${index + 1}")
                        }
                    }
                } else {
                    null
                }
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = viewModel::addOption, enabled = state.canAddOption && !state.isSaving) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Text("Add option", modifier = Modifier.padding(start = 6.dp))
            }
            Spacer(Modifier.weight(1f))
            Text(
                "${state.options.size}/${PollValidator.MAX_OPTIONS}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        state.optionsError?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryPicker(selected: PollCategory, onSelect: (PollCategory) -> Unit, enabled: Boolean = true) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PollCategory.entries.forEach { category ->
            FilterChip(
                selected = category == selected,
                onClick = { onSelect(category) },
                label = { Text(category.label) },
                enabled = enabled
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VisibilityPicker(selected: PollVisibility, onSelect: (PollVisibility) -> Unit, enabled: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Who can vote", style = MaterialTheme.typography.bodyLarge)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            PollVisibility.entries.forEachIndexed { index, visibility ->
                SegmentedButton(
                    selected = visibility == selected,
                    onClick = { onSelect(visibility) },
                    enabled = enabled,
                    shape = SegmentedButtonDefaults.itemShape(index, PollVisibility.entries.size),
                    icon = {
                        Icon(
                            if (visibility == PollVisibility.PUBLIC) Icons.Outlined.Public else Icons.Outlined.Lock,
                            contentDescription = null
                        )
                    }
                ) { Text(visibility.label) }
            }
        }
        Text(
            when (selected) {
                PollVisibility.PUBLIC -> "Listed on Discover. Any signed-in user can vote."
                PollVisibility.PRIVATE -> "Not listed. Only people with your invite link or access code can see and vote."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
