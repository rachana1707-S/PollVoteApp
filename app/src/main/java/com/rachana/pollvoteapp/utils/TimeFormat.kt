package com.rachana.pollvoteapp.utils

import com.rachana.pollvoteapp.data.model.Poll
import com.rachana.pollvoteapp.data.model.PollStatus
import java.text.DateFormat
import java.util.Date

/** Human-friendly time labels. Functions take `now` explicitly so they are easy to test. */
object TimeFormat {
    private const val MINUTE = 60_000L
    private const val HOUR = 60 * MINUTE
    private const val DAY = 24 * HOUR

    /** "3d", "5h", "12m", or "<1m" for a positive duration. */
    fun shortDuration(millis: Long): String = when {
        millis >= DAY -> "${millis / DAY}d"
        millis >= HOUR -> "${millis / HOUR}h"
        millis >= MINUTE -> "${millis / MINUTE}m"
        else -> "<1m"
    }

    /** "2h ago", "3d ago", "just now". */
    fun ago(timestamp: Long, now: Long = System.currentTimeMillis()): String {
        val elapsed = now - timestamp
        return if (elapsed < MINUTE) "just now" else "${shortDuration(elapsed)} ago"
    }

    /** Status line shown on poll cards: "Ends in 2d", "No end date", "Ended 3h ago", "Closed". */
    fun pollTiming(poll: Poll, now: Long = System.currentTimeMillis()): String =
        when (poll.status(now)) {
            PollStatus.CLOSED -> "Closed"
            PollStatus.EXPIRED -> "Ended ${ago(poll.expiresAt ?: now, now)}"
            PollStatus.ACTIVE -> poll.expiresAt?.let { "Ends in ${shortDuration(it - now)}" } ?: "No end date"
        }

    /** Localised absolute date and time, e.g. "Dec 15, 2026, 7:43 PM". */
    fun dateTime(timestamp: Long): String =
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(timestamp))
}
