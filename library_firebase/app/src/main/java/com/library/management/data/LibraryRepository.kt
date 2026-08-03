package com.library.management.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase
import com.library.management.models.Book
import com.library.management.models.BookReview
import com.library.management.models.BorrowRecord
import com.library.management.models.User
import kotlinx.coroutines.tasks.await
import java.util.*

class LibraryRepository private constructor() {

    private val auth: FirebaseAuth = Firebase.auth
    private val db: FirebaseFirestore = Firebase.firestore

    private val usersCol   = db.collection("users")
    private val booksCol   = db.collection("books")
    private val borrowsCol = db.collection("borrowRecords")
    private val reviewsCol = db.collection("bookReviews")

    companion object {
        @Volatile private var instance: LibraryRepository? = null
        fun getInstance(): LibraryRepository =
            instance ?: synchronized(this) {
                instance ?: LibraryRepository().also { instance = it }
            }
    }

    // ── Auth ──────────────────────────────────────────────────────────────────

    fun getFirebaseUser(): FirebaseUser? = auth.currentUser
    fun isLoggedIn(): Boolean = auth.currentUser != null

    suspend fun login(email: String, password: String): User? {
        return try {
            val result = auth.signInWithEmailAndPassword(email, password).await()
            val uid = result.user?.uid ?: return null
            val user = getUserById(uid)
            if (user?.isBlocked == true) { auth.signOut(); return null }
            user
        } catch (e: Exception) { null }
    }

    suspend fun register(
        name: String, email: String, password: String,
        contact: String, userType: String = "STUDENT"
    ): User? {
        return try {
            val result = auth.createUserWithEmailAndPassword(email, password).await()
            val uid = result.user?.uid ?: return null
            val user = User(
                userId = uid, name = name, email = email,
                password = "", userType = userType, contact = contact
            )
            var saved = false
            repeat(3) {
                if (!saved) {
                    try {
                        usersCol.document(uid).set(user.toMap()).await()
                        saved = true
                    } catch (e: Exception) { kotlinx.coroutines.delay(500) }
                }
            }
            if (saved) user else null
        } catch (e: Exception) { null }
    }

    fun logout() = auth.signOut()

    // ── Users ─────────────────────────────────────────────────────────────────

    suspend fun getCurrentUser(): User? {
        return try {
            val uid = auth.currentUser?.uid ?: return null
            getUserById(uid)
        } catch (e: Exception) { null }
    }

    suspend fun getUserById(userId: String): User? = try {
        val snap = usersCol.document(userId).get().await()
        if (snap.exists()) snap.toObject(User::class.java)?.also { it.userId = snap.id } else null
    } catch (e: Exception) { null }

    suspend fun getUserByEmail(email: String): User? = try {
        val snap = usersCol.whereEqualTo("email", email).limit(1).get().await()
        snap.documents.firstOrNull()?.let {
            it.toObject(User::class.java)?.also { u -> u.userId = it.id }
        }
    } catch (e: Exception) { null }

    suspend fun getAllUsers(): List<User> = try {
        val snap = usersCol.get().await()
        snap.documents.mapNotNull {
            it.toObject(User::class.java)?.also { u -> u.userId = it.id }
        }
    } catch (e: Exception) { emptyList() }

    suspend fun saveUser(user: User) {
        val id = user.userId ?: return
        usersCol.document(id).set(user.toMap()).await()
    }

    suspend fun blockUser(userId: String, blocked: Boolean) {
        usersCol.document(userId).update("isBlocked", blocked).await()
    }

    suspend fun clearUserFines(userId: String) {
        val records = getBorrowRecordsByUser(userId)
        records.filter { it.fineAmount > 0 && !it.finePaid }.forEach { record ->
            record.borrowId?.let { id ->
                borrowsCol.document(id).update("finePaid", true).await()
            }
        }
    }

    // ── Wishlist ──────────────────────────────────────────────────────────────

    suspend fun addToWishlist(userId: String, bookId: String) {
        val user = getUserById(userId) ?: return
        val updated = user.wishlist.toMutableList()
        if (!updated.contains(bookId)) updated.add(bookId)
        usersCol.document(userId).update("wishlist", updated).await()
    }

    suspend fun removeFromWishlist(userId: String, bookId: String) {
        val user = getUserById(userId) ?: return
        val updated = user.wishlist.toMutableList()
        updated.remove(bookId)
        usersCol.document(userId).update("wishlist", updated).await()
    }

    suspend fun getWishlistBooks(userId: String): List<Book> {
        val user = getUserById(userId) ?: return emptyList()
        if (user.wishlist.isEmpty()) return emptyList()
        return user.wishlist.mapNotNull { getBookById(it) }
    }

    // ── Books ─────────────────────────────────────────────────────────────────

    suspend fun getAllBooks(): List<Book> = try {
        val snap = booksCol.orderBy("timestamp").get().await()
        snap.documents.mapNotNull { doc ->
            doc.toObject(Book::class.java)?.also { b ->
                b.bookId        = doc.id
                b.averageRating = (doc.getDouble("averageRating") ?: 0.0).toFloat()
                b.ratingCount   = (doc.getLong("ratingCount") ?: 0L).toInt()
            }
        }
    } catch (e: Exception) { emptyList() }

    suspend fun getBookById(bookId: String): Book? = try {
        val doc = booksCol.document(bookId).get().await()
        doc.toObject(Book::class.java)?.also { b ->
            b.bookId        = doc.id
            b.averageRating = (doc.getDouble("averageRating") ?: 0.0).toFloat()
            b.ratingCount   = (doc.getLong("ratingCount") ?: 0L).toInt()
        }
    } catch (e: Exception) { null }

    suspend fun getLowStockBooks(): List<Book> = getAllBooks().filter { it.isLowStock() }

    suspend fun addBook(book: Book) {
        val id = book.bookId.takeIf { !it.isNullOrEmpty() } ?: UUID.randomUUID().toString()
        book.bookId = id
        booksCol.document(id).set(book.toMap()).await()
    }

    suspend fun updateBook(book: Book) {
        val id = book.bookId ?: return
        booksCol.document(id).set(book.toMap()).await()
    }

    suspend fun deleteBook(bookId: String) {
        booksCol.document(bookId).delete().await()
    }

    suspend fun searchBooks(query: String?): List<Book> {
        val all = getAllBooks()
        if (query.isNullOrBlank()) return all
        val q = query.lowercase().trim()
        return all.filter {
            it.title?.lowercase()?.contains(q) == true ||
                    it.author?.lowercase()?.contains(q) == true ||
                    it.category?.lowercase()?.contains(q) == true ||
                    it.isbn?.lowercase()?.contains(q) == true
        }
    }

    fun listenToBooks(onChange: (List<Book>) -> Unit): ListenerRegistration =
        booksCol.orderBy("timestamp").addSnapshotListener { snap, _ ->
            val books = snap?.documents?.mapNotNull { doc ->
                doc.toObject(Book::class.java)?.also { b ->
                    b.bookId        = doc.id
                    b.averageRating = (doc.getDouble("averageRating") ?: 0.0).toFloat()
                    b.ratingCount   = (doc.getLong("ratingCount") ?: 0L).toInt()
                }
            } ?: emptyList()
            onChange(books)
        }

    // ── Borrow records ────────────────────────────────────────────────────────

    suspend fun getAllBorrowRecords(): List<BorrowRecord> = try {
        val snap = borrowsCol.get().await()
        snap.documents.mapNotNull {
            it.toObject(BorrowRecord::class.java)?.also { r -> r.borrowId = it.id }
        }
    } catch (e: Exception) { emptyList() }

    suspend fun addBorrowRecord(record: BorrowRecord): Boolean {
        return try {
            val activeByUser = borrowsCol
                .whereEqualTo("userId", record.userId)
                .whereEqualTo("status", "BORROWED")
                .get().await()
            if (activeByUser.size() >= BorrowRecord.BORROW_LIMIT) return false

            val id = record.borrowId.takeIf { !it.isNullOrEmpty() } ?: UUID.randomUUID().toString()
            record.borrowId = id
            borrowsCol.document(id).set(record.toMap()).await()
            record.bookId?.let { bid ->
                getBookById(bid)?.let { book -> book.borrowBook(); updateBook(book) }
            }
            true
        } catch (e: Exception) {
            throw Exception(": ${e.message}")
        }
    }

    suspend fun returnBook(borrowId: String) {
        try {
            val snap = borrowsCol.document(borrowId).get().await()
            val record = snap.toObject(BorrowRecord::class.java)
                ?.also { it.borrowId = snap.id } ?: return
            if (record.status != "BORROWED") return
            record.returnBook()
            borrowsCol.document(borrowId).set(record.toMap()).await()
            record.bookId?.let { bid ->
                getBookById(bid)?.let { book -> book.returnBook(); updateBook(book) }
            }
        } catch (e: Exception) {
            android.util.Log.e("LibraryRepository", "Failed to return book: ${e.message}")
        }
    }

    suspend fun markFinePaid(borrowId: String) {
        borrowsCol.document(borrowId).update("finePaid", true).await()
    }

    suspend fun getBorrowRecordsByUser(userId: String): List<BorrowRecord> = try {
        val snap = borrowsCol.whereEqualTo("userId", userId).get().await()
        snap.documents.mapNotNull {
            it.toObject(BorrowRecord::class.java)?.also { r -> r.borrowId = it.id }
        }
    } catch (e: Exception) { emptyList() }

    suspend fun getActiveBorrowRecords(): List<BorrowRecord> = try {
        val snap = borrowsCol.whereEqualTo("status", "BORROWED").get().await()
        snap.documents.mapNotNull {
            it.toObject(BorrowRecord::class.java)?.also { r -> r.borrowId = it.id }
        }
    } catch (e: Exception) { emptyList() }

    suspend fun getActiveCountForUser(userId: String): Int {
        return try {
            val snap = borrowsCol
                .whereEqualTo("userId", userId)
                .whereEqualTo("status", "BORROWED")
                .get().await()
            snap.size()
        } catch (e: Exception) { 0 }
    }

    fun listenToBorrowRecords(onChange: (List<BorrowRecord>) -> Unit): ListenerRegistration =
        borrowsCol.addSnapshotListener { snap, _ ->
            val records = snap?.documents?.mapNotNull {
                it.toObject(BorrowRecord::class.java)?.also { r -> r.borrowId = it.id }
            } ?: emptyList()
            onChange(records)
        }

    // ── Reviews ───────────────────────────────────────────────────────────────

    suspend fun addReview(review: BookReview) {
        val id = review.reviewId.takeIf { !it.isNullOrEmpty() } ?: UUID.randomUUID().toString()
        review.reviewId = id
        reviewsCol.document(id).set(review.toMap()).await()
        review.bookId?.let { bid -> recalculateBookRating(bid) }
    }

    suspend fun deleteReview(reviewId: String, bookId: String) {
        reviewsCol.document(reviewId).delete().await()
        recalculateBookRating(bookId)
    }

    suspend fun getReviewsForBook(bookId: String): List<BookReview> = try {
        val snap = reviewsCol.whereEqualTo("bookId", bookId).get().await()
        snap.documents.mapNotNull {
            it.toObject(BookReview::class.java)?.also { r -> r.reviewId = it.id }
        }
    } catch (e: Exception) { emptyList() }

    suspend fun hasUserReviewedBook(userId: String, bookId: String): Boolean {
        return try {
            val snap = reviewsCol
                .whereEqualTo("userId", userId)
                .whereEqualTo("bookId", bookId)
                .limit(1).get().await()
            !snap.isEmpty
        } catch (e: Exception) { false }
    }

    suspend fun hasUserReturnedBook(userId: String, bookId: String): Boolean {
        return try {
            val snap = borrowsCol
                .whereEqualTo("userId", userId)
                .whereEqualTo("bookId", bookId)
                .whereEqualTo("status", "RETURNED")
                .limit(1).get().await()
            !snap.isEmpty
        } catch (e: Exception) { false }
    }

    private suspend fun recalculateBookRating(bookId: String) {
        val reviews = getReviewsForBook(bookId)
        if (reviews.isEmpty()) {
            booksCol.document(bookId).update(
                mapOf("averageRating" to 0f, "ratingCount" to 0)
            ).await()
            return
        }
        val avg = reviews.map { it.rating }.average().toFloat()
        booksCol.document(bookId).update(
            mapOf("averageRating" to avg, "ratingCount" to reviews.size)
        ).await()
    }

    // ── Statistics ────────────────────────────────────────────────────────────

    suspend fun getTotalBooks(): Int = getAllBooks().size
    suspend fun getBooksIssued(): Int = getActiveBorrowRecords().size
    suspend fun getBooksAvailable(): Int = getAllBooks().sumOf { it.availableQuantity }
    suspend fun getOverdueCount(): Int = getActiveBorrowRecords().count { it.isOverdue() }

    // ── Seed ──────────────────────────────────────────────────────────────────

    suspend fun seedDefaultDataIfEmpty() {
        if (getAllBooks().isNotEmpty()) return
        listOf(
            Book(title = "The Great Gatsby", author = "F. Scott Fitzgerald", category = "Fiction", isbn = "978-0-7432-7356-5", quantity = 5, availableQuantity = 5, description = "A classic American novel set in the Jazz Age."),
            Book(title = "To Kill a Mockingbird", author = "Harper Lee", category = "Fiction", isbn = "978-0-06-112008-4", quantity = 4, availableQuantity = 4, description = "A gripping tale of racial injustice."),
            Book(title = "1984", author = "George Orwell", category = "Science Fiction", isbn = "978-0-452-28423-4", quantity = 6, availableQuantity = 6, description = "A dystopian social science fiction novel."),
            Book(title = "Pride and Prejudice", author = "Jane Austen", category = "Romance", isbn = "978-0-14-143951-8", quantity = 3, availableQuantity = 3, description = "A romantic novel of manners."),
            Book(title = "Harry Potter and the Philosopher's Stone", author = "J.K. Rowling", category = "Fantasy", isbn = "978-0-439-70818-8", quantity = 8, availableQuantity = 8, description = "The first Harry Potter book."),
            Book(title = "The Hobbit", author = "J.R.R. Tolkien", category = "Fantasy", isbn = "978-0-547-92822-7", quantity = 5, availableQuantity = 5, description = "Bilbo Baggins' adventure."),
            Book(title = "Introduction to Algorithms", author = "Thomas H. Cormen", category = "Computer Science", isbn = "978-0-262-03384-8", quantity = 3, availableQuantity = 3, description = "A comprehensive algorithms textbook.")
        ).forEach { addBook(it) }
    }
}

// ── Firestore serialization helpers ──────────────────────────────────────────

fun Book.toMap(): Map<String, Any?> = mapOf(
    "bookId"            to bookId,
    "title"             to title,
    "author"            to author,
    "category"          to category,
    "isbn"              to isbn,
    "quantity"          to quantity,
    "availableQuantity" to availableQuantity,
    "description"       to description,
    "coverImageUrl"     to coverImageUrl,
    "timestamp"         to timestamp,
    "averageRating"     to averageRating,
    "ratingCount"       to ratingCount
)

fun User.toMap(): Map<String, Any?> = mapOf(
    "userId"    to userId,
    "name"      to name,
    "email"     to email,
    "password"  to "",
    "userType"  to userType,
    "contact"   to contact,
    "isBlocked" to isBlocked,
    "wishlist"  to wishlist
)

fun BorrowRecord.toMap(): Map<String, Any?> = mapOf(
    "borrowId"           to borrowId,
    "bookId"             to bookId,
    "bookTitle"          to bookTitle,
    "userId"             to userId,
    "userName"           to userName,
    "borrowDate"         to borrowDate,
    "returnDate"         to returnDate,
    "expectedReturnDate" to expectedReturnDate,
    "status"             to status,
    "fineAmount"         to fineAmount,
    "finePaid"           to finePaid
)

fun BookReview.toMap(): Map<String, Any?> = mapOf(
    "reviewId"  to reviewId,
    "bookId"    to bookId,
    "userId"    to userId,
    "userName"  to userName,
    "rating"    to rating,
    "comment"   to comment,
    "timestamp" to timestamp
)