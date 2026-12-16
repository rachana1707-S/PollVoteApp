package com.rachana.pollvoteapp.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.rachana.pollvoteapp.utils.Constants
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirebaseAuthRepository(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : AuthRepository {

    override val currentUserId: String? get() = auth.currentUser?.uid

    override val currentUserName: String get() = auth.currentUser?.displayName.orEmpty()

    override val currentUserEmail: String get() = auth.currentUser?.email.orEmpty()

    override fun observeAuthState(): Flow<String?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.uid) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    override suspend fun register(name: String, email: String, password: String): Result<Unit> =
        runCatchingMapped {
            val user = auth.createUserWithEmailAndPassword(email.trim(), password).await().user
                ?: throw AppException("Registration failed. Please try again.")
            user.updateProfile(userProfileChangeRequest { displayName = name.trim() }).await()
            firestore.collection(Constants.USERS_COLLECTION).document(user.uid).set(
                mapOf(
                    "displayName" to name.trim(),
                    "email" to email.trim(),
                    "bio" to "",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    override suspend fun login(email: String, password: String): Result<Unit> =
        runCatchingMapped {
            auth.signInWithEmailAndPassword(email.trim(), password).await()
            Unit
        }

    override suspend fun sendPasswordReset(email: String): Result<Unit> =
        runCatchingMapped {
            auth.sendPasswordResetEmail(email.trim()).await()
            Unit
        }

    override fun logout() = auth.signOut()
}
