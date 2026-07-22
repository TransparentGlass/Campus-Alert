package com.aj.campusalert.login

data class UserSession(
    val uid: String,
    val role: UserRole,
    val schoolId: String,
    val email: String = "",
    val name: String = "",
)
