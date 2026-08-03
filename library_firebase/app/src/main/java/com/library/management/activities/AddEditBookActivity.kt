package com.library.management.activities

import android.graphics.drawable.Drawable
import android.os.Bundle
import android.text.TextUtils
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.library.management.R
import com.library.management.data.LibraryRepository
import com.library.management.models.Book
import kotlinx.coroutines.launch
import java.io.InputStream
import java.net.URL
import java.util.*

class AddEditBookActivity : AppCompatActivity() {
    private lateinit var etTitle: TextInputEditText
    private lateinit var etAuthor: TextInputEditText
    private lateinit var etIsbn: TextInputEditText
    private lateinit var etQuantity: TextInputEditText
    private lateinit var etDescription: TextInputEditText
    private lateinit var etCoverImageUrl: TextInputEditText
    private lateinit var ivBookCoverPreview: ImageView
    private lateinit var btnSelectCover: MaterialButton
    private lateinit var actvCategory: AutoCompleteTextView
    private lateinit var btnSave: MaterialButton
    private lateinit var btnCancel: MaterialButton
    private lateinit var repository: LibraryRepository
    private var existingBook: Book? = null
    private var isEditMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_edit_book)

        repository = LibraryRepository.getInstance()
        existingBook = intent.getSerializableExtra("book") as? Book
        isEditMode = existingBook != null

        setupToolbar()
        initializeViews()
        setupCategoryDropdown()
        if (isEditMode) populateFields()
        setupClickListeners()
    }

    private fun setupToolbar() {
        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.let {
            it.setDisplayHomeAsUpEnabled(true)
            it.title = if (isEditMode) getString(R.string.edit_book) else getString(R.string.add_book)
        }
        toolbar.setNavigationOnClickListener { finish() }
    }

    private fun initializeViews() {
        etTitle = findViewById(R.id.et_book_title)
        etAuthor = findViewById(R.id.et_book_author)
        etIsbn = findViewById(R.id.et_book_isbn)
        etQuantity = findViewById(R.id.et_book_quantity)
        etDescription = findViewById(R.id.et_book_description)
        etCoverImageUrl = findViewById(R.id.et_cover_image_url)
        ivBookCoverPreview = findViewById(R.id.iv_book_cover_preview)
        btnSelectCover = findViewById(R.id.btn_select_cover)
        actvCategory = findViewById(R.id.actv_book_category)
        btnSave = findViewById(R.id.btn_save_book)
        btnCancel = findViewById(R.id.btn_cancel_book)
    }

    private fun setupCategoryDropdown() {
        val categories = arrayOf("Fiction","Science Fiction","Fantasy","Romance","Computer Science","History","Biography","Mystery","Thriller","Poetry","Drama","Other")
        actvCategory.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, categories))
    }

    private fun populateFields() {
        existingBook?.let { book ->
            etTitle.setText(book.title)
            etAuthor.setText(book.author)
            etIsbn.setText(book.isbn)
            etQuantity.setText(book.quantity.toString())
            etDescription.setText(book.description)
            etCoverImageUrl.setText(book.coverImageUrl)
            actvCategory.setText(book.category, false)
            if (!book.coverImageUrl.isNullOrEmpty()) loadCoverImage(book.coverImageUrl!!)
        }
    }

    private fun setupClickListeners() {
        btnSave.setOnClickListener { saveBook() }
        btnCancel.setOnClickListener { finish() }
        btnSelectCover.setOnClickListener {
            val url = etCoverImageUrl.text.toString().trim()
            if (url.isNotEmpty()) loadCoverImage(url)
            else Toast.makeText(this, "Please enter an image URL first", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadCoverImage(imageUrl: String) {
        Thread {
            try {
                val inputStream: InputStream = URL(imageUrl).openStream()
                val drawable = Drawable.createFromStream(inputStream, "book_cover_preview")
                runOnUiThread {
                    if (drawable != null) { ivBookCoverPreview.setImageDrawable(drawable); Toast.makeText(this, "Cover image loaded", Toast.LENGTH_SHORT).show() }
                    else { ivBookCoverPreview.setImageResource(android.R.drawable.ic_menu_gallery); Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show() }
                }
            } catch (e: Exception) {
                runOnUiThread { ivBookCoverPreview.setImageResource(android.R.drawable.ic_menu_gallery); Toast.makeText(this, "Invalid image URL", Toast.LENGTH_SHORT).show() }
            }
        }.start()
    }

    private fun saveBook() {
        val title = etTitle.text.toString().trim()
        val author = etAuthor.text.toString().trim()
        val isbn = etIsbn.text.toString().trim()
        val quantityStr = etQuantity.text.toString().trim()
        var description = etDescription.text.toString().trim()
        val category = actvCategory.text.toString().trim()
        val coverImageUrl = etCoverImageUrl.text.toString().trim()

        if (TextUtils.isEmpty(title)) { etTitle.error = "Title is required"; etTitle.requestFocus(); return }
        if (TextUtils.isEmpty(author)) { etAuthor.error = "Author is required"; etAuthor.requestFocus(); return }
        if (TextUtils.isEmpty(isbn)) { etIsbn.error = "ISBN is required"; etIsbn.requestFocus(); return }
        if (TextUtils.isEmpty(quantityStr)) { etQuantity.error = "Quantity is required"; etQuantity.requestFocus(); return }
        if (TextUtils.isEmpty(category)) { actvCategory.error = "Category is required"; actvCategory.requestFocus(); return }

        val quantity = try {
            val q = quantityStr.toInt(); if (q <= 0) throw NumberFormatException(); q
        } catch (e: NumberFormatException) { etQuantity.error = "Enter valid quantity"; etQuantity.requestFocus(); return }

        if (TextUtils.isEmpty(description)) description = "No description available."
        btnSave.isEnabled = false

        lifecycleScope.launch {
            try {
                if (isEditMode && existingBook != null) {
                    existingBook?.let { book ->
                        book.title = title; book.author = author; book.isbn = isbn
                        book.category = category; book.description = description
                        book.coverImageUrl = coverImageUrl.ifEmpty { null }
                        val diff = quantity - book.quantity
                        book.quantity = quantity; book.availableQuantity = book.availableQuantity + diff
                        repository.updateBook(book)
                        Toast.makeText(this@AddEditBookActivity, getString(R.string.book_updated), Toast.LENGTH_SHORT).show()
                    }
                } else {
                    val newBook = Book(bookId=UUID.randomUUID().toString(), title=title, author=author, category=category, isbn=isbn, quantity=quantity, availableQuantity=quantity, description=description, coverImageUrl=coverImageUrl.ifEmpty { null })
                    repository.addBook(newBook)
                    Toast.makeText(this@AddEditBookActivity, getString(R.string.book_added), Toast.LENGTH_SHORT).show()
                }
                finish()
            } catch (e: Exception) {
                Toast.makeText(this@AddEditBookActivity, "Error saving book: ${e.message}", Toast.LENGTH_SHORT).show()
                btnSave.isEnabled = true
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }
}
