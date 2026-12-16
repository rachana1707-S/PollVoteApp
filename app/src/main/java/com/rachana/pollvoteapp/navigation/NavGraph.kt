package com.rachana.pollvoteapp.navigation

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
            HomeScreen(viewModel = appViewModel { HomeViewModel(it.pollRepository, it.authRepository) })
        }
    }
}
