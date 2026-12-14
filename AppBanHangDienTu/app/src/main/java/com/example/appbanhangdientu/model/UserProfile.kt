
package com.example.appbanhangdientu.model

data class UserProfile(

    val uid: String = "",

    val fullName: String = "",

    val email: String = "",

    val phone: String = "",

    val address: String = "",

    val role: String = "customer",

    val isLocked: Boolean = false
)
