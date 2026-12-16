package com.rachana.pollvoteapp.testutil

import com.rachana.pollvoteapp.data.model.Participation
import com.rachana.pollvoteapp.data.model.PollStatus
import com.rachana.pollvoteapp.data.repository.AppException
import com.rachana.pollvoteapp.data.repository.VoteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * In-memory [VoteRepository] with the same guarantees as the Firestore transaction + rules:
 * one vote per user per poll, no votes on closed/expired polls, counters updated atomically.
 */
class FakeVoteRepository(private val polls: FakePollRepository) : VoteRepository {
    /** pollId -> (userId -> optionId) */
    val votes = MutableStateFlow<Map<String, Map<String, String>>>(emptyMap())
    val participations = MutableStateFlow<Map<String, List<Participation>>>(emptyMap())
    private val mutex = Mutex()

    var failNextVoteWith: String? = null
    var castVoteCalls = 0

    override fun observeUserVote(pollId: String, userId: String): Flow<String?> =
        votes.map { it[pollId]?.get(userId) }

    override fun observeParticipations(userId: String): Flow<List<Participation>> =
        participations.map { it[userId].orEmpty().sortedByDescending { p -> p.votedAt } }

    override suspend fun castVote(pollId: String, optionId: String, userId: String): Result<Unit> = runCatching {
        castVoteCalls++
        failNextVoteWith?.let { failNextVoteWith = null; throw AppException(it) }
        mutex.withLock {
            val poll = polls.polls.value[pollId] ?: throw AppException("This poll no longer exists.")
            if (votes.value[pollId]?.containsKey(userId) == true) throw AppException("You have already voted in this poll.")
            when (poll.status(polls.now())) {
                PollStatus.CLOSED -> throw AppException("This poll has been closed.")
                PollStatus.EXPIRED -> throw AppException("This poll has expired.")
                PollStatus.ACTIVE -> Unit
            }
            val option = poll.option(optionId) ?: throw AppException("That option is no longer available.")

            votes.value = votes.value + (pollId to (votes.value[pollId].orEmpty() + (userId to optionId)))
            polls.seed(
                poll.copy(
                    totalVotes = poll.totalVotes + 1,
                    options = poll.options.map { if (it.id == optionId) it.copy(voteCount = it.voteCount + 1) else it }
                )
            )
            val record = Participation(pollId, poll.title, option.id, option.text, polls.now())
            participations.value = participations.value + (userId to (participations.value[userId].orEmpty() + record))
        }
    }
}
