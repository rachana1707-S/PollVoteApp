package com.rachana.pollvoteapp.data.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.rachana.pollvoteapp.data.model.Participation
import com.rachana.pollvoteapp.data.model.PollStatus
import com.rachana.pollvoteapp.utils.Constants
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreVoteRepository(
    private val firestore: FirebaseFirestore,
    private val network: NetworkMonitor
) : VoteRepository {

    private fun pollDoc(pollId: String) =
        firestore.collection(Constants.POLLS_COLLECTION).document(pollId)

    private fun voteDoc(pollId: String, userId: String) =
        pollDoc(pollId).collection(Constants.VOTES_COLLECTION).document(userId)

    private fun participationDoc(userId: String, pollId: String) =
        firestore.collection(Constants.USERS_COLLECTION).document(userId)
            .collection(Constants.PARTICIPATIONS_COLLECTION).document(pollId)

    override fun observeUserVote(pollId: String, userId: String): Flow<String?> =
        voteDoc(pollId, userId).observe().map { if (it.exists()) it.getString("optionId") else null }

    override fun observeParticipations(userId: String): Flow<List<Participation>> =
        firestore.collection(Constants.USERS_COLLECTION).document(userId)
            .collection(Constants.PARTICIPATIONS_COLLECTION)
            .observe()
            .map { snapshot ->
                snapshot.documents.mapNotNull(FirestoreMappers::toParticipation)
                    .sortedByDescending { it.votedAt ?: Long.MAX_VALUE }
            }

    override suspend fun castVote(pollId: String, optionId: String, userId: String): Result<Unit> =
        runCatchingMapped {
            // Transactions already fail offline, but checking first gives a clearer message.
            network.requireOnline()
            val pollRef = pollDoc(pollId)
            val voteRef = voteDoc(pollId, userId)
            firestore.runTransaction { transaction ->
                // Reads first (Firestore requires all reads before writes in a transaction).
                val poll = FirestoreMappers.toPoll(transaction.get(pollRef))
                    ?: throw AppException("This poll no longer exists.")
                val alreadyVoted = transaction.get(voteRef).exists()

                when {
                    alreadyVoted -> throw AppException("You have already voted in this poll.")
                    poll.status() == PollStatus.CLOSED -> throw AppException("This poll has been closed.")
                    poll.status() == PollStatus.EXPIRED -> throw AppException("This poll has expired.")
                }
                val option = poll.option(optionId)
                    ?: throw AppException("That option is no longer available.")

                transaction.set(
                    voteRef,
                    mapOf("optionId" to optionId, "createdAt" to FieldValue.serverTimestamp())
                )
                transaction.update(
                    pollRef,
                    mapOf(
                        "${PollFields.VOTE_COUNTS}.$optionId" to FieldValue.increment(1),
                        PollFields.TOTAL_VOTES to FieldValue.increment(1)
                    )
                )
                transaction.set(
                    participationDoc(userId, pollId),
                    mapOf(
                        "pollTitle" to poll.title,
                        "optionId" to option.id,
                        "optionText" to option.text,
                        "votedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Unit
        }
}
