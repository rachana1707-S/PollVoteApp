package com.rachana.pollvoteapp.data.model

/**
 * A poll stored at `polls/{pollId}`.
 *
 * Vote totals are kept on the poll document itself (`voteCounts` map + `totalVotes`) and updated
 * atomically with each vote, so reading results never requires scanning individual votes.
 */
data class Poll(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: PollCategory = PollCategory.GENERAL,
    val options: List<PollOption> = emptyList(),
    val totalVotes: Long = 0,
    val creatorId: String = "",
    val creatorName: String = "",
    val createdAt: Long? = null,
    val updatedAt: Long? = null,
    val expiresAt: Long? = null,
    val closed: Boolean = false,
    val visibility: PollVisibility = PollVisibility.PUBLIC
) {
    fun status(now: Long = System.currentTimeMillis()): PollStatus = when {
        closed -> PollStatus.CLOSED
        expiresAt != null && expiresAt <= now -> PollStatus.EXPIRED
        else -> PollStatus.ACTIVE
    }

    fun isOpen(now: Long = System.currentTimeMillis()) = status(now) == PollStatus.ACTIVE

    fun isCreatedBy(userId: String?) = userId != null && userId == creatorId

    fun option(optionId: String): PollOption? = options.firstOrNull { it.id == optionId }
}

/** One answer choice. [id] is stable for the life of the poll; [text] is what voters see. */
data class PollOption(
    val id: String = "",
    val text: String = "",
    val voteCount: Long = 0
)

enum class PollStatus(val label: String) {
    ACTIVE("Active"),
    CLOSED("Closed"),
    EXPIRED("Expired")
}

enum class PollVisibility(val firestoreValue: String, val label: String) {
    PUBLIC("public", "Public"),
    PRIVATE("private", "Private");

    companion object {
        fun fromFirestore(value: String?) = entries.firstOrNull { it.firestoreValue == value } ?: PUBLIC
    }
}

/** Fixed category list. The `firestoreValue`s are also whitelisted in `firestore.rules`. */
enum class PollCategory(val firestoreValue: String, val label: String) {
    GENERAL("general", "General"),
    TECHNOLOGY("technology", "Technology"),
    EDUCATION("education", "Education"),
    SPORTS("sports", "Sports"),
    ENTERTAINMENT("entertainment", "Entertainment"),
    FOOD("food", "Food & Drink"),
    TRAVEL("travel", "Travel"),
    LIFESTYLE("lifestyle", "Lifestyle"),
    OTHER("other", "Other");

    companion object {
        fun fromFirestore(value: String?) = entries.firstOrNull { it.firestoreValue == value } ?: GENERAL
    }
}

/** Input for creating a poll, before it has an ID or creator information. */
data class NewPoll(
    val title: String,
    val description: String,
    val category: PollCategory,
    val options: List<String>,
    val expiresAt: Long?,
    val visibility: PollVisibility
)

/** Fields a creator may change after publishing. Options are fixed so existing votes stay valid. */
data class PollEdit(
    val title: String,
    val description: String,
    val category: PollCategory,
    val expiresAt: Long?
)
