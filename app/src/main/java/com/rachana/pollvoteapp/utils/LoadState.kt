package com.rachana.pollvoteapp.utils

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

/** The state of a stream of data a screen is displaying. */
sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data class Loaded<T>(val data: T) : LoadState<T>
    data class Failed(val message: String) : LoadState<Nothing>
}

/** Wraps a data stream so it starts in [LoadState.Loading] and turns errors into [LoadState.Failed]. */
fun <T> Flow<T>.asLoadState(): Flow<LoadState<T>> =
    map<T, LoadState<T>> { LoadState.Loaded(it) }
        .onStart { emit(LoadState.Loading) }
        .catch { e -> emit(LoadState.Failed(e.message ?: "Something went wrong. Please try again.")) }

/**
 * Emits the current time now and then every [periodMillis], so screens can re-evaluate
 * time-based state such as poll expiry without the user refreshing.
 */
fun clockTicks(periodMillis: Long = 30_000L): Flow<Long> = flow {
    while (true) {
        emit(System.currentTimeMillis())
        delay(periodMillis)
    }
}
