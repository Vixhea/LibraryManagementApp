package com.library.management.fragments

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.switchmaterial.SwitchMaterial
import com.library.management.R
import com.library.management.activities.BorrowHistoryActivity
import com.library.management.activities.LoginActivity
import com.library.management.activities.UserManagementActivity
import com.library.management.activities.WishlistActivity
import com.library.management.adapters.BookAdapter
import com.library.management.data.LibraryRepository
import com.library.management.models.Book
import com.library.management.models.BorrowRecord
import com.library.management.models.User
import com.library.management.utils.WrapContentGridLayoutManager
import kotlinx.coroutines.launch

class ProfileFragment : Fragment() {
    private var tvUserName: TextView? = null
    private var tvUserEmail: TextView? = null
    private var tvUserType: TextView? = null
    private var tvUserContact: TextView? = null
    private var tvBorrowQuota: TextView? = null
    private var btnLogout: MaterialButton? = null
    private var cardBorrowHistory: MaterialCardView? = null
    private var cardWishlist: MaterialCardView? = null
    private var cardAdminPanel: MaterialCardView? = null
    private var llAdminPanelHeader: LinearLayout? = null
    private var llAdminPanelContent: LinearLayout? = null
    private var ivAdminPanelArrow: ImageView? = null
    private var tvAdminTotalUsers: TextView? = null
    private var tvAdminActiveBorrows: TextView? = null
    private var tvAdminAvailableBooks: TextView? = null
    private var tvAdminOverdue: TextView? = null
    private var tvAdminUnpaidFines: TextView? = null
    private var tvAdminBlockedUsers: TextView? = null
    private var tvLowStockHeaderProfile: TextView? = null
    private var rvLowStockProfile: RecyclerView? = null
    private var btnUserManagementProfile: MaterialButton? = null
    private var btnBorrowRecordsProfile: MaterialButton? = null
    private var lowStockAdapter: BookAdapter? = null
    private var switchDarkMode: SwitchMaterial? = null
    private lateinit var repository: LibraryRepository
    private var currentUser: User? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.fragment_profile, container, false)

        repository               = LibraryRepository.getInstance()
        tvUserName               = view.findViewById(R.id.tv_user_name)
        tvUserEmail              = view.findViewById(R.id.tv_user_email)
        tvUserType               = view.findViewById(R.id.tv_user_type)
        tvUserContact            = view.findViewById(R.id.tv_user_contact)
        tvBorrowQuota            = view.findViewById(R.id.tv_borrow_quota_profile)
        btnLogout                = view.findViewById(R.id.btn_logout)
        cardBorrowHistory        = view.findViewById(R.id.card_borrow_history)
        cardWishlist             = view.findViewById(R.id.card_wishlist)
        cardAdminPanel           = view.findViewById(R.id.card_admin_panel)
        llAdminPanelHeader       = view.findViewById(R.id.ll_admin_panel_header)
        llAdminPanelContent      = view.findViewById(R.id.ll_admin_panel_content)
        ivAdminPanelArrow        = view.findViewById(R.id.iv_admin_panel_arrow)
        tvAdminTotalUsers        = view.findViewById(R.id.tv_admin_total_users)
        tvAdminActiveBorrows     = view.findViewById(R.id.tv_admin_active_borrows)
        tvAdminAvailableBooks    = view.findViewById(R.id.tv_admin_available_books)
        tvAdminOverdue           = view.findViewById(R.id.tv_admin_overdue)
        tvAdminUnpaidFines       = view.findViewById(R.id.tv_admin_unpaid_fines)
        tvAdminBlockedUsers      = view.findViewById(R.id.tv_admin_blocked_users)
        tvLowStockHeaderProfile  = view.findViewById(R.id.tv_low_stock_header_profile)
        rvLowStockProfile        = view.findViewById(R.id.rv_low_stock_profile)
        btnUserManagementProfile = view.findViewById(R.id.btn_user_management_profile)
        btnBorrowRecordsProfile  = view.findViewById(R.id.btn_borrow_records_profile)
        switchDarkMode           = view.findViewById(R.id.switch_dark_mode)

        setupDarkModeToggle()
        setupClickListeners()

        lifecycleScope.launch {
            try {
                currentUser = repository.getCurrentUser()
                displayUserInfo()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        return view
    }

    override fun onDestroyView() {
        super.onDestroyView()
        tvUserName = null
        tvUserEmail = null
        tvUserType = null
        tvUserContact = null
        tvBorrowQuota = null
        btnLogout = null
        cardBorrowHistory = null
        cardWishlist = null
        cardAdminPanel = null
        llAdminPanelHeader = null
        llAdminPanelContent = null
        ivAdminPanelArrow = null
        tvAdminTotalUsers = null
        tvAdminActiveBorrows = null
        tvAdminAvailableBooks = null
        tvAdminOverdue = null
        tvAdminUnpaidFines = null
        tvAdminBlockedUsers = null
        tvLowStockHeaderProfile = null
        rvLowStockProfile = null
        btnUserManagementProfile = null
        btnBorrowRecordsProfile = null
        lowStockAdapter = null
        switchDarkMode = null
    }

    private fun setupDarkModeToggle() {
        val prefs = requireContext().getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val isDark = prefs.getBoolean("dark_mode", false)
        switchDarkMode?.isChecked = isDark

        switchDarkMode?.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("dark_mode", isChecked).apply()
            AppCompatDelegate.setDefaultNightMode(
                if (isChecked) AppCompatDelegate.MODE_NIGHT_YES
                else AppCompatDelegate.MODE_NIGHT_NO
            )
        }
    }

    private suspend fun displayUserInfo() {
        if (!isAdded) return
        currentUser?.let {
            tvUserName?.text    = it.name
            tvUserEmail?.text   = it.email
            tvUserType?.text    = it.userType
            tvUserContact?.text = it.contact

            if (it.isAdmin()) {
                tvBorrowQuota?.visibility  = View.GONE
                cardWishlist?.visibility   = View.GONE
                cardAdminPanel?.visibility = View.VISIBLE

                // Set up low stock RecyclerView
                val clickListener = object : BookAdapter.OnBookClickListener {
                    override fun onBookClick(book: Book) {}
                    override fun onEditClick(book: Book) {}
                    override fun onDeleteClick(book: Book) {}
                }
                lowStockAdapter = BookAdapter(clickListener, false, BookAdapter.LayoutType.CATEGORY)
                rvLowStockProfile?.layoutManager = WrapContentGridLayoutManager(requireContext(), 2)
                rvLowStockProfile?.adapter = lowStockAdapter

                // Row 1 stats
                val allUsers = repository.getAllUsers()
                tvAdminTotalUsers?.text     = allUsers.filter { u -> u.isStudent() }.size.toString()
                tvAdminActiveBorrows?.text  = repository.getBooksIssued().toString()
                tvAdminAvailableBooks?.text = repository.getBooksAvailable().toString()

                // Row 2 stats
                val allRecords = repository.getAllBorrowRecords()
                val unpaidFines = allRecords
                    .filter { r -> r.fineAmount > 0 && !r.finePaid }
                    .sumOf { r -> r.fineAmount }
                tvAdminOverdue?.text       = repository.getOverdueCount().toString()
                tvAdminUnpaidFines?.text   = "$${String.format("%.0f", unpaidFines)}"
                tvAdminBlockedUsers?.text  = allUsers.count { u -> u.isBlocked }.toString()

                // Low stock books
                val lowStock = repository.getLowStockBooks()
                if (lowStock.isNotEmpty()) {
                    tvLowStockHeaderProfile?.visibility = View.VISIBLE
                    rvLowStockProfile?.visibility       = View.VISIBLE
                    lowStockAdapter?.setBooks(lowStock)
                }

            } else if (it.isStudent()) {
                val active    = repository.getActiveCountForUser(it.userId!!)
                val remaining = BorrowRecord.BORROW_LIMIT - active
                tvBorrowQuota?.visibility = View.VISIBLE
                tvBorrowQuota?.text = "Borrow Quota: $active/${BorrowRecord.BORROW_LIMIT} books — $remaining slot${if (remaining == 1) "" else "s"} remaining"
                cardWishlist?.visibility = View.VISIBLE
            } else {
                tvBorrowQuota?.visibility  = View.GONE
                cardWishlist?.visibility   = View.GONE
                cardAdminPanel?.visibility = View.GONE
            }
        }
    }

    private fun setupClickListeners() {
        btnLogout?.setOnClickListener { showLogoutDialog() }
        cardBorrowHistory?.setOnClickListener { startActivity(Intent(activity, BorrowHistoryActivity::class.java)) }
        cardWishlist?.setOnClickListener { startActivity(Intent(activity, WishlistActivity::class.java)) }
        btnUserManagementProfile?.setOnClickListener { startActivity(Intent(activity, UserManagementActivity::class.java)) }
        btnBorrowRecordsProfile?.setOnClickListener { startActivity(Intent(activity, BorrowHistoryActivity::class.java)) }

        // Expand/collapse on header tap
        llAdminPanelHeader?.setOnClickListener {
            if (llAdminPanelContent?.visibility == View.VISIBLE) {
                llAdminPanelContent?.visibility = View.GONE
                ivAdminPanelArrow?.rotation = 90f
            } else {
                llAdminPanelContent?.visibility = View.VISIBLE
                ivAdminPanelArrow?.rotation = 270f
            }
        }
    }

    private fun showLogoutDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.logout))
            .setMessage(getString(R.string.confirm_logout))
            .setPositiveButton(getString(R.string.yes)) { _, _ ->
                repository.logout()
                startActivity(Intent(activity, LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                })
                activity?.finish()
            }
            .setNegativeButton(getString(R.string.no), null).show()
    }
}