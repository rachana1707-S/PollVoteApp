package com.rachana.pollvoteapp.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.rachana.pollvoteapp.data.model.User
import com.rachana.pollvoteapp.utils.Constants
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreUserRepository(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val network: NetworkMonitor
) : UserRepository {

    private fun userDoc(uid: String) = firestore.collection(Constants.USERS_COLLECTION).document(uid)

    override fun observeUser(uid: String): Flow<User?> =
        userDoc(uid).observe().map(FirestoreMappers::toUser)

    override suspend fun updateProfile(uid: String, displayName: String, bio: String): Result<Unit> =
        runCatchingMapped {
            network.requireOnline()
            val doc = userDoc(uid)
            if (doc.get().await().exists()) {
                doc.update(mapOf("displayName" to displayName.trim(), "bio" to bio.trim())).await()
            } else {
                doc.set(
                    mapOf(
                        "displayName" to displayName.trim(),
                        "email" to auth.currentUser?.email.orEmpty(),
                        "bio" to bio.trim(),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            // Keep the Auth profile in sync: it supplies the creator name on new polls.
            auth.currentUser?.updateProfile(userProfileChangeRequest { this.displayName = displayName.trim() })
                ?.await()
            Unit
        }
}
