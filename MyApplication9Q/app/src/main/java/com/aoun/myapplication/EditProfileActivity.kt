package com.aoun.myapplication

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.bumptech.glide.Glide

class EditProfileActivity : AppCompatActivity() {
    private var selectedImageBase64: String = ""

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            processAndSetImage(it)
        }
    }

    private val requestPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) {
            pickImageLauncher.launch("image/*")
        } else {
            showStatus("Gallery permission is required to choose a profile picture.", false)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_edit_profile)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val etName = findViewById<EditText>(R.id.etName)
        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etBio = findViewById<EditText>(R.id.etBio)
        val btnSave = findViewById<Button>(R.id.btnSave)
        val btnBack = findViewById<ImageView>(R.id.btnBack)
        val ivProfilePic = findViewById<ImageView>(R.id.ivProfilePic)
        val btnChangePhoto = findViewById<ImageView>(R.id.btnChangePhoto)

        // Load current data
        val currentUser = UserRepository.currentUser
        val authUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
        if (currentUser != null) {
            etName.setText(currentUser.name)
            etEmail.setText(currentUser.email)
            etBio.setText(currentUser.bio)
            loadProfileImage(currentUser.profilePic, ivProfilePic)
            selectedImageBase64 = currentUser.profilePic
        } else if (authUser != null) {
            etName.setText(authUser.displayName ?: authUser.email?.substringBefore('@') ?: "")
            etEmail.setText(authUser.email ?: "")
            etBio.setText("Hello! I am using this Ride Sharing App.")
            ivProfilePic.setImageResource(R.drawable.ic_person)
            ivProfilePic.setColorFilter(Color.parseColor("#BDBDBD"))
            ivProfilePic.setPadding(16, 16, 16, 16)
        }

        btnBack.setOnClickListener {
            finish()
        }

        btnChangePhoto.setOnClickListener {
            val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.READ_MEDIA_IMAGES
            } else {
                Manifest.permission.READ_EXTERNAL_STORAGE
            }

            if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
                pickImageLauncher.launch("image/*")
            } else {
                requestPermissionLauncher.launch(permission)
            }
        }

        btnSave.setOnClickListener {
            val newName = etName.text.toString().trim()
            val newEmail = etEmail.text.toString().trim()
            val newBio = etBio.text.toString().trim()
            etName.error = null
            etEmail.error = null
            findViewById<TextView>(R.id.tvStatusCard).visibility = View.GONE

            if (newName.isEmpty()) {
                etName.error = "Name is required"
                etName.requestFocus()
                return@setOnClickListener
            }

            if (newEmail.isEmpty()) {
                etEmail.error = "Email is required"
                etEmail.requestFocus()
                return@setOnClickListener
            }

            // Disable button during update
            btnSave.isEnabled = false
            btnSave.text = "Saving..."

            val updatedUser = UserRepository.currentUser?.copy(
                name = newName,
                email = newEmail,
                bio = newBio,
                profilePic = selectedImageBase64
            ) ?: User(
                uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: "",
                name = newName,
                email = newEmail,
                bio = newBio,
                rating = 5.0,
                rides = 0,
                profilePic = selectedImageBase64
            )

            UserRepository.updateProfile(updatedUser) { success ->
                if (success) {
                    btnSave.text = "Saved"
                    showStatus("Profile updated successfully!", true)
                    Handler(Looper.getMainLooper()).postDelayed({
                        finish()
                    }, 2000)
                } else {
                    btnSave.isEnabled = true
                    btnSave.text = "Save Changes"
                    showStatus("Failed to update profile", false)
                }
            }
        }
    }

    private fun loadProfileImage(profilePic: String?, imageView: ImageView) {
        if (!profilePic.isNullOrEmpty()) {
            try {
                imageView.clearColorFilter()
                imageView.setPadding(0, 0, 0, 0)
                val decodedString = android.util.Base64.decode(profilePic, android.util.Base64.DEFAULT)
                Glide.with(this)
                    .load(decodedString)
                    .placeholder(R.drawable.ic_person)
                    .error(R.drawable.ic_person)
                    .into(imageView)
            } catch (e: Exception) {
                imageView.setImageResource(R.drawable.ic_person)
                imageView.setColorFilter(Color.parseColor("#BDBDBD"))
                imageView.setPadding(16, 16, 16, 16)
            }
        } else {
            imageView.setImageResource(R.drawable.ic_person)
            imageView.setColorFilter(Color.parseColor("#BDBDBD"))
            imageView.setPadding(16, 16, 16, 16)
        }
    }

    private fun processAndSetImage(uri: Uri) {
        try {
            val inputStream = contentResolver.openInputStream(uri)
            var bitmap = android.graphics.BitmapFactory.decodeStream(inputStream)
            inputStream?.close()

            if (bitmap != null) {
                val maxDimension = 250
                val width = bitmap.width
                val height = bitmap.height
                if (width > maxDimension || height > maxDimension) {
                    val ratio = width.toFloat() / height.toFloat()
                    val newWidth = if (ratio > 1) maxDimension else (maxDimension * ratio).toInt()
                    val newHeight = if (ratio > 1) (maxDimension / ratio).toInt() else maxDimension
                    bitmap = android.graphics.Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
                }

                val baos = java.io.ByteArrayOutputStream()
                bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 75, baos)
                val byteArray = baos.toByteArray()
                selectedImageBase64 = android.util.Base64.encodeToString(byteArray, android.util.Base64.DEFAULT)

                val ivProfilePic = findViewById<ImageView>(R.id.ivProfilePic)
                ivProfilePic.clearColorFilter()
                ivProfilePic.setPadding(0, 0, 0, 0)
                Glide.with(this)
                    .load(byteArray)
                    .placeholder(R.drawable.ic_person)
                    .into(ivProfilePic)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            showStatus("Failed to process selected image.", false)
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