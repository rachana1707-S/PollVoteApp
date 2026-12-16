package com.rachana.pollvoteapp.di

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.rachana.pollvoteapp.data.repository.AuthRepository
import com.rachana.pollvoteapp.data.repository.FirebaseAuthRepository
import com.rachana.pollvoteapp.data.repository.PollRepository
import com.rachana.pollvoteapp.data.repository.VoteRepository

/**
 * Manual dependency container. Created once in [com.rachana.pollvoteapp.PollVoteApp]
 * and shared by every screen, so all ViewModels talk to the same repository instances.
 */
class AppContainer {
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    val authRepository: AuthRepository by lazy { FirebaseAuthRepository(auth, firestore) }
    val pollRepository: PollRepository by lazy { PollRepository(firestore) }
    val voteRepository: VoteRepository by lazy { VoteRepository(firestore) }
}
