package com.library.management.activities

import android.content.Intent
import android.os.Bundle
import android.text.TextUtils
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.library.management.R
import com.library.management.data.LibraryRepository
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {

    private lateinit var etName: TextInputEditText
    private lateinit var etEmail: TextInputEditText
    private lateinit var etContact: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var etConfirmPassword: TextInputEditText
    private lateinit var etAdminCode: TextInputEditText
    private lateinit var btnRegister: MaterialButton
    private lateinit var btnBackToLogin: MaterialButton
    private lateinit var repository: LibraryRepository

    private val ADMIN_SECRET_CODE = "ADMIN2024"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        repository = LibraryRepository.getInstance()
        setupToolbar()
        initializeViews()
        setupClickListeners()
    }

    private fun setupToolbar() {
        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.let {
            it.setDisplayHomeAsUpEnabled(true)
            it.title = getString(R.string.register_title)
        }
        toolbar.setNavigationOnClickListener { finish() }
    }

    private fun initializeViews() {
        etName            = findViewById(R.id.et_reg_name)
        etEmail           = findViewById(R.id.et_reg_email)
        etContact         = findViewById(R.id.et_reg_contact)
        etPassword        = findViewById(R.id.et_reg_password)
        etConfirmPassword = findViewById(R.id.et_reg_confirm_password)
        etAdminCode       = findViewById(R.id.et_admin_code)
        btnRegister       = findViewById(R.id.btn_register)
        btnBackToLogin    = findViewById(R.id.btn_back_to_login)
    }

    private fun setupClickListeners() {
        btnRegister.setOnClickListener { performRegister() }
        btnBackToLogin.setOnClickListener { finish() }
    }

    private fun performRegister() {
        val name            = etName.text.toString().trim()
        val email           = etEmail.text.toString().trim()
        val contact         = etContact.text.toString().trim()
        val password        = etPassword.text.toString().trim()
        val confirmPassword = etConfirmPassword.text.toString().trim()
        val adminCode       = etAdminCode.text.toString().trim()

        if (TextUtils.isEmpty(name)) {
            etName.error = "Name is required"; etName.requestFocus(); return
        }
        if (TextUtils.isEmpty(email)) {
            etEmail.error = "Email is required"; etEmail.requestFocus(); return
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.error = "Enter a valid email"; etEmail.requestFocus(); return
        }
        if (TextUtils.isEmpty(contact)) {
            etContact.error = "Contact number is required"; etContact.requestFocus(); return
        }
        if (TextUtils.isEmpty(password)) {
            etPassword.error = "Password is required"; etPassword.requestFocus(); return
        }
        if (password.length < 6) {
            etPassword.error = "Password must be at least 6 characters"
            etPassword.requestFocus(); return
        }
        if (password != confirmPassword) {
            etConfirmPassword.error = "Passwords do not match"
            etConfirmPassword.requestFocus(); return
        }

        val userType = if (adminCode == ADMIN_SECRET_CODE) "ADMIN" else "STUDENT"

        if (adminCode.isNotEmpty() && userType == "STUDENT") {
            etAdminCode.error = "Invalid admin code — registering as Student"
        }

        btnRegister.isEnabled = false

        lifecycleScope.launch {
            val user = repository.register(
                name     = name,
                email    = email,
                password = password,
                contact  = contact,
                userType = userType
            )

            if (user != null) {
                val roleMessage = if (userType == "ADMIN") "Admin account created!" else "Student account created!"
                Toast.makeText(
                    this@RegisterActivity,
                    "$roleMessage Welcome, ${user.name}",
                    Toast.LENGTH_LONG
                ).show()
                repository.seedDefaultDataIfEmpty()
                startActivity(Intent(this@RegisterActivity, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                })
                finishAffinity()
            } else {
                Toast.makeText(
                    this@RegisterActivity,
                    "Registration failed. Email may already be in use.",
                    Toast.LENGTH_LONG
                ).show()
                btnRegister.isEnabled = true
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }
}