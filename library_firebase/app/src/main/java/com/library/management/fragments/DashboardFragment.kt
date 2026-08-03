package com.library.management.fragments

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.textfield.TextInputEditText
import com.library.management.R
import com.library.management.activities.BookDetailsActivity
import com.library.management.adapters.BookAdapter
import com.library.management.data.LibraryRepository
import com.library.management.models.Book
import com.library.management.models.BorrowRecord
import com.library.management.models.User
import com.library.management.services.LibraryNotificationService
import com.library.management.utils.WrapContentGridLayoutManager
import kotlinx.coroutines.launch

class DashboardFragment : Fragment() {
    private lateinit var repository: LibraryRepository
    private lateinit var tvWelcome: TextView
    private lateinit var tvTotalBooks: TextView
    private lateinit var tvBooksIssued: TextView
    private lateinit var tvBooksAvailable: TextView
    private lateinit var chipGroupCategories: ChipGroup
    private lateinit var rvCategoryBooks: RecyclerView
    private lateinit var bookAdapter: BookAdapter
    private lateinit var etDashSearch: TextInputEditText
    private lateinit var rvSearchResults: RecyclerView
    private lateinit var searchAdapter: BookAdapter
    private lateinit var tvBorrowQuota: TextView
    private var selectedCategory = "All"
    private var currentUser: User? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repository = LibraryRepository.getInstance()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.fragment_dashboard, container, false)

        tvWelcome           = view.findViewById(R.id.tv_welcome)
        tvTotalBooks        = view.findViewById(R.id.tv_total_books)
        tvBooksIssued       = view.findViewById(R.id.tv_books_issued)
        tvBooksAvailable    = view.findViewById(R.id.tv_books_available)
        chipGroupCategories = view.findViewById(R.id.chip_group_categories)
        rvCategoryBooks     = view.findViewById(R.id.rv_category_books)
        etDashSearch        = view.findViewById(R.id.et_dash_search)
        rvSearchResults     = view.findViewById(R.id.rv_search_results)
        tvBorrowQuota       = view.findViewById(R.id.tv_borrow_quota)

        setupBooksRecyclerView()
        setupSearchRecyclerView()
        setupCategoryTabs()
        setupSearch()

        lifecycleScope.launch {
            currentUser = repository.getCurrentUser()
            setupWelcomeMessage()
            loadDashboardData()
            loadCategoryBooks()
            setupRoleSpecificUI()
            if (currentUser?.isStudent() == true) {
                LibraryNotificationService.checkDueDatesLocally(requireContext())
            }
        }
        return view
    }

    private suspend fun setupWelcomeMessage() {
        currentUser?.let { tvWelcome.text = "Welcome, ${it.name}!" }
    }

    private suspend fun loadDashboardData() {
        tvTotalBooks.text     = repository.getTotalBooks().toString()
        tvBooksIssued.text    = repository.getBooksIssued().toString()
        tvBooksAvailable.text = repository.getBooksAvailable().toString()
    }

    private suspend fun setupRoleSpecificUI() {
        if (currentUser?.isAdmin() == true) {
            tvBorrowQuota.visibility = View.GONE
        } else {
            val userId = currentUser?.userId ?: return
            val active = repository.getActiveCountForUser(userId)
            val remaining = BorrowRecord.BORROW_LIMIT - active
            tvBorrowQuota.visibility = View.VISIBLE
            tvBorrowQuota.text = "📚 Borrow Quota: $active/${BorrowRecord.BORROW_LIMIT} books — $remaining remaining"
        }
    }

    private fun setupSearch() {
        etDashSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun afterTextChanged(s: Editable?) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s?.toString()?.trim() ?: ""
                if (query.isEmpty()) {
                    rvSearchResults.visibility = View.GONE
                    rvCategoryBooks.visibility = View.VISIBLE
                } else {
                    lifecycleScope.launch {
                        val results = repository.searchBooks(query)
                        searchAdapter.setBooks(results)
                        rvSearchResults.visibility = View.VISIBLE
                        rvCategoryBooks.visibility = View.GONE
                    }
                }
            }
        })
    }

    private fun setupCategoryTabs() {
        chipGroupCategories.setOnCheckedStateChangeListener { group, checkedIds ->
            if (checkedIds.isEmpty()) return@setOnCheckedStateChangeListener
            val chip = group.findViewById<Chip>(checkedIds[0])
            chip?.let {
                selectedCategory = it.text.toString()
                lifecycleScope.launch { loadCategoryBooks() }
            }
        }
    }

    private fun setupBooksRecyclerView() {
        val clickListener = object : BookAdapter.OnBookClickListener {
            override fun onBookClick(book: Book) {
                startActivity(Intent(requireContext(), BookDetailsActivity::class.java).putExtra("book", book))
            }
            override fun onEditClick(book: Book) {}
            override fun onDeleteClick(book: Book) {}
        }
        bookAdapter = BookAdapter(clickListener, false, BookAdapter.LayoutType.CATEGORY)
        rvCategoryBooks.layoutManager = WrapContentGridLayoutManager(requireContext(), 2)
        rvCategoryBooks.adapter = bookAdapter
    }

    private fun setupSearchRecyclerView() {
        searchAdapter = BookAdapter(object : BookAdapter.OnBookClickListener {
            override fun onBookClick(book: Book) {
                startActivity(Intent(requireContext(), BookDetailsActivity::class.java).putExtra("book", book))
            }
            override fun onEditClick(book: Book) {}
            override fun onDeleteClick(book: Book) {}
        }, false)
        rvSearchResults.layoutManager = LinearLayoutManager(requireContext())
        rvSearchResults.adapter = searchAdapter
        rvSearchResults.visibility = View.GONE
    }

    private suspend fun loadCategoryBooks() {
        val allBooks = repository.getAllBooks()
        val filtered = when (selectedCategory) {
            "All"    -> allBooks
            "Sci-Fi" -> allBooks.filter { it.category?.contains("Science", ignoreCase = true) == true }.take(6)
            "CS"     -> allBooks.filter { it.category?.contains("Computer", ignoreCase = true) == true }.take(6)
            else     -> allBooks.filter { it.category?.equals(selectedCategory, ignoreCase = true) == true }.take(6)
        }
        bookAdapter.setBooks(filtered)
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            loadDashboardData()
            loadCategoryBooks()
            setupRoleSpecificUI()
        }
    }
}