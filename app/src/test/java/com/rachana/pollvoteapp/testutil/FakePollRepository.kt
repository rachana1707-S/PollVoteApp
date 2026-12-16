package com.rachana.pollvoteapp.testutil

import com.rachana.pollvoteapp.data.model.NewPoll
import com.rachana.pollvoteapp.data.model.Poll
import com.rachana.pollvoteapp.data.model.PollEdit
import com.rachana.pollvoteapp.data.model.PollOption
import com.rachana.pollvoteapp.data.model.PollVisibility
import com.rachana.pollvoteapp.data.repository.AppException
import com.rachana.pollvoteapp.data.repository.PermissionDeniedException
import com.rachana.pollvoteapp.data.repository.PollRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/**
 * In-memory [PollRepository] that mimics the Firestore implementation closely enough for
 * ViewModel tests, including private-poll access and owner-only management.
 */
class FakePollRepository(
    var currentUserId: () -> String? = { null }
) : PollRepository {
    val polls = MutableStateFlow<Map<String, Poll>>(emptyMap())
    val accessCodes = mutableMapOf<String, String>()
    val members = mutableMapOf<String, MutableSet<String>>()

    /** When set, the next stream subscription fails with this message (then clears). */
    var failNextObserveWith: String? = null
    /** When set, the next write fails with this message (then clears). */
    var failNextWriteWith: String? = null

    var now: () -> Long = { System.currentTimeMillis() }
    private var nextId = 1

    fun seed(vararg poll: Poll) {
        polls.value = polls.value + poll.associateBy { it.id }
    }

    private fun <T> stream(block: () -> Flow<T>): Flow<T> = flow {
        failNextObserveWith?.let { failNextObserveWith = null; throw AppException(it) }
        block().collect { emit(it) }
    }

    private fun consumeWriteFailure() {
        failNextWriteWith?.let { failNextWriteWith = null; throw AppException(it) }
    }

    private fun requireOwner(pollId: String): Poll {
        val poll = polls.value[pollId] ?: throw AppException("This item no longer exists.")
        if (poll.creatorId != currentUserId()) throw AppException("You don't have permission to do that.")
        return poll
    }

    override fun observePublicPolls(): Flow<List<Poll>> = stream {
        polls.map { all -> all.values.filter { it.visibility == PollVisibility.PUBLIC }.sortedByDescending { it.createdAt } }
    }

    override fun observePollsCreatedBy(userId: String): Flow<List<Poll>> = stream {
        polls.map { all -> all.values.filter { it.creatorId == userId }.sortedByDescending { it.createdAt } }
    }

    override fun observePoll(pollId: String): Flow<Poll?> = stream {
        polls.map { all ->
            val poll = all[pollId]
            val uid = currentUserId()
            if (poll != null && poll.visibility == PollVisibility.PRIVATE &&
                poll.creatorId != uid && uid !in members[pollId].orEmpty()
            ) {
                throw PermissionDeniedException("You don't have permission to do that.")
            }
            poll
        }
    }

    override suspend fun createPoll(newPoll: NewPoll, creatorId: String, creatorName: String): Result<String> =
        runCatching {
            consumeWriteFailure()
            val id = "poll${nextId++}"
            seed(
                Poll(
                    id = id,
                    title = newPoll.title.trim(),
                    description = newPoll.description.trim(),
                    category = newPoll.category,
                    options = newPoll.options.mapIndexed { i, text -> PollOption("o${i + 1}", text.trim()) },
                    creatorId = creatorId,
                    creatorName = creatorName,
                    createdAt = now(),
                    updatedAt = now(),
                    expiresAt = newPoll.expiresAt,
                    visibility = newPoll.visibility
                )
            )
            if (newPoll.visibility == PollVisibility.PRIVATE) accessCodes[id] = "ABC234"
            id
        }

    override fun observeAccessCode(pollId: String): Flow<String?> = stream {
        polls.map { requireOwner(pollId); accessCodes[pollId] }
    }

    override suspend fun joinPrivatePoll(pollId: String, userId: String, accessCode: String): Result<Unit> =
        runCatching {
            consumeWriteFailure()
            if (accessCodes[pollId] != accessCode.uppercase()) {
                throw AppException("That access code is not valid for this poll.")
            }
            members.getOrPut(pollId) { mutableSetOf() } += userId
            polls.value = polls.value.toMap() // re-emit so observers re-evaluate access
        }

    override suspend fun updatePoll(pollId: String, edit: PollEdit): Result<Unit> = runCatching {
        consumeWriteFailure()
        val poll = requireOwner(pollId)
        seed(
            poll.copy(
                title = edit.title.trim(),
                description = edit.description.trim(),
                category = edit.category,
                expiresAt = edit.expiresAt,
                updatedAt = now()
            )
        )
    }

    override suspend fun closePoll(pollId: String): Result<Unit> = runCatching {
        consumeWriteFailure()
        seed(requireOwner(pollId).copy(closed = true))
    }

    override suspend fun deletePoll(pollId: String): Result<Unit> = runCatching {
        consumeWriteFailure()
        requireOwner(pollId)
        polls.value = polls.value - pollId
        accessCodes -= pollId
    }
}

/** Builds a poll for tests with sensible defaults. */
fun testPoll(
    id: String,
    title: String = "Poll $id",
    creatorId: String = "alice",
    counts: List<Long> = listOf(0, 0),
    createdAt: Long = 0,
    expiresAt: Long? = null,
    closed: Boolean = false,
    visibility: PollVisibility = PollVisibility.PUBLIC,
    category: com.rachana.pollvoteapp.data.model.PollCategory = com.rachana.pollvoteapp.data.model.PollCategory.GENERAL,
    description: String = ""
) = Poll(
    id = id,
    title = title,
    description = description,
    category = category,
    options = counts.mapIndexed { i, c -> PollOption("o${i + 1}", "Option ${i + 1}", c) },
    totalVotes = counts.sum(),
    creatorId = creatorId,
    creatorName = "Alice",
    createdAt = createdAt,
    expiresAt = expiresAt,
    closed = closed,
    visibility = visibility
)
