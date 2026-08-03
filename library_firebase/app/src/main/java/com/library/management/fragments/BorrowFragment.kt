package com.library.management.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.library.management.R
import com.library.management.adapters.BorrowRecordAdapter
import com.library.management.data.LibraryRepository
import com.library.management.models.BorrowRecord
import com.library.management.models.User
import kotlinx.coroutines.launch

class BorrowFragment : Fragment(), BorrowRecordAdapter.OnBorrowRecordClickListener {
    private lateinit var rvBorrowRecords: RecyclerView
    private lateinit var tvEmptyState: TextView
    private lateinit var adapter: BorrowRecordAdapter
    private lateinit var repository: LibraryRepository
    private var currentUser: User? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.fragment_borrow, container, false)
        repository      = LibraryRepository.getInstance()
        rvBorrowRecords = view.findViewById(R.id.rv_borrow_records)
        tvEmptyState    = view.findViewById(R.id.tv_empty_state_borrow)
        adapter         = BorrowRecordAdapter(this)
        rvBorrowRecords.layoutManager = LinearLayoutManager(context)
        rvBorrowRecords.adapter = adapter

        lifecycleScope.launch {
            currentUser = repository.getCurrentUser()
            loadBorrowRecords()
        }
        return view
    }

    private suspend fun loadBorrowRecords() {
        val records = when {
            currentUser?.isAdmin() == true -> repository.getAllBorrowRecords()
            currentUser != null -> repository.getBorrowRecordsByUser(currentUser!!.userId!!).filter { it.status == "BORROWED" }
            else -> emptyList()
        }
        if (records.isNotEmpty()) {
            adapter.setRecords(records)
            rvBorrowRecords.visibility = View.VISIBLE
            tvEmptyState.visibility    = View.GONE
        } else {
            rvBorrowRecords.visibility = View.GONE
            tvEmptyState.visibility    = View.VISIBLE
        }
    }

    override fun onReturnClick(record: BorrowRecord) {
        lifecycleScope.launch {
            repository.returnBook(record.borrowId!!)
            Toast.makeText(context, getString(R.string.book_returned), Toast.LENGTH_SHORT).show()
            loadBorrowRecords()
        }
    }

    override fun onMarkFinePaid(record: BorrowRecord) {
        lifecycleScope.launch {
            repository.markFinePaid(record.borrowId!!)
            Toast.makeText(context, "Fine marked as paid", Toast.LENGTH_SHORT).show()
            loadBorrowRecords()
        }
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch { loadBorrowRecords() }
    }
}