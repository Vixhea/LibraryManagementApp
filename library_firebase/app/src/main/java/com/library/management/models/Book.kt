package com.library.management.models

import java.io.Serializable

data class Book(
    var bookId: String? = null,
    var title: String? = null,
    var author: String? = null,
    var category: String? = null,
    var isbn: String? = null,
    var quantity: Int = 0,
    var availableQuantity: Int = 0,
    var description: String? = null,
    var coverImageUrl: String? = null,
    var timestamp: Long = System.currentTimeMillis(),
    var averageRating: Float = 0f,
    var ratingCount: Int = 0
) : Serializable {

    fun isAvailable(): Boolean = availableQuantity > 0

    fun borrowBook() {
        if (availableQuantity > 0) availableQuantity--
    }

    fun returnBook() {
        if (availableQuantity < quantity) availableQuantity++
    }

    fun isLowStock(): Boolean = availableQuantity == 1
}