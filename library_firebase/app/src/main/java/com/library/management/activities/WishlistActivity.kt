package com.library.management.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.library.management.R
import com.library.management.adapters.BookAdapter
import com.library.management.data.LibraryRepository
import com.library.management.models.Book
import kotlinx.coroutines.launch

class WishlistActivity : AppCompatActivity(), BookAdapter.OnBookClickListener {

    private lateinit var repository: LibraryRepository
    private lateinit var rvWishlist: RecyclerView
    private lateinit var tvEmpty: TextView
    private lateinit var adapter: BookAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_wishlist)
        repository = LibraryRepository.getInstance()

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "My Wishlist"
        toolbar.setNavigationOnClickListener { finish() }

        rvWishlist = findViewById(R.id.rv_wishlist)
        tvEmpty    = findViewById(R.id.tv_empty_wishlist)

        adapter = BookAdapter(this, false)
        rvWishlist.layoutManager = LinearLayoutManager(this)
        rvWishlist.adapter = adapter
        loadWishlist()
    }

    private fun loadWishlist() {
        lifecycleScope.launch {
            val user = repository.getCurrentUser() ?: return@launch
            val books = repository.getWishlistBooks(user.userId!!)
            if (books.isEmpty()) {
                tvEmpty.visibility    = View.VISIBLE
                rvWishlist.visibility = View.GONE
            } else {
                tvEmpty.visibility    = View.GONE
                rvWishlist.visibility = View.VISIBLE
                adapter.setBooks(books)
            }
        }
    }

    override fun onBookClick(book: Book) {
        startActivity(Intent(this, BookDetailsActivity::class.java).putExtra("book", book))
    }
    override fun onEditClick(book: Book) {}
    override fun onDeleteClick(book: Book) {}
    override fun onSupportNavigateUp(): Boolean { finish(); return true }
}