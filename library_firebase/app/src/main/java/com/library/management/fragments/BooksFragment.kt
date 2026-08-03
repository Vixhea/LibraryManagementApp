package com.library.management.fragments

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.TextInputEditText
import com.library.management.R
import com.library.management.activities.AddEditBookActivity
import com.library.management.activities.BookDetailsActivity
import com.library.management.adapters.BookAdapter
import com.library.management.data.LibraryRepository
import com.library.management.models.Book
import com.library.management.models.User
import com.library.management.viewmodels.BookViewModel
import kotlinx.coroutines.launch

class BooksFragment : Fragment(), BookAdapter.OnBookClickListener {
    private lateinit var rvBooks: RecyclerView
    private lateinit var tvEmptyState: TextView
    private lateinit var etSearch: TextInputEditText
    private lateinit var btnFilter: MaterialButton
    private lateinit var btnSort: MaterialButton
    private lateinit var fabAddBook: FloatingActionButton
    private lateinit var adapter: BookAdapter
    private lateinit var viewModel: BookViewModel
    private lateinit var repository: LibraryRepository
    private var currentUser: User? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_books, container, false)

        repository = LibraryRepository.getInstance()
        viewModel  = ViewModelProvider(this)[BookViewModel::class.java]

        initializeViews(view)

        // Initialize adapter immediately with default (non-admin) mode
        // Will be updated once user loads
        adapter = BookAdapter(this, false)
        rvBooks.layoutManager = LinearLayoutManager(context)
        rvBooks.adapter = adapter

        setupSearchFunctionality()
        setupObservers()
        setupClickListeners()

        // Load user then update adapter and FAB visibility
        lifecycleScope.launch {
            currentUser = repository.getCurrentUser()
            val isAdmin = currentUser?.isAdmin() == true
            fabAddBook.visibility = if (isAdmin) View.VISIBLE else View.GONE
            // Reinitialize adapter with correct admin mode
            adapter = BookAdapter(this@BooksFragment, isAdmin)
            rvBooks.adapter = adapter
            // Reload books into new adapter
            viewModel.loadBooks()
        }

        return view
    }

    private fun initializeViews(view: View) {
        rvBooks      = view.findViewById(R.id.rv_books)
        tvEmptyState = view.findViewById(R.id.tv_empty_state)
        etSearch     = view.findViewById(R.id.et_search)
        btnFilter    = view.findViewById(R.id.btn_filter)
        btnSort      = view.findViewById(R.id.btn_sort)
        fabAddBook   = view.findViewById(R.id.fab_add_book)
        fabAddBook.visibility = View.GONE // hide until user role is confirmed
    }

    private fun setupSearchFunctionality() {
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                viewModel.searchBooks(s.toString())
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun setupObservers() {
        viewModel.booksLiveData.observe(viewLifecycleOwner) { books ->
            if (!books.isNullOrEmpty()) {
                adapter.setBooks(books)
                rvBooks.visibility      = View.VISIBLE
                tvEmptyState.visibility = View.GONE
            } else {
                rvBooks.visibility      = View.GONE
                tvEmptyState.visibility = View.VISIBLE
            }
        }
        viewModel.errorLiveData.observe(viewLifecycleOwner) { error ->
            error?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
        }
    }

    private fun setupClickListeners() {
        fabAddBook.setOnClickListener {
            startActivity(Intent(activity, AddEditBookActivity::class.java))
        }
        btnFilter.setOnClickListener { showFilterDialog() }
        btnSort.setOnClickListener { showSortDialog() }
    }

    private fun showFilterDialog() {
        val options = arrayOf(
            "All Books", "Available Only", "Fiction", "Science Fiction",
            "Fantasy", "Romance", "Computer Science", "History", "Biography"
        )
        AlertDialog.Builder(requireContext())
            .setTitle("Filter Books")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> viewModel.filterByCategory("All")
                    1 -> viewModel.filterByAvailability(true)
                    else -> viewModel.filterByCategory(options[which])
                }
            }.show()
    }

    private fun showSortDialog() {
        val options = arrayOf("Title (A-Z)", "Title (Z-A)", "Author (A-Z)", "Author (Z-A)")
        AlertDialog.Builder(requireContext())
            .setTitle("Sort Books")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> viewModel.sortBooksByTitle(true)
                    1 -> viewModel.sortBooksByTitle(false)
                    2 -> viewModel.sortBooksByAuthor(true)
                    3 -> viewModel.sortBooksByAuthor(false)
                }
            }.show()
    }

    override fun onBookClick(book: Book) {
        startActivity(Intent(activity, BookDetailsActivity::class.java).putExtra("book", book))
    }

    override fun onEditClick(book: Book) {
        startActivity(Intent(activity, AddEditBookActivity::class.java).putExtra("book", book))
    }

    override fun onDeleteClick(book: Book) {
        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.delete_book))
            .setMessage(getString(R.string.confirm_delete))
            .setPositiveButton(getString(R.string.yes)) { _, _ ->
                viewModel.deleteBook(book.bookId!!)
                Toast.makeText(context, getString(R.string.book_deleted), Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(getString(R.string.no), null)
            .show()
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadBooks()
    }
}