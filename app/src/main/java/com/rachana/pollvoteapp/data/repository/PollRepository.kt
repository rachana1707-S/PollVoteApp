package com.rachana.pollvoteapp.data.repository

import com.rachana.pollvoteapp.data.model.NewPoll
import com.rachana.pollvoteapp.data.model.Poll
import com.rachana.pollvoteapp.data.model.PollEdit
import kotlinx.coroutines.flow.Flow

/** Poll storage. Streams are real-time and stop listening when their collector is cancelled. */
interface PollRepository {
    /** All public polls, newest first. */
    fun observePublicPolls(): Flow<List<Poll>>

    /** Polls created by [userId] (public and private), newest first. */
    fun observePollsCreatedBy(userId: String): Flow<List<Poll>>

    /**
     * A single poll; emits null if it does not exist. Fails with a permission error if the poll
     * is private and the user is neither its creator nor a member who joined with the access code.
     */
    fun observePoll(pollId: String): Flow<Poll?>

    /**
     * Creates a poll and returns its ID. Private polls also get a random access code, stored in a
     * document only the creator can read (see [observeAccessCode]).
     */
    suspend fun createPoll(newPoll: NewPoll, creatorId: String, creatorName: String): Result<String>

    /** The access code of a private poll. Only readable by the poll's creator. */
    fun observeAccessCode(pollId: String): Flow<String?>

    /**
     * Grants [userId] access to a private poll. The security rules accept the membership only if
     * [accessCode] matches the poll's secret code.
     */
    suspend fun joinPrivatePoll(pollId: String, userId: String, accessCode: String): Result<Unit>

    suspend fun updatePoll(pollId: String, edit: PollEdit): Result<Unit>

    suspend fun closePoll(pollId: String): Result<Unit>

    suspend fun deletePoll(pollId: String): Result<Unit>
}
