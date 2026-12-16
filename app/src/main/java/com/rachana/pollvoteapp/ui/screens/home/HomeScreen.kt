package com.rachana.pollvoteapp.ui.screens.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rachana.pollvoteapp.ui.components.LoadingIndicator
import com.rachana.pollvoteapp.ui.components.PollCard
import com.rachana.pollvoteapp.utils.Resource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(viewModel: HomeViewModel) {
    val polls by viewModel.polls.collectAsStateWithLifecycle()

    Scaffold(topBar = { TopAppBar(
            title = { Text("PollVote") },
            actions = {
                IconButton(onClick = viewModel::logout) {
                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = "Sign out")
                }
            }
        ) }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (val state = polls) {
                is Resource.Loading -> LoadingIndicator()
                is Resource.Error -> Text(state.message.orEmpty(), Modifier.align(Alignment.Center))
                is Resource.Success -> LazyColumn {
                    items(state.data.orEmpty(), key = { it.id }) { poll ->
                        PollCard(poll = poll, onClick = {})
                    }
                }
            }
        }
    }
}
