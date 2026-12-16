package com.rachana.pollvoteapp.di

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.rachana.pollvoteapp.data.repository.AuthRepository
import com.rachana.pollvoteapp.data.repository.FirebaseAuthRepository
import com.rachana.pollvoteapp.data.repository.FirestorePollRepository
import com.rachana.pollvoteapp.data.repository.FirestoreUserRepository
import com.rachana.pollvoteapp.data.repository.FirestoreVoteRepository
import com.rachana.pollvoteapp.data.repository.PollRepository
import com.rachana.pollvoteapp.data.repository.UserRepository
import com.rachana.pollvoteapp.data.repository.VoteRepository

/**
 * Manual dependency container. Created once in [com.rachana.pollvoteapp.PollVoteApp]
 * and shared by every screen, so all ViewModels talk to the same repository instances.
 */
class AppContainer {
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    val authRepository: AuthRepository by lazy { FirebaseAuthRepository(auth, firestore) }
    val userRepository: UserRepository by lazy { FirestoreUserRepository(auth, firestore) }
    val pollRepository: PollRepository by lazy { FirestorePollRepository(firestore) }
    val voteRepository: VoteRepository by lazy { FirestoreVoteRepository(firestore) }
}
