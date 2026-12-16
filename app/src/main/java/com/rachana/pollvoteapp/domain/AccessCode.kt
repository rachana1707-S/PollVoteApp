package com.rachana.pollvoteapp.domain

import java.security.SecureRandom
import kotlin.random.Random
import kotlin.random.asKotlinRandom

/**
 * Access codes for private polls. Codes avoid look-alike characters (0/O, 1/I/L) so they can be
 * read out or typed by hand, and are compared case-insensitively.
 */
object AccessCode {
    const val LENGTH = 6
    private const val ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"

    fun generate(random: Random = SecureRandom().asKotlinRandom()): String =
        (1..LENGTH).map { ALPHABET[random.nextInt(ALPHABET.length)] }.joinToString("")

    /** Upper-cases and strips spaces/dashes so "abc-def" matches "ABCDEF". */
    fun normalize(input: String): String =
        input.uppercase().filter { it.isLetterOrDigit() }

    fun isWellFormed(code: String): Boolean =
        code.length == LENGTH && code.all { it in ALPHABET }
}
