package com.library.management.models

import java.io.Serializable
import java.text.SimpleDateFormat
import java.util.*

data class BorrowRecord(
    var borrowId: String? = null,
    var bookId: String? = null,
    var bookTitle: String? = null,
    var userId: String? = null,
    var userName: String? = null,
    var borrowDate: Long = System.currentTimeMillis(),
    var returnDate: Long = 0,
    var expectedReturnDate: Long = System.currentTimeMillis() + (14L * 24 * 60 * 60 * 1000),
    var status: String = "BORROWED",
    var fineAmount: Double = 0.0,
    var finePaid: Boolean = false
) : Serializable {

    companion object {
        const val FINE_PER_DAY = 5.0
        const val BORROW_LIMIT = 3
    }

    fun getBorrowDateFormatted(): String {
        val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        return sdf.format(Date(borrowDate))
    }

    fun getExpectedReturnDateFormatted(): String {
        val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        return sdf.format(Date(expectedReturnDate))
    }

    fun getReturnDateFormatted(): String {
        if (returnDate == 0L) return "Not Returned"
        val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        return sdf.format(Date(returnDate))
    }

    fun isOverdue(): Boolean =
        status == "BORROWED" && System.currentTimeMillis() > expectedReturnDate

    fun calculateFine(): Double {
        if (!isOverdue()) return 0.0
        val overdueDays = ((System.currentTimeMillis() - expectedReturnDate) / (1000 * 60 * 60 * 24)).toInt()
        return overdueDays * FINE_PER_DAY
    }

    fun returnBook() {
        returnDate = System.currentTimeMillis()
        fineAmount = calculateFine()
        status = "RETURNED"
    }
}