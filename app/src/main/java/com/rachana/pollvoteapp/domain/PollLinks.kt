package com.rachana.pollvoteapp.domain

/**
 * Share links for polls: `pollvote://poll/{pollId}` or, for private polls shared by their creator,
 * `pollvote://poll/{pollId}?code={accessCode}`. The app opens these links directly (see the
 * intent filter in AndroidManifest.xml); they can also be pasted into "Join with link".
 */
object PollLinks {
    const val SCHEME = "pollvote"
    const val HOST = "poll"
    const val URI_PATTERN = "$SCHEME://$HOST/{pollId}?code={code}"

    private val LINK_REGEX = Regex("""pollvote://poll/([A-Za-z0-9_-]{1,64})(?:\?code=([A-Za-z0-9-]{1,32}))?""", RegexOption.IGNORE_CASE)

    data class Parsed(val pollId: String, val accessCode: String?)

    fun build(pollId: String, accessCode: String? = null): String =
        "$SCHEME://$HOST/$pollId" + (accessCode?.let { "?code=$it" } ?: "")

    /** Finds a poll link anywhere in [text] (e.g. a whole pasted share message). */
    fun parse(text: String): Parsed? {
        val match = LINK_REGEX.find(text.trim()) ?: return null
        return Parsed(
            pollId = match.groupValues[1],
            accessCode = match.groupValues[2].takeIf { it.isNotEmpty() }?.let(AccessCode::normalize)
        )
    }

    /** The message placed in the Android share sheet. */
    fun shareMessage(title: String, pollId: String, accessCode: String?): String = buildString {
        append("Vote on \"$title\" in PollVote:\n")
        append(build(pollId, accessCode))
        if (accessCode != null) append("\n\nAccess code: $accessCode")
        append("\n\nIf the link doesn't open, copy this message, then in PollVote tap \"Join with link\" and paste it.")
    }
}
