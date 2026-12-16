package com.rachana.pollvoteapp.data.repository

import com.rachana.pollvoteapp.data.model.Participation
import kotlinx.coroutines.flow.Flow

interface VoteRepository {
    /** The option the user voted for in this poll, or null if they haven't voted. Live. */
    fun observeUserVote(pollId: String, userId: String): Flow<String?>

    /** Polls the user has voted in, most recent first. Live. */
    fun observeParticipations(userId: String): Flow<List<Participation>>

    /**
     * Records [userId]'s vote for [optionId] in one atomic transaction that creates the vote,
     * increments the poll's counters and stores the participation record. Fails if the user has
     * already voted or the poll is closed/expired; the security rules enforce the same conditions.
     */
    suspend fun castVote(pollId: String, optionId: String, userId: String): Result<Unit>
}
