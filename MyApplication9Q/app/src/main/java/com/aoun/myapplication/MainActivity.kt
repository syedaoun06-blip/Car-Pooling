package com.aoun.myapplication

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.viewpager2.widget.ViewPager2
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity() {

    private lateinit var viewPager: ViewPager2

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Auto-login session check
        if (FirebaseAuth.getInstance().currentUser != null) {
            startActivity(Intent(this, HomeActivity::class.java))
            finish()
            return
        }

        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        viewPager = findViewById(R.id.viewPager)

        val onboardingItems = listOf(
            OnboardingItem(
                R.drawable.ic_share_rides,
                "Share Rides",
                "Connect with travelers going your way and share the journey together.",
                "Next"
            ),
            OnboardingItem(
                R.drawable.ic_save_fuel,
                "Save Fuel Cost",
                "Split the cost of travel and save money on every trip you take.",
                "Next"
            ),
            OnboardingItem(
                R.drawable.ic_safe_verified,
                "Safe & Verified",
                "All users are verified with ratings and reviews for your peace of mind.",
                "Get Started"
            )
        )

        val adapter = OnboardingAdapter(
            onboardingItems,
            onSkipClick = {
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            },
            onNextClick = { position ->
                if (position < onboardingItems.size - 1) {
                    viewPager.setCurrentItem(position + 1, true)
                } else {
                    // Open Login Activity
                    startActivity(Intent(this, LoginActivity::class.java))
                    finish() // Optional: onboarding khatam hone par wapas na aa sake
                }
            }
        )

        viewPager.adapter = adapter
    }
}