package com.rachana.pollvoteapp.di

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.rachana.pollvoteapp.PollVoteApp

/** Returns the application-wide [AppContainer]. */
@Composable
fun appContainer(): AppContainer =
    (LocalContext.current.applicationContext as PollVoteApp).container

/**
 * Creates a ViewModel whose dependencies come from the [AppContainer].
 *
 * Usage: `val vm = appViewModel { LoginViewModel(it.authRepository) }`
 */
@Composable
inline fun <reified VM : ViewModel> appViewModel(
    key: String? = null,
    crossinline create: (AppContainer) -> VM
): VM {
    val container = appContainer()
    return viewModel(
        key = key,
        factory = viewModelFactory { initializer { create(container) } }
    )
}
