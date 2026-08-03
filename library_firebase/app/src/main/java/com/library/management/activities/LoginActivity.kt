package com.library.management.activities

import android.content.Intent
import android.os.Bundle
import android.text.TextUtils
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.library.management.R
import com.library.management.data.LibraryRepository
import com.library.management.services.LibraryNotificationService
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {
    private lateinit var etEmail: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var btnLogin: MaterialButton
    private lateinit var btnGoRegister: MaterialButton
    private lateinit var repository: LibraryRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)
        repository = LibraryRepository.getInstance()
        LibraryNotificationService.createNotificationChannel(this)
        initializeViews()
        setupClickListeners()
    }

    private fun initializeViews() {
        etEmail       = findViewById(R.id.et_email)
        etPassword    = findViewById(R.id.et_password)
        btnLogin      = findViewById(R.id.btn_login)
        btnGoRegister = findViewById(R.id.btn_go_register)
    }

    private fun setupClickListeners() {
        btnLogin.setOnClickListener { performLogin() }
        btnGoRegister.setOnClickListener { startActivity(Intent(this, RegisterActivity::class.java)) }
    }

    private fun performLogin() {
        val email    = etEmail.text.toString().trim()
        val password = etPassword.text.toString().trim()
        if (TextUtils.isEmpty(email))    { etEmail.error = "Email is required"; etEmail.requestFocus(); return }
        if (TextUtils.isEmpty(password)) { etPassword.error = "Password is required"; etPassword.requestFocus(); return }

        btnLogin.isEnabled = false
        lifecycleScope.launch {
            val user = repository.login(email, password)
            if (user != null) {
                repository.seedDefaultDataIfEmpty()
                Toast.makeText(this@LoginActivity, getString(R.string.login_success), Toast.LENGTH_SHORT).show()
                startActivity(Intent(this@LoginActivity, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                })
                finish()
            } else {
                val potentialUser = repository.getUserByEmail(email)
                val msg = if (potentialUser?.isBlocked == true)
                    "Your account has been blocked. Please contact the library administrator."
                else getString(R.string.login_failed)
                Toast.makeText(this@LoginActivity, msg, Toast.LENGTH_LONG).show()
                etPassword.setText("")
                btnLogin.isEnabled = true
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        super.onBackPressed()
        finishAffinity()
    }
}