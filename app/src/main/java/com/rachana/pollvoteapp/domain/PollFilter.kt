package com.rachana.pollvoteapp.domain

import com.rachana.pollvoteapp.data.model.Poll
import com.rachana.pollvoteapp.data.model.PollCategory
import com.rachana.pollvoteapp.data.model.PollStatus

/** Status tabs on the discovery screen. "Closed" covers both manually closed and expired polls. */
enum class StatusFilter(val label: String) {
    ACTIVE("Active"),
    CLOSED("Closed"),
    ALL("All");

    fun matches(status: PollStatus): Boolean = when (this) {
        ACTIVE -> status == PollStatus.ACTIVE
        CLOSED -> status != PollStatus.ACTIVE
        ALL -> true
    }
}

/** Pure filtering for poll lists, shared by the home and My Polls screens. */
object PollFilter {

    fun apply(
        polls: List<Poll>,
        query: String = "",
        status: StatusFilter = StatusFilter.ALL,
        category: PollCategory? = null,
        now: Long = System.currentTimeMillis()
    ): List<Poll> {
        val terms = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return polls.filter { poll ->
            status.matches(poll.status(now)) &&
                (category == null || poll.category == category) &&
                terms.all { term -> poll.searchableText().contains(term) }
        }
    }

    private fun Poll.searchableText(): String =
        listOf(title, description, creatorName, category.label, options.joinToString(" ") { it.text })
            .joinToString(" ")
            .lowercase()
}
