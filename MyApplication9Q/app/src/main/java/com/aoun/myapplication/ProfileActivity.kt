package com.aoun.myapplication

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth

class ProfileActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_profile)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            finish()
        }

        findViewById<View>(R.id.btnEditProfile).setOnClickListener {
            startActivity(Intent(this, EditProfileActivity::class.java))
        }

        findViewById<Button>(R.id.btnLogout).setOnClickListener {
            val dialogView = layoutInflater.inflate(R.layout.dialog_logout_confirm, null)
            val dialog = androidx.appcompat.app.AlertDialog.Builder(this)
                .setView(dialogView)
                .create()

            dialogView.findViewById<Button>(R.id.btnCancel).setOnClickListener {
                dialog.dismiss()
            }

            dialogView.findViewById<Button>(R.id.btnConfirmLogout).setOnClickListener {
                dialog.dismiss()
                FirebaseAuth.getInstance().signOut()
                val intent = Intent(this, LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            }

            dialog.show()
            dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        }

        updateUI()
        setupBottomNavigation()
    }

    override fun onResume() {
        super.onResume()
        UserRepository.fetchUserProfile { updateUI() }
    }

    private fun updateUI() {
        val user = UserRepository.currentUser
        val authUser = FirebaseAuth.getInstance().currentUser

        val name = user?.name ?: authUser?.displayName ?: authUser?.email?.substringBefore('@') ?: "User"
        val email = user?.email ?: authUser?.email ?: ""
        val bio = user?.bio ?: "Hello! I am using this Ride Sharing App."
        val rating = user?.rating ?: 5.0
        val rides = user?.rides ?: 0

        findViewById<TextView>(R.id.tvName).text = name
        findViewById<TextView>(R.id.tvEmail).text = email
        findViewById<TextView>(R.id.tvBio).text = bio
        findViewById<TextView>(R.id.tvRating).text = "★ $rating"
        findViewById<TextView>(R.id.tvRidesCount).text = rides.toString()

        val ivProfilePic = findViewById<ImageView>(R.id.ivProfilePic)
        val profilePic = user?.profilePic
        if (ivProfilePic != null) {
            if (!profilePic.isNullOrEmpty()) {
                try {
                    ivProfilePic.clearColorFilter()
                    val decodedString = android.util.Base64.decode(profilePic, android.util.Base64.DEFAULT)
                    com.bumptech.glide.Glide.with(this)
                        .load(decodedString)
                        .circleCrop()
                        .placeholder(R.drawable.ic_person)
                        .error(R.drawable.ic_person)
                        .into(ivProfilePic)
                } catch (e: Exception) {
                    ivProfilePic.setImageResource(R.drawable.ic_person)
                    ivProfilePic.setColorFilter(android.graphics.Color.WHITE)
                }
            } else {
                ivProfilePic.setImageResource(R.drawable.ic_person)
                ivProfilePic.setColorFilter(android.graphics.Color.WHITE)
            }
        }
    }

    private fun setupBottomNavigation() {
        findViewById<View>(R.id.navHome).setOnClickListener {
            val intent = Intent(this, HomeActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
            finish()
        }

        findViewById<View>(R.id.navMyRides).setOnClickListener {
            startActivity(Intent(this, MyRidesActivity::class.java))
            finish()
        }

        findViewById<View>(R.id.navPostRide).setOnClickListener {
            startActivity(Intent(this, PostRideActivity::class.java))
            finish()
        }

        findViewById<View>(R.id.navMessages).setOnClickListener {
            startActivity(Intent(this, MessagesListActivity::class.java))
            finish()
        }
    }
}