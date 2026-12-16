package com.rachana.pollvoteapp.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.rachana.pollvoteapp.data.model.Participation
import com.rachana.pollvoteapp.data.model.Poll
import com.rachana.pollvoteapp.data.model.PollCategory
import com.rachana.pollvoteapp.data.model.PollOption
import com.rachana.pollvoteapp.data.model.PollVisibility
import com.rachana.pollvoteapp.data.model.User

/**
 * Explicit Firestore <-> model mapping. Done by hand (instead of `toObject`) so that
 * timestamps, enums and the options/voteCounts split are handled in one obvious place.
 */
internal object FirestoreMappers {

    /** Pending server timestamps resolve to the local estimate instead of null. */
    private val ESTIMATE = ServerTimestampBehavior.ESTIMATE

    fun Timestamp?.toMillis(): Long? = this?.toDate()?.time

    fun Long.toTimestamp(): Timestamp = Timestamp(java.util.Date(this))

    fun toPoll(doc: DocumentSnapshot): Poll? {
        if (!doc.exists()) return null
        val counts = (doc.get(PollFields.VOTE_COUNTS) as? Map<*, *>).orEmpty()
        @Suppress("UNCHECKED_CAST")
        val rawOptions = doc.get(PollFields.OPTIONS) as? List<Map<String, Any?>> ?: emptyList()
        val options = rawOptions.map { raw ->
            val id = raw["id"] as? String ?: ""
            PollOption(
                id = id,
                text = raw["text"] as? String ?: "",
                voteCount = (counts[id] as? Number)?.toLong() ?: 0L
            )
        }
        return Poll(
            id = doc.id,
            title = doc.getString(PollFields.TITLE).orEmpty(),
            description = doc.getString(PollFields.DESCRIPTION).orEmpty(),
            category = PollCategory.fromFirestore(doc.getString(PollFields.CATEGORY)),
            options = options,
            totalVotes = doc.getLong(PollFields.TOTAL_VOTES) ?: 0L,
            creatorId = doc.getString(PollFields.CREATOR_ID).orEmpty(),
            creatorName = doc.getString(PollFields.CREATOR_NAME).orEmpty(),
            createdAt = doc.getTimestamp(PollFields.CREATED_AT, ESTIMATE).toMillis(),
            updatedAt = doc.getTimestamp(PollFields.UPDATED_AT, ESTIMATE).toMillis(),
            expiresAt = doc.getTimestamp(PollFields.EXPIRES_AT).toMillis(),
            closed = doc.getBoolean(PollFields.CLOSED) ?: false,
            visibility = PollVisibility.fromFirestore(doc.getString(PollFields.VISIBILITY))
        )
    }

    fun toUser(doc: DocumentSnapshot): User? {
        if (!doc.exists()) return null
        return User(
            uid = doc.id,
            displayName = doc.getString("displayName").orEmpty(),
            email = doc.getString("email").orEmpty(),
            bio = doc.getString("bio").orEmpty(),
            createdAt = doc.getTimestamp("createdAt", ESTIMATE).toMillis()
        )
    }

    fun toParticipation(doc: DocumentSnapshot): Participation? {
        if (!doc.exists()) return null
        return Participation(
            pollId = doc.id,
            pollTitle = doc.getString("pollTitle").orEmpty(),
            optionId = doc.getString("optionId").orEmpty(),
            optionText = doc.getString("optionText").orEmpty(),
            votedAt = doc.getTimestamp("votedAt", ESTIMATE).toMillis()
        )
    }
}

/** Field names of a poll document; mirrored in `firestore.rules`. */
internal object PollFields {
    const val TITLE = "title"
    const val DESCRIPTION = "description"
    const val CATEGORY = "category"
    const val OPTIONS = "options"
    const val VOTE_COUNTS = "voteCounts"
    const val TOTAL_VOTES = "totalVotes"
    const val CREATOR_ID = "creatorId"
    const val CREATOR_NAME = "creatorName"
    const val CREATED_AT = "createdAt"
    const val UPDATED_AT = "updatedAt"
    const val EXPIRES_AT = "expiresAt"
    const val CLOSED = "closed"
    const val VISIBILITY = "visibility"
}
