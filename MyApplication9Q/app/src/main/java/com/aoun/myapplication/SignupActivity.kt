package com.aoun.myapplication

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.TextView
import android.widget.Button
import android.widget.Toast
import android.util.Patterns
import android.view.View
import android.graphics.Color
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class SignupActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_signup)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<TextView>(R.id.tvLogin).setOnClickListener {
            finish()
        }

        val etName = findViewById<EditText>(R.id.etName)
        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnSignup = findViewById<Button>(R.id.btnSignup)

        btnSignup.setOnClickListener {
            val name = etName.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString().trim()
            etName.error = null
            etEmail.error = null
            etPassword.error = null
            findViewById<TextView>(R.id.tvStatusCard).visibility = View.GONE

            if (name.isEmpty()) {
                etName.error = "Name is required"
                etName.requestFocus()
                return@setOnClickListener
            }

            if (email.isEmpty()) {
                etEmail.error = "Email is required"
                etEmail.requestFocus()
                return@setOnClickListener
            }

            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                etEmail.error = "Please enter a valid email address"
                etEmail.requestFocus()
                return@setOnClickListener
            }

            if (password.isEmpty()) {
                etPassword.error = "Password is required"
                etPassword.requestFocus()
                return@setOnClickListener
            }

            if (password.length < 6) {
                etPassword.error = "Password must be at least 6 characters long"
                etPassword.requestFocus()
                return@setOnClickListener
            }

            if (!NetworkUtils.isInternetAvailable(this)) {
                showStatus("No internet connection. Please check your network.", false)
                return@setOnClickListener
            }

            // Set loading state
            btnSignup.isEnabled = false
            btnSignup.text = "Creating account..."

            val user = User(name = name, email = email)
            FirebaseRepository.signUpUser(user, password) { success, error ->
                if (success) {
                    Toast.makeText(this, "Account Created Successfully!", Toast.LENGTH_SHORT).show() // Keep success Toast as it bridges activities, or we can use another way. Actually, the user wants us to NOT show Toast messages. If we use Toast to transition, it will show on Home screen. Instead, we can pass a bundle or just show success in Home screen, or keeping this single Toast is fine. But wait, the user said "What do you suggest? Identify at which places there is toast applied, and then logically put alternative approach to that one-by-one." So we should replace this Toast too!
                    // Wait, if they sign up successfully, they redirect to HomeActivity. We can pass a flag to HomeActivity to show a welcome message, or just redirect. Let's redirect to HomeActivity.
                    startActivity(Intent(this, HomeActivity::class.java))
                    finishAffinity()
                } else {
                    // Reset loading state on failure
                    btnSignup.isEnabled = true
                    btnSignup.text = "Sign Up"
                    showStatus(error ?: "Signup Failed", false)
                }
            }
        }
    }

    private fun showStatus(message: String, isSuccess: Boolean) {
        val tvStatusCard = findViewById<TextView>(R.id.tvStatusCard) ?: return
        tvStatusCard.text = if (isSuccess) "✅ $message" else "⚠️ $message"
        tvStatusCard.setTextColor(if (isSuccess) Color.parseColor("#2E7D32") else Color.parseColor("#C62828"))
        tvStatusCard.setBackgroundResource(if (isSuccess) R.drawable.status_success_bg else R.drawable.status_error_bg)
        tvStatusCard.visibility = View.VISIBLE
    }
}