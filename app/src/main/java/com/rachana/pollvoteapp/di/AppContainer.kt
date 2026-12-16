package com.rachana.pollvoteapp.di

import android.content.Context
import com.rachana.pollvoteapp.BuildConfig
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.rachana.pollvoteapp.data.repository.AndroidNetworkMonitor
import com.rachana.pollvoteapp.data.repository.AuthRepository
import com.rachana.pollvoteapp.data.repository.FirebaseAuthRepository
import com.rachana.pollvoteapp.data.repository.FirestorePollRepository
import com.rachana.pollvoteapp.data.repository.FirestoreUserRepository
import com.rachana.pollvoteapp.data.repository.FirestoreVoteRepository
import com.rachana.pollvoteapp.data.repository.NetworkMonitor
import com.rachana.pollvoteapp.data.repository.PollRepository
import com.rachana.pollvoteapp.data.repository.SettingsRepository
import com.rachana.pollvoteapp.data.repository.SharedPreferencesSettingsRepository
import com.rachana.pollvoteapp.data.repository.UserRepository
import com.rachana.pollvoteapp.data.repository.VoteRepository

/**
 * Manual dependency container. Created once in [com.rachana.pollvoteapp.PollVoteApp]
 * and shared by every screen, so all ViewModels talk to the same repository instances.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val auth: FirebaseAuth by lazy {
        FirebaseAuth.getInstance().apply {
            if (BuildConfig.USE_FIREBASE_EMULATORS) useEmulator(BuildConfig.FIREBASE_EMULATOR_HOST, AUTH_EMULATOR_PORT)
        }
    }
    private val firestore: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance().apply {
            if (BuildConfig.USE_FIREBASE_EMULATORS) useEmulator(BuildConfig.FIREBASE_EMULATOR_HOST, FIRESTORE_EMULATOR_PORT)
        }
    }

    val authRepository: AuthRepository by lazy { FirebaseAuthRepository(auth, firestore) }
    val networkMonitor: NetworkMonitor by lazy { AndroidNetworkMonitor(appContext) }
    val userRepository: UserRepository by lazy { FirestoreUserRepository(auth, firestore, networkMonitor) }
    val pollRepository: PollRepository by lazy { FirestorePollRepository(firestore, networkMonitor) }
    val voteRepository: VoteRepository by lazy { FirestoreVoteRepository(firestore, networkMonitor) }
    val settingsRepository: SettingsRepository by lazy { SharedPreferencesSettingsRepository(appContext) }

    private companion object {
        // Must match firebase.json.
        const val AUTH_EMULATOR_PORT = 9099
        const val FIRESTORE_EMULATOR_PORT = 8181
    }
}
