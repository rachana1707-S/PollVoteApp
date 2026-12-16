package com.rachana.pollvoteapp.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.rachana.pollvoteapp.di.appViewModel
import com.rachana.pollvoteapp.ui.screens.auth.LoginScreen
import com.rachana.pollvoteapp.ui.screens.auth.LoginViewModel
import com.rachana.pollvoteapp.ui.screens.home.HomeScreen
import com.rachana.pollvoteapp.ui.screens.home.HomeViewModel

@Composable
fun PollVoteNavGraph(
    startDestination: String,
    navController: NavHostController = rememberNavController()
) {
    NavHost(navController = navController, startDestination = startDestination) {
        composable(Routes.LOGIN) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
                onNavigateToRegister = { navController.navigate(Routes.REGISTER) },
                viewModel = appViewModel { LoginViewModel(it.authRepository) }
            )
        }
        composable(Routes.HOME) {
            HomeScreen(viewModel = appViewModel { HomeViewModel(it.pollRepository, it.authRepository) })
        }
    }
}
