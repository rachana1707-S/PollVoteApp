package com.rachana.pollvoteapp.data.repository

import kotlinx.coroutines.flow.Flow

/** Authentication operations. Implemented by [FirebaseAuthRepository]. */
interface AuthRepository {
    /** The signed-in user's ID, or null when signed out. */
    val currentUserId: String?

    /** The signed-in user's display name, or an empty string. */
    val currentUserName: String

    /** The signed-in user's email, or an empty string. */
    val currentUserEmail: String

    /** Emits the current user ID whenever the auth state changes (null when signed out). */
    fun observeAuthState(): Flow<String?>

    suspend fun register(name: String, email: String, password: String): Result<Unit>

    suspend fun login(email: String, password: String): Result<Unit>

    suspend fun sendPasswordReset(email: String): Result<Unit>

    fun logout()
}
