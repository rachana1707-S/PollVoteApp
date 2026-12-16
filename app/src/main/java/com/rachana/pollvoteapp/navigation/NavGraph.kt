package com.rachana.pollvoteapp.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.rachana.pollvoteapp.di.appContainer
import com.rachana.pollvoteapp.di.appViewModel
import com.rachana.pollvoteapp.ui.screens.auth.ForgotPasswordScreen
import com.rachana.pollvoteapp.ui.screens.auth.ForgotPasswordViewModel
import com.rachana.pollvoteapp.ui.screens.auth.LoginScreen
import com.rachana.pollvoteapp.ui.screens.auth.LoginViewModel
import com.rachana.pollvoteapp.ui.screens.auth.RegisterScreen
import com.rachana.pollvoteapp.ui.screens.auth.RegisterViewModel
import com.rachana.pollvoteapp.ui.screens.createpoll.CreatePollScreen
import com.rachana.pollvoteapp.ui.screens.createpoll.CreatePollViewModel
import com.rachana.pollvoteapp.ui.screens.home.HomeScreen
import com.rachana.pollvoteapp.ui.screens.home.HomeViewModel

@Composable
fun PollVoteNavGraph(
    startDestination: String,
    navController: NavHostController = rememberNavController()
) {
    val authRepository = appContainer().authRepository
    val userId by authRepository.observeAuthState()
        .collectAsStateWithLifecycle(initialValue = authRepository.currentUserId)

    // Whenever the session ends (logout, account disabled, token revoked) return to login.
    LaunchedEffect(userId) {
        val currentRoute = navController.currentDestination?.route
        if (userId == null && currentRoute != null && currentRoute !in Routes.authRoutes) {
            navController.navigate(Routes.LOGIN) {
                popUpTo(navController.graph.id) { inclusive = true }
            }
        }
    }

    val goHome: () -> Unit = {
        navController.navigate(Routes.HOME) {
            popUpTo(navController.graph.id) { inclusive = true }
        }
    }

    NavHost(navController = navController, startDestination = startDestination) {
        composable(Routes.LOGIN) {
            LoginScreen(
                viewModel = appViewModel { LoginViewModel(it.authRepository) },
                onLoginSuccess = goHome,
                onNavigateToRegister = { navController.navigate(Routes.REGISTER) },
                onForgotPassword = { navController.navigate(Routes.FORGOT_PASSWORD) }
            )
        }
        composable(Routes.REGISTER) {
            RegisterScreen(
                viewModel = appViewModel { RegisterViewModel(it.authRepository) },
                onRegistered = goHome,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable(Routes.FORGOT_PASSWORD) {
            ForgotPasswordScreen(
                viewModel = appViewModel { ForgotPasswordViewModel(it.authRepository) },
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable(Routes.HOME) {
            HomeScreen(
                viewModel = appViewModel { HomeViewModel(it.pollRepository) },
                // The poll detail destination is added with voting in the next phase.
                onOpenPoll = {},
                onCreatePoll = { navController.navigate(Routes.CREATE_POLL) },
                topBarActions = {
                    IconButton(onClick = authRepository::logout) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = "Sign out")
                    }
                }
            )
        }
        composable(Routes.CREATE_POLL) {
            CreatePollScreen(
                viewModel = appViewModel { CreatePollViewModel(it.pollRepository, it.authRepository) },
                onClose = { navController.popBackStack() },
                onCreated = { navController.popBackStack() }
            )
        }
    }
}
