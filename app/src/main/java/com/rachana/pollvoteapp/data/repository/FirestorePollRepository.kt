package com.rachana.pollvoteapp.data.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.rachana.pollvoteapp.data.model.NewPoll
import com.rachana.pollvoteapp.data.model.Poll
import com.rachana.pollvoteapp.data.model.PollEdit
import com.rachana.pollvoteapp.data.model.PollVisibility
import com.rachana.pollvoteapp.data.repository.FirestoreMappers.toTimestamp
import com.rachana.pollvoteapp.domain.AccessCode
import com.rachana.pollvoteapp.utils.Constants
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestorePollRepository(
    private val firestore: FirebaseFirestore,
    private val network: NetworkMonitor
) : PollRepository {

    private val polls get() = firestore.collection(Constants.POLLS_COLLECTION)

    private fun secretDoc(pollId: String) =
        polls.document(pollId).collection(Constants.SECRETS_COLLECTION).document(Constants.ACCESS_DOC)

    private fun membersOf(pollId: String) =
        polls.document(pollId).collection(Constants.MEMBERS_COLLECTION)

    // Sorting happens client-side so these queries need no composite index.
    override fun observePublicPolls(): Flow<List<Poll>> =
        polls.whereEqualTo(PollFields.VISIBILITY, PollVisibility.PUBLIC.firestoreValue)
            .observe()
            .map { snapshot -> snapshot.documents.mapNotNull(FirestoreMappers::toPoll).newestFirst() }

    override fun observePollsCreatedBy(userId: String): Flow<List<Poll>> =
        polls.whereEqualTo(PollFields.CREATOR_ID, userId)
            .observe()
            .map { snapshot -> snapshot.documents.mapNotNull(FirestoreMappers::toPoll).newestFirst() }

    override fun observePoll(pollId: String): Flow<Poll?> =
        polls.document(pollId).observe().map(FirestoreMappers::toPoll)

    override suspend fun createPoll(
        newPoll: NewPoll,
        creatorId: String,
        creatorName: String
    ): Result<String> = runCatchingMapped {
        network.requireOnline()
        val pollRef = polls.document()
        val optionIds = newPoll.options.indices.map { "o${it + 1}" }
        val data = mapOf(
            PollFields.TITLE to newPoll.title.trim(),
            PollFields.DESCRIPTION to newPoll.description.trim(),
            PollFields.CATEGORY to newPoll.category.firestoreValue,
            PollFields.OPTIONS to newPoll.options.mapIndexed { i, text ->
                mapOf("id" to optionIds[i], "text" to text.trim())
            },
            PollFields.VOTE_COUNTS to optionIds.associateWith { 0 },
            PollFields.TOTAL_VOTES to 0,
            PollFields.CREATOR_ID to creatorId,
            PollFields.CREATOR_NAME to creatorName,
            PollFields.CREATED_AT to FieldValue.serverTimestamp(),
            PollFields.UPDATED_AT to FieldValue.serverTimestamp(),
            PollFields.EXPIRES_AT to newPoll.expiresAt?.toTimestamp(),
            PollFields.CLOSED to false,
            PollFields.VISIBILITY to newPoll.visibility.firestoreValue
        )
        // The poll and its secret are written together: the rules reject a private poll
        // that arrives without an access code.
        firestore.batch().apply {
            set(pollRef, data)
            if (newPoll.visibility == PollVisibility.PRIVATE) {
                set(secretDoc(pollRef.id), mapOf("code" to AccessCode.generate()))
            }
        }.commit().await()
        pollRef.id
    }

    override fun observeAccessCode(pollId: String): Flow<String?> =
        secretDoc(pollId).observe().map { it.getString("code") }

    override suspend fun joinPrivatePoll(
        pollId: String,
        userId: String,
        accessCode: String
    ): Result<Unit> = runCatchingMapped {
        network.requireOnline()
        try {
            membersOf(pollId).document(userId).set(
                mapOf(
                    "code" to AccessCode.normalize(accessCode),
                    "joinedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: FirebaseFirestoreException) {
            // The rules compare the code server-side; a mismatch (or a missing poll) is a denial.
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                throw AppException("That access code is not valid for this poll.", e)
            }
            throw e
        }
        Unit
    }

    override suspend fun updatePoll(pollId: String, edit: PollEdit): Result<Unit> = runCatchingMapped {
        network.requireOnline()
        polls.document(pollId).update(
            mapOf(
                PollFields.TITLE to edit.title.trim(),
                PollFields.DESCRIPTION to edit.description.trim(),
                PollFields.CATEGORY to edit.category.firestoreValue,
                PollFields.EXPIRES_AT to edit.expiresAt?.toTimestamp(),
                PollFields.UPDATED_AT to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }

    override suspend fun closePoll(pollId: String): Result<Unit> = runCatchingMapped {
        network.requireOnline()
        polls.document(pollId).update(
            mapOf(
                PollFields.CLOSED to true,
                PollFields.UPDATED_AT to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }

    /**
     * Deletes the poll together with its access secret and member list. Individual vote documents
     * are private to each voter, so they are left behind but become unreachable once the poll is
     * gone (a Cloud Function could clean them up; see README "Future improvements").
     */
    override suspend fun deletePoll(pollId: String): Result<Unit> = runCatchingMapped {
        network.requireOnline()
        val members = membersOf(pollId).get().await()
        // A batch holds at most 500 writes; delete members in chunks, then the poll itself.
        members.documents.chunked(400).forEach { chunk ->
            firestore.batch().apply { chunk.forEach { delete(it.reference) } }.commit().await()
        }
        firestore.batch().apply {
            delete(secretDoc(pollId))
            delete(polls.document(pollId))
        }.commit().await()
        Unit
    }

    private fun List<Poll>.newestFirst() = sortedByDescending { it.createdAt ?: Long.MAX_VALUE }
}
