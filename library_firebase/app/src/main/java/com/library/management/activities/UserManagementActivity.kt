package com.library.management.activities

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.library.management.R
import com.library.management.data.LibraryRepository
import com.library.management.models.User
import kotlinx.coroutines.launch

class UserManagementActivity : AppCompatActivity() {

    private lateinit var repository: LibraryRepository
    private lateinit var rvUsers: RecyclerView
    private lateinit var tvEmpty: TextView
    private lateinit var adapter: UserManagementAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_user_management)
        repository = LibraryRepository.getInstance()

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "User Management"
        toolbar.setNavigationOnClickListener { finish() }

        rvUsers = findViewById(R.id.rv_users)
        tvEmpty = findViewById(R.id.tv_empty_users)

        adapter = UserManagementAdapter(object : UserManagementAdapter.UserActionListener {
            override fun onViewHistory(user: User) { showBorrowHistory(user) }
            override fun onBlockToggle(user: User) { toggleBlock(user) }
            override fun onClearFines(user: User)  { clearFines(user) }
        })
        rvUsers.layoutManager = LinearLayoutManager(this)
        rvUsers.adapter = adapter
        loadUsers()
    }

    private fun loadUsers() {
        lifecycleScope.launch {
            val users = repository.getAllUsers().filter { it.isStudent() }
            if (users.isEmpty()) {
                tvEmpty.visibility = View.VISIBLE
                rvUsers.visibility = View.GONE
            } else {
                tvEmpty.visibility = View.GONE
                rvUsers.visibility = View.VISIBLE
                adapter.setUsers(users)
            }
        }
    }

    private fun showBorrowHistory(user: User) {
        lifecycleScope.launch {
            val records = repository.getBorrowRecordsByUser(user.userId!!)
            val lines = records.joinToString("\n") { r ->
                "[${r.status}] ${r.bookTitle} — Due: ${r.getExpectedReturnDateFormatted()}" +
                        if (r.fineAmount > 0) " | Fine: $${"%.2f".format(r.fineAmount)}${if (r.finePaid) " ✓" else ""}" else ""
            }.ifEmpty { "No borrow records found." }
            AlertDialog.Builder(this@UserManagementActivity)
                .setTitle("History: ${user.name}")
                .setMessage(lines)
                .setPositiveButton("OK", null)
                .show()
        }
    }

    private fun toggleBlock(user: User) {
        val action = if (user.isBlocked) "unblock" else "block"
        AlertDialog.Builder(this)
            .setTitle("${action.replaceFirstChar { it.uppercase() }} User")
            .setMessage("Are you sure you want to $action ${user.name}?")
            .setPositiveButton("Yes") { _, _ ->
                lifecycleScope.launch {
                    repository.blockUser(user.userId!!, !user.isBlocked)
                    Toast.makeText(this@UserManagementActivity, "User ${action}ed", Toast.LENGTH_SHORT).show()
                    loadUsers()
                }
            }
            .setNegativeButton("No", null).show()
    }

    private fun clearFines(user: User) {
        AlertDialog.Builder(this)
            .setTitle("Clear Fines")
            .setMessage("Mark all fines as paid for ${user.name}?")
            .setPositiveButton("Yes") { _, _ ->
                lifecycleScope.launch {
                    repository.clearUserFines(user.userId!!)
                    Toast.makeText(this@UserManagementActivity, "Fines cleared", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("No", null).show()
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }
}

class UserManagementAdapter(private val listener: UserActionListener) :
    RecyclerView.Adapter<UserManagementAdapter.UVH>() {

    private var users: List<User> = emptyList()

    interface UserActionListener {
        fun onViewHistory(user: User)
        fun onBlockToggle(user: User)
        fun onClearFines(user: User)
    }

    fun setUsers(u: List<User>) { users = u; notifyDataSetChanged() }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        UVH(LayoutInflater.from(parent.context).inflate(R.layout.item_user_management, parent, false))

    override fun getItemCount() = users.size
    override fun onBindViewHolder(holder: UVH, position: Int) = holder.bind(users[position])

    inner class UVH(v: View) : RecyclerView.ViewHolder(v) {
        private val tvName     = v.findViewById<TextView>(R.id.tv_user_name)
        private val tvEmail    = v.findViewById<TextView>(R.id.tv_user_email)
        private val tvStatus   = v.findViewById<TextView>(R.id.tv_user_status)
        private val btnHistory = v.findViewById<MaterialButton>(R.id.btn_view_history)
        private val btnBlock   = v.findViewById<MaterialButton>(R.id.btn_block_user)
        private val btnFines   = v.findViewById<MaterialButton>(R.id.btn_clear_fines)

        fun bind(user: User) {
            tvName.text  = user.name
            tvEmail.text = user.email
            tvStatus.text = if (user.isBlocked) "🚫 Blocked" else "✓ Active"
            tvStatus.setTextColor(itemView.context.getColor(
                if (user.isBlocked) android.R.color.holo_red_dark else android.R.color.holo_green_dark
            ))
            btnBlock.text = if (user.isBlocked) "Unblock" else "Block"
            btnHistory.setOnClickListener { listener.onViewHistory(user) }
            btnBlock.setOnClickListener   { listener.onBlockToggle(user) }
            btnFines.setOnClickListener   { listener.onClearFines(user) }
        }
    }
}