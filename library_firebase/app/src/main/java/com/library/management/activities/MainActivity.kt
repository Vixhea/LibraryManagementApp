package com.library.management.activities

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.navigation.NavigationView
import com.library.management.R
import com.library.management.data.LibraryRepository
import com.library.management.fragments.BooksFragment
import com.library.management.fragments.BorrowFragment
import com.library.management.fragments.DashboardFragment
import com.library.management.fragments.ProfileFragment
import com.library.management.models.User
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity(), NavigationView.OnNavigationItemSelectedListener {

    private lateinit var drawerLayout: DrawerLayout
    private lateinit var bottomNavigation: BottomNavigationView
    private lateinit var repository: LibraryRepository
    private var currentUser: User? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        repository = LibraryRepository.getInstance()

        if (!repository.isLoggedIn()) { redirectToLogin(); return }

        setupToolbar()
        setupNavigationDrawer()
        setupBottomNavigation()

        lifecycleScope.launch {
            currentUser = repository.getCurrentUser()
            if (currentUser == null) {
                redirectToLogin()
                return@launch
            }
            updateNavigationHeader()
        }

        if (savedInstanceState == null) {
            bottomNavigation.selectedItemId = R.id.nav_dashboard
        }
    }

    private fun setupToolbar() {
        setSupportActionBar(findViewById<Toolbar>(R.id.toolbar))
    }

    private fun setupNavigationDrawer() {
        drawerLayout = findViewById(R.id.drawer_layout)
        val navigationView = findViewById<NavigationView>(R.id.nav_view)
        navigationView.setNavigationItemSelectedListener(this)
        val toggle = ActionBarDrawerToggle(
            this, drawerLayout, findViewById(R.id.toolbar),
            R.string.app_name, R.string.app_name
        )
        drawerLayout.addDrawerListener(toggle)
        toggle.syncState()
    }

    private fun setupBottomNavigation() {
        bottomNavigation = findViewById(R.id.bottom_navigation)
        bottomNavigation.setOnItemSelectedListener { item ->
            val fragment: Fragment = when (item.itemId) {
                R.id.nav_books   -> BooksFragment()
                R.id.nav_borrow  -> BorrowFragment()
                R.id.nav_profile -> ProfileFragment()
                else             -> DashboardFragment()
            }
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit()
            true
        }
    }

    private fun updateNavigationHeader() {
        val navigationView = findViewById<NavigationView>(R.id.nav_view)
        val headerView: View = navigationView.getHeaderView(0)
        headerView.findViewById<TextView>(R.id.nav_user_name).text  = currentUser?.name
        headerView.findViewById<TextView>(R.id.nav_user_email).text = currentUser?.email
    }

    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.nav_home           -> bottomNavigation.selectedItemId = R.id.nav_dashboard
            R.id.nav_borrow_history -> startActivity(Intent(this, BorrowHistoryActivity::class.java))
            R.id.nav_logout         -> showLogoutDialog()
        }
        drawerLayout.closeDrawer(GravityCompat.START)
        return true
    }

    private fun showLogoutDialog() {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.logout))
            .setMessage(getString(R.string.confirm_logout))
            .setPositiveButton(getString(R.string.yes)) { _, _ -> performLogout() }
            .setNegativeButton(getString(R.string.no), null)
            .show()
    }

    private fun performLogout() {
        repository.logout()
        Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show()
        redirectToLogin()
    }

    private fun redirectToLogin() {
        startActivity(Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (drawerLayout.isDrawerOpen(GravityCompat.START)) drawerLayout.closeDrawer(GravityCompat.START)
        else super.onBackPressed()
    }
}