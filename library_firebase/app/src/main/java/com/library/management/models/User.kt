package com.library.management.models

import java.io.Serializable

data class User(
    var userId: String? = null,
    var name: String? = null,
    var email: String? = null,
    var password: String? = null,
    var userType: String? = null,
    var contact: String? = null,
    var isBlocked: Boolean = false,
    var wishlist: List<String> = emptyList()
) : Serializable {

    fun isAdmin(): Boolean = userType == "ADMIN"
    fun isStudent(): Boolean = userType == "STUDENT"
}