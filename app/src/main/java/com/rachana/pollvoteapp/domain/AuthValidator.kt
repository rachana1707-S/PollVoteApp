package com.rachana.pollvoteapp.domain

/**
 * Pure validation rules for authentication forms. Each function returns an error
 * message, or null when the value is valid. Kept free of Android APIs so it can be unit tested.
 */
object AuthValidator {
    const val MIN_PASSWORD_LENGTH = 8
    const val MAX_NAME_LENGTH = 40

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun validateEmail(email: String): String? = when {
        email.isBlank() -> "Email is required"
        !EMAIL_REGEX.matches(email.trim()) -> "Enter a valid email address"
        else -> null
    }

    /** Login only checks presence; strength rules apply when an account is created. */
    fun validateLoginPassword(password: String): String? =
        if (password.isEmpty()) "Password is required" else null

    fun validateNewPassword(password: String): String? = when {
        password.length < MIN_PASSWORD_LENGTH ->
            "Password must be at least $MIN_PASSWORD_LENGTH characters"
        password.none { it.isLetter() } || password.none { it.isDigit() } ->
            "Password must contain letters and numbers"
        else -> null
    }

    fun validateConfirmPassword(password: String, confirm: String): String? =
        if (password != confirm) "Passwords do not match" else null

    fun validateDisplayName(name: String): String? = when {
        name.isBlank() -> "Name is required"
        name.trim().length < 2 -> "Name must be at least 2 characters"
        name.trim().length > MAX_NAME_LENGTH -> "Name must be at most $MAX_NAME_LENGTH characters"
        else -> null
    }
}
