package com.rachana.pollvoteapp.data.model

/** A user profile stored at `users/{uid}`. Email is private to its owner. */
data class User(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val bio: String = "",
    val createdAt: Long? = null
)
