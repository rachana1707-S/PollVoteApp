package com.rachana.pollvoteapp.domain

/** Validation for editable profile fields; limits match `firestore.rules`. */
object ProfileValidator {
    const val MAX_BIO = 160

    fun validateDisplayName(name: String): String? = AuthValidator.validateDisplayName(name)

    fun validateBio(bio: String): String? =
        if (bio.trim().length > MAX_BIO) "Bio must be at most $MAX_BIO characters" else null
}
