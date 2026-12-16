package com.rachana.pollvoteapp.domain

import com.rachana.pollvoteapp.data.model.Poll
import com.rachana.pollvoteapp.data.model.PollOption

data class OptionResult(
    val option: PollOption,
    /** Exact share of the votes, 0.0–1.0; drives the bar length. */
    val fraction: Float,
    /** Share rounded to the nearest whole percent (0 when there are no votes). */
    val percent: Int,
    /** True for the option(s) with the most votes, once at least one vote exists. */
    val isLeading: Boolean
)

data class PollResults(
    val totalVotes: Long,
    val options: List<OptionResult>,
    /** True when two or more options share the highest vote count. */
    val isTie: Boolean
) {
    val hasVotes get() = totalVotes > 0
    val leaders get() = options.filter { it.isLeading }
}

object ResultsCalculator {

    fun calculate(poll: Poll): PollResults = calculate(poll.options)

    fun calculate(options: List<PollOption>): PollResults {
        // Totals are derived from the per-option counts so the bars always agree with each other.
        val total = options.sumOf { it.voteCount.coerceAtLeast(0) }
        val percents = roundedPercentages(options.map { it.voteCount.coerceAtLeast(0) }, total)
        val maxVotes = options.maxOfOrNull { it.voteCount } ?: 0
        val leaderCount = if (maxVotes > 0) options.count { it.voteCount == maxVotes } else 0

        return PollResults(
            totalVotes = total,
            options = options.mapIndexed { i, option ->
                OptionResult(
                    option = option,
                    fraction = if (total == 0L) 0f else option.voteCount.coerceAtLeast(0).toFloat() / total,
                    percent = percents[i],
                    isLeading = maxVotes > 0 && option.voteCount == maxVotes
                )
            },
            isTie = leaderCount > 1
        )
    }

    /**
     * Rounds each share to the nearest whole percent. Options with equal votes always show equal
     * percentages, which matters more to voters than forcing the column to total exactly 100
     * (the total can be off by a point or two, as in most published poll results).
     */
    fun roundedPercentages(counts: List<Long>, total: Long = counts.sum()): List<Int> {
        if (total <= 0L) return counts.map { 0 }
        return counts.map { Math.round(it * 100.0 / total).toInt() }
    }
}
