package com.library.management.models

import java.io.Serializable
import java.text.SimpleDateFormat
import java.util.*

data class BookReview(
    var reviewId: String? = null,
    var bookId: String? = null,
    var userId: String? = null,
    var userName: String? = null,
    var rating: Float = 0f,
    var comment: String? = null,
    var timestamp: Long = System.currentTimeMillis()
) : Serializable {
    fun getDateFormatted(): String {
        val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }
}