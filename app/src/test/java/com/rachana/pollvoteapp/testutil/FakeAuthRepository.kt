package com.rachana.pollvoteapp.testutil

import com.rachana.pollvoteapp.data.repository.AppException
import com.rachana.pollvoteapp.data.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** In-memory [AuthRepository] for ViewModel tests. */
class FakeAuthRepository(
    userId: String? = null,
    override var currentUserName: String = "Test User"
) : AuthRepository {
    private val authState = MutableStateFlow(userId)
    private val accounts = mutableMapOf<String, String>() // email -> password

    var failNextWith: String? = null
    var loginCalls = 0
    var resetEmailsSent = mutableListOf<String>()

    override val currentUserId: String? get() = authState.value

    override var currentUserEmail: String = "test@example.com"

    override fun observeAuthState(): Flow<String?> = authState

    fun addAccount(email: String, password: String) {
        accounts[email] = password
    }

    private fun consumeFailure(): Result<Unit>? =
        failNextWith?.let { failNextWith = null; Result.failure(AppException(it)) }

    override suspend fun register(name: String, email: String, password: String): Result<Unit> {
        consumeFailure()?.let { return it }
        if (email in accounts) return Result.failure(AppException("An account with this email already exists."))
        accounts[email] = password
        currentUserName = name
        authState.value = "uid-$email"
        return Result.success(Unit)
    }

    override suspend fun login(email: String, password: String): Result<Unit> {
        loginCalls++
        consumeFailure()?.let { return it }
        if (accounts[email] != password) return Result.failure(AppException("Incorrect email or password."))
        authState.value = "uid-$email"
        return Result.success(Unit)
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> {
        consumeFailure()?.let { return it }
        resetEmailsSent += email
        return Result.success(Unit)
    }

    override fun logout() {
        authState.value = null
    }
}
