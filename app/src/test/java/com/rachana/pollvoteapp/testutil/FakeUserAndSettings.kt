package com.rachana.pollvoteapp.testutil

import com.rachana.pollvoteapp.data.model.User
import com.rachana.pollvoteapp.data.repository.AppException
import com.rachana.pollvoteapp.data.repository.SettingsRepository
import com.rachana.pollvoteapp.data.repository.ThemeMode
import com.rachana.pollvoteapp.data.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map

class FakeUserRepository : UserRepository {
    val users = MutableStateFlow<Map<String, User>>(emptyMap())
    var failNextUpdateWith: String? = null

    override fun observeUser(uid: String): Flow<User?> = users.map { it[uid] }

    override suspend fun updateProfile(uid: String, displayName: String, bio: String): Result<Unit> = runCatching {
        failNextUpdateWith?.let { failNextUpdateWith = null; throw AppException(it) }
        val existing = users.value[uid] ?: User(uid = uid)
        users.value = users.value + (uid to existing.copy(displayName = displayName.trim(), bio = bio.trim()))
    }
}

class FakeSettingsRepository : SettingsRepository {
    override val themeMode = MutableStateFlow(ThemeMode.SYSTEM)
    override fun setThemeMode(mode: ThemeMode) {
        themeMode.value = mode
    }
}
