package com.library.management.activities

import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.library.management.R
import com.library.management.data.LibraryRepository
import com.library.management.models.Book
import com.library.management.models.BookReview
import com.library.management.models.BorrowRecord
import com.library.management.models.User
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import java.net.URL
import java.util.*

class BookDetailsActivity : AppCompatActivity() {
    private lateinit var tvTitle: TextView
    private lateinit var tvAuthor: TextView
    private lateinit var tvIsbn: TextView
    private lateinit var tvQuantity: TextView
    private lateinit var tvAvailableQuantity: TextView
    private lateinit var tvDescription: TextView
    private lateinit var chipCategory: Chip
    private lateinit var btnBorrow: MaterialButton
    private lateinit var btnEditBook: MaterialButton
    private lateinit var ivBookCover: ImageView
    private lateinit var btnWishlist: MaterialButton
    private lateinit var ratingBar: RatingBar
    private lateinit var tvRatingCount: TextView
    private lateinit var btnAddReview: MaterialButton
    private lateinit var llReviews: LinearLayout
    private lateinit var tvLowStock: TextView

    private var book: Book? = null
    private var coverLoaded = false
    private lateinit var repository: LibraryRepository
    private var currentUser: User? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_book_details)
        repository = LibraryRepository.getInstance()
        book = intent.getSerializableExtra("book") as? Book
        if (book == null) { finish(); return }
        setupToolbar()
        initializeViews()
        lifecycleScope.launch {
            currentUser = repository.getCurrentUser()
            displayBookDetails()
            setupBorrowButton()
            setupEditButton()
            setupWishlistButton()
            loadReviews()
        }
    }

    private fun setupToolbar() {
        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.book_details)
        toolbar.setNavigationOnClickListener { finish() }
    }

    private fun initializeViews() {
        tvTitle             = findViewById(R.id.tv_detail_title)
        tvAuthor            = findViewById(R.id.tv_detail_author)
        tvIsbn              = findViewById(R.id.tv_detail_isbn)
        tvQuantity          = findViewById(R.id.tv_detail_quantity)
        tvAvailableQuantity = findViewById(R.id.tv_detail_available)
        tvDescription       = findViewById(R.id.tv_detail_description)
        chipCategory        = findViewById(R.id.chip_detail_category)
        btnBorrow           = findViewById(R.id.btn_borrow_book)
        btnEditBook         = findViewById(R.id.btn_edit_book)
        ivBookCover         = findViewById(R.id.iv_detail_book_cover)
        btnWishlist         = findViewById(R.id.btn_wishlist)
        ratingBar           = findViewById(R.id.rating_bar_display)
        tvRatingCount       = findViewById(R.id.tv_rating_count)
        btnAddReview        = findViewById(R.id.btn_add_review)
        llReviews           = findViewById(R.id.ll_reviews_container)
        tvLowStock          = findViewById(R.id.tv_low_stock_warning)
    }

    private fun displayBookDetails() {
        book?.let {
            tvTitle.text             = it.title
            tvAuthor.text            = it.author
            tvIsbn.text              = "ISBN: ${it.isbn}"
            tvQuantity.text          = "Total: ${it.quantity}"
            tvAvailableQuantity.text = "Available: ${it.availableQuantity}"
            tvDescription.text       = it.description
            chipCategory.text        = it.category
            ratingBar.rating         = it.averageRating
            tvLowStock.visibility    = if (it.isLowStock()) View.VISIBLE else View.GONE
            // Only load cover once — prevents flicker on review submit/delete
            if (!coverLoaded) {
                loadBookCover(it.coverImageUrl)
                coverLoaded = true
            }
        }
    }

    private fun loadBookCover(imageUrl: String?) {
        if (imageUrl.isNullOrEmpty()) {
            ivBookCover.setImageResource(android.R.drawable.ic_menu_gallery)
            return
        }
        Thread {
            try {
                val drawable = Drawable.createFromStream(URL(imageUrl).openStream(), "book_cover_detail")
                runOnUiThread {
                    if (drawable != null) ivBookCover.setImageDrawable(drawable)
                    else ivBookCover.setImageResource(android.R.drawable.ic_menu_gallery)
                }
            } catch (e: Exception) {
                runOnUiThread { ivBookCover.setImageResource(android.R.drawable.ic_menu_gallery) }
            }
        }.start()
    }

    private fun setupBorrowButton() {
        if (currentUser?.isStudent() == true) {
            btnBorrow.visibility = View.VISIBLE
            if (book?.isAvailable() == true) {
                btnBorrow.isEnabled = true
                btnBorrow.text = getString(R.string.borrow_book)
                btnBorrow.setOnClickListener { borrowBook() }
            } else {
                btnBorrow.isEnabled = false
                btnBorrow.text = "Not Available"
            }
        } else {
            btnBorrow.visibility = View.GONE
        }
    }

    private fun setupEditButton() {
        if (currentUser?.isAdmin() == true) {
            btnEditBook.visibility = View.VISIBLE
            btnEditBook.setOnClickListener { showEditDialog() }
        } else {
            btnEditBook.visibility = View.GONE
        }
    }

    private fun setupWishlistButton() {
        val userId = currentUser?.userId ?: return
        val bookId = book?.bookId ?: return
        btnWishlist.visibility = View.VISIBLE
        updateWishlistBtn(currentUser?.wishlist?.contains(bookId) == true)
        btnWishlist.setOnClickListener {
            lifecycleScope.launch {
                val inList = currentUser?.wishlist?.contains(bookId) == true
                if (inList) {
                    repository.removeFromWishlist(userId, bookId)
                    Toast.makeText(this@BookDetailsActivity, "Removed from wishlist", Toast.LENGTH_SHORT).show()
                } else {
                    repository.addToWishlist(userId, bookId)
                    Toast.makeText(this@BookDetailsActivity, "Added to wishlist", Toast.LENGTH_SHORT).show()
                }
                currentUser = repository.getCurrentUser()
                updateWishlistBtn(currentUser?.wishlist?.contains(bookId) == true)
            }
        }
    }

    private fun updateWishlistBtn(inWishlist: Boolean) {
        btnWishlist.text = if (inWishlist) "♥ Wishlisted" else "♡ Wishlist"
    }

    private fun loadReviews() {
        val bookId = book?.bookId ?: return
        lifecycleScope.launch {
            // Run all Firestore calls in parallel
            val reviewsDeferred = async { repository.getReviewsForBook(bookId) }
            val hasReturnedDeferred = if (currentUser?.isStudent() == true)
                async { repository.hasUserReturnedBook(currentUser!!.userId!!, bookId) }
            else null
            val hasReviewedDeferred = if (currentUser?.isStudent() == true)
                async { repository.hasUserReviewedBook(currentUser!!.userId!!, bookId) }
            else null

            val reviews     = reviewsDeferred.await()
            val hasReturned = hasReturnedDeferred?.await() ?: false
            val hasReviewed = hasReviewedDeferred?.await() ?: false

            // Update rating display live from reviews
            tvRatingCount.text = "(${reviews.size} reviews)"
            ratingBar.rating = if (reviews.isNotEmpty())
                reviews.map { it.rating }.average().toFloat()
            else 0f

            llReviews.removeAllViews()

            if (reviews.isEmpty()) {
                val tvEmpty = TextView(this@BookDetailsActivity)
                tvEmpty.text = "No reviews yet."
                tvEmpty.setTextColor(getColor(android.R.color.darker_gray))
                tvEmpty.setPadding(0, 8, 0, 8)
                llReviews.addView(tvEmpty)
            } else {
                reviews.forEach { review ->
                    val rv = layoutInflater.inflate(R.layout.item_review, llReviews, false)
                    rv.findViewById<TextView>(R.id.tv_reviewer_name).text = review.userName
                    rv.findViewById<RatingBar>(R.id.rating_bar_review).rating = review.rating
                    rv.findViewById<TextView>(R.id.tv_review_comment).text = review.comment ?: ""
                    rv.findViewById<TextView>(R.id.tv_review_date).text = review.getDateFormatted()

                    val btnDelete = rv.findViewById<ImageButton>(R.id.btn_delete_review)
                    val isOwner = review.userId == currentUser?.userId
                    val isAdmin = currentUser?.isAdmin() == true
                    btnDelete.visibility = if (isOwner || isAdmin) View.VISIBLE else View.GONE

                    btnDelete.setOnClickListener {
                        AlertDialog.Builder(this@BookDetailsActivity)
                            .setTitle("Delete Review")
                            .setMessage("Are you sure you want to delete this review?")
                            .setPositiveButton("Delete") { _, _ ->
                                lifecycleScope.launch {
                                    repository.deleteReview(review.reviewId!!, bookId)
                                    loadReviews()
                                    Toast.makeText(
                                        this@BookDetailsActivity,
                                        "Review deleted",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                            .setNegativeButton("Cancel", null)
                            .show()
                    }
                    llReviews.addView(rv)
                }
            }

            // Show/hide add review button
            if (currentUser?.isStudent() == true) {
                btnAddReview.visibility = if (hasReturned && !hasReviewed) View.VISIBLE else View.GONE
                btnAddReview.setOnClickListener { showReviewDialog() }
            }
        }
    }

    private fun showReviewDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_review, null)
        val ratingBarDialog = dialogView.findViewById<RatingBar>(R.id.rating_bar_input)
        val etComment = dialogView.findViewById<TextInputEditText>(R.id.et_review_comment)

        MaterialAlertDialogBuilder(this)
            .setTitle("Rate & Review")
            .setView(dialogView)
            .setPositiveButton("Submit") { _, _ ->
                val rating = ratingBarDialog.rating
                if (rating == 0f) {
                    Toast.makeText(this, "Please select a rating", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val review = BookReview(
                    bookId   = book?.bookId,
                    userId   = currentUser?.userId,
                    userName = currentUser?.name,
                    rating   = rating,
                    comment  = etComment.text.toString().trim().ifEmpty { null }
                )
                lifecycleScope.launch {
                    btnAddReview.isEnabled = false
                    btnAddReview.text = "Submitting..."
                    repository.addReview(review)
                    loadReviews()
                    Toast.makeText(
                        this@BookDetailsActivity,
                        "Review submitted!",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showEditDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_edit_book, null)
        dialogView.findViewById<TextInputEditText>(R.id.et_title).setText(book?.title)
        dialogView.findViewById<TextInputEditText>(R.id.et_author).setText(book?.author)
        dialogView.findViewById<TextInputEditText>(R.id.et_category).setText(book?.category)
        dialogView.findViewById<TextInputEditText>(R.id.et_isbn).setText(book?.isbn)
        dialogView.findViewById<TextInputEditText>(R.id.et_quantity).setText(book?.quantity?.toString())
        dialogView.findViewById<TextInputEditText>(R.id.et_description).setText(book?.description)

        MaterialAlertDialogBuilder(this)
            .setTitle("Edit Book Info")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                val newQty = dialogView.findViewById<TextInputEditText>(R.id.et_quantity)
                    .text.toString().toIntOrNull() ?: book?.quantity ?: 0
                val updatedBook = book!!.copy(
                    title       = dialogView.findViewById<TextInputEditText>(R.id.et_title).text.toString().trim(),
                    author      = dialogView.findViewById<TextInputEditText>(R.id.et_author).text.toString().trim(),
                    category    = dialogView.findViewById<TextInputEditText>(R.id.et_category).text.toString().trim(),
                    isbn        = dialogView.findViewById<TextInputEditText>(R.id.et_isbn).text.toString().trim(),
                    quantity    = newQty,
                    description = dialogView.findViewById<TextInputEditText>(R.id.et_description).text.toString().trim()
                )
                lifecycleScope.launch {
                    try {
                        repository.updateBook(updatedBook)
                        book = updatedBook
                        displayBookDetails()
                        Toast.makeText(
                            this@BookDetailsActivity,
                            "Book updated successfully",
                            Toast.LENGTH_SHORT
                        ).show()
                    } catch (e: Exception) {
                        Toast.makeText(
                            this@BookDetailsActivity,
                            "Failed to update: ${e.message}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .create().also {
                it.window?.setSoftInputMode(
                    android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                )
            }.show()
    }

    private fun borrowBook() {
        book?.let { currentBook ->
            if (!currentBook.isAvailable()) {
                Toast.makeText(this, getString(R.string.book_not_available), Toast.LENGTH_SHORT).show()
                return
            }
            currentUser?.let { user ->
                btnBorrow.isEnabled = false
                lifecycleScope.launch {
                    try {
                        val record = BorrowRecord(
                            borrowId  = UUID.randomUUID().toString(),
                            bookId    = currentBook.bookId,
                            bookTitle = currentBook.title,
                            userId    = user.userId,
                            userName  = user.name
                        )
                        val success = repository.addBorrowRecord(record)
                        if (!success) {
                            Toast.makeText(
                                this@BookDetailsActivity,
                                "Borrow limit reached! You can only borrow ${BorrowRecord.BORROW_LIMIT} books at a time.",
                                Toast.LENGTH_LONG
                            ).show()
                            btnBorrow.isEnabled = true
                            return@launch
                        }
                        Toast.makeText(
                            this@BookDetailsActivity,
                            getString(R.string.book_borrowed),
                            Toast.LENGTH_SHORT
                        ).show()
                        book = repository.getBookById(currentBook.bookId!!)
                        displayBookDetails()
                        setupBorrowButton()
                    } catch (e: Exception) {
                        Toast.makeText(
                            this@BookDetailsActivity,
                            "Error: ${e.message}",
                            Toast.LENGTH_SHORT
                        ).show()
                        btnBorrow.isEnabled = true
                    }
                }
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }
}