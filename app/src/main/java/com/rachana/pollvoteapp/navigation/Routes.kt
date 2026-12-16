package com.rachana.pollvoteapp.navigation

/** Navigation destinations. Routes with arguments expose a helper to build the concrete path. */
object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val FORGOT_PASSWORD = "forgot_password"
    const val HOME = "home"
    const val CREATE_POLL = "create_poll"

    const val ARG_POLL_ID = "pollId"
    const val ARG_CODE = "code"
    const val POLL_DETAIL = "poll/{$ARG_POLL_ID}?$ARG_CODE={$ARG_CODE}"
    fun pollDetail(pollId: String) = "poll/$pollId"

    /** Routes reachable without being signed in. */
    val authRoutes = setOf(LOGIN, REGISTER, FORGOT_PASSWORD)
}
