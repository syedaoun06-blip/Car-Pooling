package com.aoun.myapplication

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.util.Patterns
import android.view.View
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth

class ForgotPasswordActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_forgot_password)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val etEmail = findViewById<EditText>(R.id.etEmail)
        val btnSend = findViewById<Button>(R.id.btnSend)

        btnSend.setOnClickListener {
            val email = etEmail.text.toString().trim()
            etEmail.error = null
            findViewById<TextView>(R.id.tvStatusCard).visibility = View.GONE
            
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

            if (!NetworkUtils.isInternetAvailable(this)) {
                showStatus("No internet connection. Please check your network.", false)
                return@setOnClickListener
            }

            // Set loading state
            btnSend.isEnabled = false
            btnSend.text = "Sending reset email..."

            FirebaseAuth.getInstance().sendPasswordResetEmail(email)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        btnSend.text = "Email Sent"
                        showStatus("Password reset email sent to $email. Please check your inbox.", true)
                        
                        // Delayed finish to allow user to read the message
                        Handler(Looper.getMainLooper()).postDelayed({
                            finish()
                        }, 3000)
                    } else {
                        // Reset loading state on failure
                        btnSend.isEnabled = true
                        btnSend.text = "Send"
                        showStatus("Failed to send reset email: ${task.exception?.message}", false)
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