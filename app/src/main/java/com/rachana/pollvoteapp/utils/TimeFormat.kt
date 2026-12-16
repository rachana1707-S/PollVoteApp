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

/** Date arithmetic for the expiry picker, kept separate from UI code so it can be unit tested. */
object DateTimeMath {
    /**
     * Combines a date picked in the Material date picker (UTC midnight of the chosen day) with a
     * local [hour]:[minute] in [timeZone].
     */
    fun combine(pickerDateUtcMillis: Long, hour: Int, minute: Int, timeZone: java.util.TimeZone = java.util.TimeZone.getDefault()): Long {
        val utc = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = pickerDateUtcMillis
        }
        return java.util.Calendar.getInstance(timeZone).apply {
            clear()
            set(utc.get(java.util.Calendar.YEAR), utc.get(java.util.Calendar.MONTH), utc.get(java.util.Calendar.DAY_OF_MONTH), hour, minute)
        }.timeInMillis
    }

    /** The UTC-midnight value the date picker uses for the local day containing [millis]. */
    fun toPickerDate(millis: Long, timeZone: java.util.TimeZone = java.util.TimeZone.getDefault()): Long {
        val local = java.util.Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        return java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(local.get(java.util.Calendar.YEAR), local.get(java.util.Calendar.MONTH), local.get(java.util.Calendar.DAY_OF_MONTH))
        }.timeInMillis
    }

    /** Local hour and minute of [millis]. */
    fun hourMinute(millis: Long, timeZone: java.util.TimeZone = java.util.TimeZone.getDefault()): Pair<Int, Int> {
        val c = java.util.Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        return c.get(java.util.Calendar.HOUR_OF_DAY) to c.get(java.util.Calendar.MINUTE)
    }

    /** A sensible default end time: 24 hours from now, rounded up to the next full hour. */
    fun defaultExpiry(now: Long): Long {
        val hour = 3_600_000L
        return ((now + 24 * hour) / hour + 1) * hour
    }
}
