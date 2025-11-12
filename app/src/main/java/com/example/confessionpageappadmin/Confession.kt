package com.example.confessionpageappadmin

import java.util.UUID

// Same data structure as in the client app
data class Confession(
    val id: String = UUID.randomUUID().toString(),
    val confession: String = "",
    val postedAt: Long = System.currentTimeMillis(),
    val isApprovedByAdmin: Boolean = false
) {
    // No-argument constructor for Firebase
    constructor() : this("", "", 0L, false)
}