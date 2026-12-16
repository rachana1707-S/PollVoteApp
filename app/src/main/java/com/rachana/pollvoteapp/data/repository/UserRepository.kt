package com.rachana.pollvoteapp.data.repository

import com.rachana.pollvoteapp.data.model.User
import kotlinx.coroutines.flow.Flow

interface UserRepository {
    /** The user's own profile, live. Emits null if the profile document doesn't exist. */
    fun observeUser(uid: String): Flow<User?>

    /** Updates name and bio; creates the profile document if an older account is missing one. */
    suspend fun updateProfile(uid: String, displayName: String, bio: String): Result<Unit>
}
