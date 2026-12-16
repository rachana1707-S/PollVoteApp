package com.rachana.pollvoteapp.navigation

import android.net.Uri

/** Navigation destinations. Routes with arguments expose a helper to build the concrete path. */
object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val FORGOT_PASSWORD = "forgot_password"

    const val HOME = "home"
    const val MY_POLLS = "my_polls"
    const val PROFILE = "profile"

    const val CREATE_POLL = "create_poll"

    const val ARG_POLL_ID = "pollId"
    const val ARG_CODE = "code"
    const val POLL_DETAIL = "poll/{$ARG_POLL_ID}?$ARG_CODE={$ARG_CODE}"
    const val EDIT_POLL = "edit_poll/{$ARG_POLL_ID}"

    fun pollDetail(pollId: String, accessCode: String? = null) =
        "poll/${Uri.encode(pollId)}" + (accessCode?.let { "?$ARG_CODE=${Uri.encode(it)}" } ?: "")

    fun editPoll(pollId: String) = "edit_poll/${Uri.encode(pollId)}"

    /** Routes reachable without being signed in. */
    val authRoutes = setOf(LOGIN, REGISTER, FORGOT_PASSWORD)
}
