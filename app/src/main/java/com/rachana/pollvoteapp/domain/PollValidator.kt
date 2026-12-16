package com.rachana.pollvoteapp.domain

/**
 * Validation rules for creating and editing polls. The limits mirror `firestore.rules`, which
 * enforces the same constraints server-side. Each function returns an error message or null.
 */
object PollValidator {
    const val MIN_TITLE = 3
    const val MAX_TITLE = 120
    const val MAX_DESCRIPTION = 500
    const val MAX_OPTION = 80
    const val MIN_OPTIONS = 2
    const val MAX_OPTIONS = 10

    /** Polls must stay open for at least this long after publishing or editing. */
    const val MIN_DURATION_MILLIS = 5 * 60_000L

    fun validateTitle(title: String): String? = when {
        title.isBlank() -> "Give your poll a question"
        title.trim().length < MIN_TITLE -> "Question must be at least $MIN_TITLE characters"
        title.trim().length > MAX_TITLE -> "Question must be at most $MAX_TITLE characters"
        else -> null
    }

    fun validateDescription(description: String): String? =
        if (description.trim().length > MAX_DESCRIPTION) "Description must be at most $MAX_DESCRIPTION characters" else null

    /**
     * Returns one error per option (null where the option is fine) plus an overall error for the
     * list. Blank options are allowed in the form and simply dropped on save, as long as at least
     * [MIN_OPTIONS] filled-in options remain.
     */
    fun validateOptions(options: List<String>): OptionErrors {
        val trimmed = options.map { it.trim() }
        val seen = mutableSetOf<String>()
        val perOption = trimmed.map { text ->
            when {
                text.isEmpty() -> null
                text.length > MAX_OPTION -> "At most $MAX_OPTION characters"
                !seen.add(text.lowercase()) -> "Duplicate option"
                else -> null
            }
        }
        val filled = trimmed.count { it.isNotEmpty() }
        val listError = when {
            filled < MIN_OPTIONS -> "Add at least $MIN_OPTIONS options"
            filled > MAX_OPTIONS -> "At most $MAX_OPTIONS options"
            else -> null
        }
        return OptionErrors(perOption, listError)
    }

    fun validateExpiry(expiresAt: Long?, now: Long = System.currentTimeMillis()): String? = when {
        expiresAt == null -> null
        expiresAt < now + MIN_DURATION_MILLIS -> "End time must be at least 5 minutes from now"
        else -> null
    }

    /** The options that will actually be saved. */
    fun cleanOptions(options: List<String>): List<String> = options.map { it.trim() }.filter { it.isNotEmpty() }
}

data class OptionErrors(val perOption: List<String?>, val listError: String?) {
    val hasErrors get() = listError != null || perOption.any { it != null }
}
