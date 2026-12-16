package com.rachana.pollvoteapp.data.repository

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreException.Code

/** Errors that carry a message safe to show directly to the user. */
open class AppException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** The security rules denied the request, e.g. reading a private poll without access. */
class PermissionDeniedException(message: String, cause: Throwable? = null) : AppException(message, cause)

/** Translates Firebase exceptions into short, user-facing messages. */
object ErrorMapper {
    fun toMessage(error: Throwable): String = when (error) {
        is AppException -> error.message ?: GENERIC
        is FirebaseNetworkException -> "No internet connection. Check your network and try again."
        is FirebaseTooManyRequestsException -> "Too many attempts. Please wait a moment and try again."
        is FirebaseAuthWeakPasswordException -> "That password is too weak."
        is FirebaseAuthUserCollisionException -> "An account with this email already exists."
        is FirebaseAuthInvalidUserException -> "No account found for this email, or it has been disabled."
        is FirebaseAuthInvalidCredentialsException -> "Incorrect email or password."
        is FirebaseFirestoreException -> firestoreMessage(error.code)
        else -> GENERIC
    }

    /** Wraps any failure in an [AppException], preserving permission denials as their own type. */
    fun toAppException(error: Throwable): AppException = when {
        error is AppException -> error
        error is FirebaseFirestoreException && error.code == Code.PERMISSION_DENIED ->
            PermissionDeniedException(toMessage(error), error)
        else -> AppException(toMessage(error), error)
    }

    private fun firestoreMessage(code: Code): String = when (code) {
        Code.PERMISSION_DENIED -> "You don't have permission to do that."
        Code.NOT_FOUND -> "This item no longer exists."
        Code.UNAVAILABLE, Code.DEADLINE_EXCEEDED ->
            "Can't reach the server. Check your connection and try again."
        Code.ABORTED -> "Too many people are doing this at once. Please try again."
        Code.UNAUTHENTICATED -> "Your session has expired. Please sign in again."
        else -> GENERIC
    }

    private const val GENERIC = "Something went wrong. Please try again."
}

/** Runs [block] and wraps any failure in a [Result] carrying a user-facing [AppException]. */
internal suspend fun <T> runCatchingMapped(block: suspend () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e.findAppException() ?: ErrorMapper.toAppException(e))
    }

/**
 * Firestore wraps exceptions thrown inside a transaction, so look through the cause chain
 * for one we raised deliberately (e.g. "You have already voted").
 */
private fun Throwable.findAppException(): AppException? =
    generateSequence(this) { it.cause }.take(5).filterIsInstance<AppException>().firstOrNull()
