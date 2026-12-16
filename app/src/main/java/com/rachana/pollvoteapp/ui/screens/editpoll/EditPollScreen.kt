package com.rachana.pollvoteapp.ui.screens.editpoll

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EditOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rachana.pollvoteapp.domain.PollValidator
import com.rachana.pollvoteapp.ui.components.AppTextField
import com.rachana.pollvoteapp.ui.components.ExpiryPicker
import com.rachana.pollvoteapp.ui.components.LoadingButton
import com.rachana.pollvoteapp.ui.components.LoadingState
import com.rachana.pollvoteapp.ui.components.MessageState
import com.rachana.pollvoteapp.ui.screens.createpoll.CategoryPicker
import com.rachana.pollvoteapp.ui.screens.polldetail.InfoBanner

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditPollScreen(viewModel: EditPollViewModel, onClose: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.isSaved) { if (state.isSaved) onClose() }
    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.errorShown()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit poll") },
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
            when {
                state.isLoading -> LoadingState()
                state.blockedReason != null -> MessageState(
                    icon = Icons.Outlined.EditOff,
                    title = "Can't edit this poll",
                    message = state.blockedReason!!,
                    actionLabel = "Go back",
                    onAction = onClose
                )
                else -> Column(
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
                    Text("Category", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    CategoryPicker(selected = state.category, onSelect = viewModel::onCategoryChange, enabled = !state.isSaving)
                    Text("End time", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    ExpiryPicker(
                        expiresAt = state.expiresAt,
                        onExpiryChange = viewModel::onExpiryChange,
                        error = state.expiryError,
                        enabled = !state.isSaving
                    )
                    Text("Options", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    state.original?.options?.forEach { option ->
                        Text("•  ${option.text}", style = MaterialTheme.typography.bodyLarge)
                    }
                    InfoBanner(
                        Icons.Outlined.EditOff,
                        "Options can't be changed after publishing, so existing votes keep their meaning."
                    )
                    Spacer(Modifier.height(8.dp))
                    LoadingButton(
                        text = "Save changes",
                        onClick = viewModel::save,
                        isLoading = state.isSaving,
                        enabled = state.hasChanges
                    )
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}
