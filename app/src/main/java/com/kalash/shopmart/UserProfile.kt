package com.kalash.shopmart

data class UserProfile(
    val name: String = "",
    val email: String = "",
    val role: String = "staff",
    val active: Boolean = false
)