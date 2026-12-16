package com.rachana.pollvoteapp.utils

import com.rachana.pollvoteapp.data.repository.PermissionDeniedException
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
    /** [accessDenied] is true when the security rules refused the read (e.g. a private poll). */
    data class Failed(val message: String, val accessDenied: Boolean = false) : LoadState<Nothing>
}

/** Wraps a data stream so it starts in [LoadState.Loading] and turns errors into [LoadState.Failed]. */
fun <T> Flow<T>.asLoadState(): Flow<LoadState<T>> =
    map<T, LoadState<T>> { LoadState.Loaded(it) }
        .onStart { emit(LoadState.Loading) }
        .catch { e ->
            emit(
                LoadState.Failed(
                    message = e.message ?: "Something went wrong. Please try again.",
                    accessDenied = e is PermissionDeniedException
                )
            )
        }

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
