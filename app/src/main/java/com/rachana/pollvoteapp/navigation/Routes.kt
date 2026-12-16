package com.rachana.pollvoteapp.navigation

/** Navigation destinations. Routes with arguments expose a helper to build the concrete path. */
object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val FORGOT_PASSWORD = "forgot_password"
    const val HOME = "home"

    /** Routes reachable without being signed in. */
    val authRoutes = setOf(LOGIN, REGISTER, FORGOT_PASSWORD)
}
