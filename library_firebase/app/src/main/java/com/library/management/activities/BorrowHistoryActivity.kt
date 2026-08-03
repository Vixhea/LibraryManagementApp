package com.library.management.activities

import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.library.management.R
import com.library.management.adapters.BorrowHistoryAdapter
import com.library.management.data.LibraryRepository
import com.library.management.models.User
import kotlinx.coroutines.launch

class BorrowHistoryActivity : AppCompatActivity() {
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: BorrowHistoryAdapter
    private lateinit var tvEmptyState: TextView
    private lateinit var repository: LibraryRepository
    private var currentUser: User? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_borrow_history)

        repository = LibraryRepository.getInstance()
        recyclerView = findViewById(R.id.rv_borrow_history)
        tvEmptyState = findViewById(R.id.tv_empty_state)
        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = BorrowHistoryAdapter()
        recyclerView.adapter = adapter

        lifecycleScope.launch {
            currentUser = repository.getCurrentUser()
            setupToolbar()
            loadBorrowHistory()
        }
    }

    private fun setupToolbar() {
        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.let {
            it.setDisplayHomeAsUpEnabled(true)
            it.setDisplayShowHomeEnabled(true)
            it.title = if (currentUser?.userType == "ADMIN") "All Borrow History" else "My Borrow History"
        }
    }

    private suspend fun loadBorrowHistory() {
        val records = when {
            currentUser?.userType == "ADMIN" -> repository.getAllBorrowRecords()
            currentUser != null -> repository.getBorrowRecordsByUser(currentUser!!.userId!!)
            else -> emptyList()
        }
        if (records.isEmpty()) {
            recyclerView.visibility = View.GONE
            tvEmptyState.visibility = View.VISIBLE
            tvEmptyState.text = if (currentUser?.userType == "ADMIN") "No borrow records found in the system" else "You haven't borrowed any books yet"
        } else {
            recyclerView.visibility = View.VISIBLE
            tvEmptyState.visibility = View.GONE
            adapter.setRecords(records)
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) { finish(); return true }
        return super.onOptionsItemSelected(item)
    }
}
