package com.rachana.pollvoteapp.navigation

import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.core.util.Consumer
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.rachana.pollvoteapp.di.appContainer
import com.rachana.pollvoteapp.di.appViewModel
import com.rachana.pollvoteapp.domain.PollLinks
import com.rachana.pollvoteapp.ui.components.OfflineBanner
import com.rachana.pollvoteapp.ui.screens.auth.ForgotPasswordScreen
import com.rachana.pollvoteapp.ui.screens.auth.ForgotPasswordViewModel
import com.rachana.pollvoteapp.ui.screens.auth.LoginScreen
import com.rachana.pollvoteapp.ui.screens.auth.LoginViewModel
import com.rachana.pollvoteapp.ui.screens.auth.RegisterScreen
import com.rachana.pollvoteapp.ui.screens.auth.RegisterViewModel
import com.rachana.pollvoteapp.ui.screens.createpoll.CreatePollScreen
import com.rachana.pollvoteapp.ui.screens.createpoll.CreatePollViewModel
import com.rachana.pollvoteapp.ui.screens.editpoll.EditPollScreen
import com.rachana.pollvoteapp.ui.screens.editpoll.EditPollViewModel
import com.rachana.pollvoteapp.ui.screens.home.HomeScreen
import com.rachana.pollvoteapp.ui.screens.home.HomeViewModel
import com.rachana.pollvoteapp.ui.screens.home.JoinPollDialog
import com.rachana.pollvoteapp.ui.screens.mypolls.MyPollsScreen
import com.rachana.pollvoteapp.ui.screens.mypolls.MyPollsViewModel
import com.rachana.pollvoteapp.ui.screens.polldetail.PollDetailScreen
import com.rachana.pollvoteapp.ui.screens.polldetail.PollDetailViewModel
import com.rachana.pollvoteapp.ui.screens.profile.ProfileScreen
import com.rachana.pollvoteapp.ui.screens.profile.ProfileViewModel

/** Tabs in the bottom navigation bar. */
private enum class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val icon: ImageVector
) {
    DISCOVER(Routes.HOME, "Discover", Icons.Filled.Explore, Icons.Outlined.Explore),
    MY_POLLS(Routes.MY_POLLS, "My polls", Icons.Filled.BarChart, Icons.Outlined.BarChart),
    PROFILE(Routes.PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person)
}

@Composable
fun PollVoteNavGraph(
    startDestination: String,
    navController: NavHostController = rememberNavController()
) {
    val container = appContainer()
    val authRepository = container.authRepository
    val isOnline by container.networkMonitor.isOnline.collectAsStateWithLifecycle()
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

    // Poll links opened while the app is already running arrive as new intents.
    val activity = LocalContext.current as? ComponentActivity
    DisposableEffect(activity, navController) {
        val listener = Consumer<android.content.Intent> { intent -> navController.handleDeepLink(intent) }
        activity?.addOnNewIntentListener(listener)
        onDispose { activity?.removeOnNewIntentListener(listener) }
    }

    val goHome: () -> Unit = {
        navController.navigate(Routes.HOME) {
            popUpTo(navController.graph.id) { inclusive = true }
        }
    }
    val openPoll: (String) -> Unit = { navController.navigate(Routes.pollDetail(it)) }
    val createPoll: () -> Unit = { navController.navigate(Routes.CREATE_POLL) }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showBottomBar = TopLevelDestination.entries.any { tab ->
        currentDestination?.hierarchy?.any { it.route == tab.route } == true
    }

    Scaffold(
        bottomBar = {
            Column {
                AnimatedVisibility(visible = !isOnline, enter = expandVertically(), exit = shrinkVertically()) {
                    // Without the navigation bar underneath, keep clear of the system gesture area.
                    OfflineBanner(if (showBottomBar) Modifier else Modifier.navigationBarsPadding())
                }
                if (showBottomBar) {
                    NavigationBar {
                        TopLevelDestination.entries.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = null) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }
            }
        },
        // Each screen handles its own insets; only the bottom bar's height is applied here.
        contentWindowInsets = WindowInsets(0)
    ) { shellPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier
                .padding(shellPadding)
                .consumeWindowInsets(shellPadding),
            // Subtle shared-axis style motion: new screens slide in slightly and fade.
            enterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 12 } },
            exitTransition = { fadeOut(tween(160)) },
            popEnterTransition = { fadeIn(tween(220)) },
            popExitTransition = { fadeOut(tween(160)) + slideOutHorizontally(tween(220)) { it / 12 } }
        ) {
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
                var showJoinDialog by rememberSaveable { mutableStateOf(false) }
                HomeScreen(
                    viewModel = appViewModel { HomeViewModel(it.pollRepository) },
                    onOpenPoll = openPoll,
                    onCreatePoll = createPoll,
                    topBarActions = {
                        IconButton(onClick = { showJoinDialog = true }) {
                            Icon(Icons.Outlined.Link, contentDescription = "Join with link")
                        }
                    }
                )
                if (showJoinDialog) {
                    JoinPollDialog(
                        onDismiss = { showJoinDialog = false },
                        onJoin = { pollId, code -> navController.navigate(Routes.pollDetail(pollId, code)) }
                    )
                }
            }
            composable(Routes.MY_POLLS) {
                MyPollsScreen(
                    viewModel = appViewModel { MyPollsViewModel(it.pollRepository, it.authRepository) },
                    onOpenPoll = openPoll,
                    onCreatePoll = createPoll
                )
            }
            composable(Routes.PROFILE) {
                ProfileScreen(
                    viewModel = appViewModel {
                        ProfileViewModel(it.authRepository, it.userRepository, it.pollRepository, it.voteRepository, it.settingsRepository)
                    },
                    onOpenPoll = openPoll,
                    onSeeAllPolls = {
                        navController.navigate(Routes.MY_POLLS) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
            composable(Routes.CREATE_POLL) {
                CreatePollScreen(
                    viewModel = appViewModel { CreatePollViewModel(it.pollRepository, it.authRepository) },
                    onClose = { navController.popBackStack() },
                    onCreated = { pollId ->
                        navController.navigate(Routes.pollDetail(pollId)) {
                            popUpTo(Routes.CREATE_POLL) { inclusive = true }
                        }
                    }
                )
            }
            composable(
                route = Routes.POLL_DETAIL,
                arguments = listOf(
                    navArgument(Routes.ARG_POLL_ID) { type = NavType.StringType },
                    navArgument(Routes.ARG_CODE) { type = NavType.StringType; nullable = true; defaultValue = null }
                ),
                deepLinks = listOf(navDeepLink { uriPattern = PollLinks.URI_PATTERN })
            ) { entry ->
                val pollId = entry.arguments?.getString(Routes.ARG_POLL_ID).orEmpty()
                val code = entry.arguments?.getString(Routes.ARG_CODE)
                PollDetailScreen(
                    viewModel = appViewModel(key = "poll-$pollId") {
                        PollDetailViewModel(pollId, it.pollRepository, it.voteRepository, it.authRepository, inviteCode = code)
                    },
                    onBack = {
                        // Opened from a link with nothing underneath: go to Discover instead of closing the app.
                        if (!navController.popBackStack()) goHome()
                    },
                    onEdit = { navController.navigate(Routes.editPoll(it)) },
                    onDeleted = { navController.popBackStack() }
                )
            }
            composable(
                route = Routes.EDIT_POLL,
                arguments = listOf(navArgument(Routes.ARG_POLL_ID) { type = NavType.StringType })
            ) { entry ->
                val pollId = entry.arguments?.getString(Routes.ARG_POLL_ID).orEmpty()
                EditPollScreen(
                    viewModel = appViewModel(key = "edit-$pollId") {
                        EditPollViewModel(pollId, it.pollRepository, it.authRepository)
                    },
                    onClose = { navController.popBackStack() }
                )
            }
        }
    }
}
