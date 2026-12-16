package com.rachana.pollvoteapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.rachana.pollvoteapp.navigation.PollVoteNavGraph
import com.rachana.pollvoteapp.navigation.Routes
import com.rachana.pollvoteapp.ui.theme.PollVoteAppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as PollVoteApp).container
        val startDestination =
            if (container.authRepository.currentUserId != null) Routes.HOME else Routes.LOGIN

        setContent {
            PollVoteAppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    PollVoteNavGraph(startDestination = startDestination)
                }
            }
        }
    }
}
