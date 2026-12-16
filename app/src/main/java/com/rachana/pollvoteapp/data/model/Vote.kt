package com.rachana.pollvoteapp.data.model

/**
 * A single vote stored at `polls/{pollId}/votes/{userId}`. Using the voter's ID as the
 * document ID means a second vote by the same user can only be an update, which the
 * security rules forbid — so duplicates are impossible even under concurrent requests.
 */
data class Vote(
    val pollId: String = "",
    val userId: String = "",
    val optionId: String = "",
    val createdAt: Long? = null
)

/**
 * The voter's own record of participation, stored at `users/{uid}/participations/{pollId}`.
 * Written in the same transaction as the vote; powers the voting history on the profile screen.
 */
data class Participation(
    val pollId: String = "",
    val pollTitle: String = "",
    val optionId: String = "",
    val optionText: String = "",
    val votedAt: Long? = null
)
