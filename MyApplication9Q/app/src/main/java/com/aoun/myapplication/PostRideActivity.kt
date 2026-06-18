package com.aoun.myapplication

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

class PostRideActivity : AppCompatActivity() {
    private var fromLat = 0.0
    private var fromLng = 0.0
    private var toLat = 0.0
    private var toLng = 0.0

    private var selectedFromText = ""
    private var selectedToText = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_post_ride)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            finish()
        }

        val etFrom = findViewById<AutoCompleteTextView>(R.id.etFrom)
        val etTo = findViewById<AutoCompleteTextView>(R.id.etTo)
        val etDate = findViewById<EditText>(R.id.etDate)
        val etTime = findViewById<EditText>(R.id.etTime)
        val etPrice = findViewById<EditText>(R.id.etPrice)
        val spinnerSeats = findViewById<Spinner>(R.id.spinnerSeats)
        val btnPost = findViewById<Button>(R.id.btnPost)

        PlaceAutocompleteHelper.setupAutocomplete(this, etFrom) { suggestion ->
            fromLat = suggestion.lat
            fromLng = suggestion.lng
            selectedFromText = suggestion.name
        }

        PlaceAutocompleteHelper.setupAutocomplete(this, etTo) { suggestion ->
            toLat = suggestion.lat
            toLng = suggestion.lng
            selectedToText = suggestion.name
        }

        // Setup Date Picker
        etDate.setOnClickListener {
            val c = Calendar.getInstance()
            val dialog = DatePickerDialog(this, { _, year, month, day ->
                etDate.setText(String.format(Locale.getDefault(), "%02d/%02d/%04d", day, month + 1, year))
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH))
            dialog.datePicker.minDate = System.currentTimeMillis() - 1000
            dialog.show()
        }

        // Setup Time Picker
        etTime.setOnClickListener {
            val c = Calendar.getInstance()
            TimePickerDialog(this, { _, hour, minute ->
                val timeCalendar = Calendar.getInstance()
                timeCalendar.set(Calendar.HOUR_OF_DAY, hour)
                timeCalendar.set(Calendar.MINUTE, minute)
                val sdf = java.text.SimpleDateFormat("hh:mm a", Locale.getDefault())
                etTime.setText(sdf.format(timeCalendar.time))
            }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), false).show()
        }

        // Setup Seats Spinner
        val seatsOptions = arrayOf("1 Seat", "2 Seats", "3 Seats", "4 Seats", "5 Seats")
        val spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, seatsOptions)
        spinnerSeats.adapter = spinnerAdapter

        btnPost.setOnClickListener {
            val from = etFrom.text.toString().trim()
            val to = etTo.text.toString().trim()
            val date = etDate.text.toString().trim()
            val time = etTime.text.toString().trim()
            val priceStr = etPrice.text.toString().trim()
            val seats = spinnerSeats.selectedItemPosition + 1
            
            etFrom.error = null
            etTo.error = null
            etDate.error = null
            etTime.error = null
            etPrice.error = null
            findViewById<TextView>(R.id.tvStatusCard).visibility = View.GONE

            if (from.isEmpty()) {
                etFrom.error = "Pickup location is required"
                etFrom.requestFocus()
                return@setOnClickListener
            }

            if (to.isEmpty()) {
                etTo.error = "Destination is required"
                etTo.requestFocus()
                return@setOnClickListener
            }

            if (date.isEmpty()) {
                etDate.error = "Date is required"
                etDate.requestFocus()
                return@setOnClickListener
            }

            if (time.isEmpty()) {
                etTime.error = "Departure time is required"
                etTime.requestFocus()
                return@setOnClickListener
            }

            if (priceStr.isEmpty()) {
                etPrice.error = "Price is required"
                etPrice.requestFocus()
                return@setOnClickListener
            }

            val price = priceStr.toDoubleOrNull()
            if (price == null || price <= 0) {
                etPrice.error = "Please enter a valid price"
                etPrice.requestFocus()
                return@setOnClickListener
            }

            val rideDateTime = try {
                val sdf12 = java.text.SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.getDefault())
                sdf12.parse("$date $time")
            } catch (e1: Exception) {
                try {
                    val sdf24 = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                    sdf24.parse("$date $time")
                } catch (e2: Exception) {
                    null
                }
            }
            if (rideDateTime != null && rideDateTime.before(java.util.Date())) {
                showStatus("Cannot offer a ride in the past. Please select a future date and time.", false)
                return@setOnClickListener
            }

            if (from != selectedFromText) {
                fromLat = 0.0
                fromLng = 0.0
            }
            if (to != selectedToText) {
                toLat = 0.0
                toLng = 0.0
            }

            // Set loading state
            btnPost.isEnabled = false
            btnPost.text = "Posting ride..."

            UserRepository.fetchUserProfile { profile ->
                Thread {
                    var resolvedFromLat = fromLat
                    var resolvedFromLng = fromLng
                    var resolvedToLat = toLat
                    var resolvedToLng = toLng

                    if (resolvedFromLat == 0.0 && resolvedFromLng == 0.0) {
                        val coords = PlaceAutocompleteHelper.getCoordinatesFromAddress(this, from)
                        if (coords != null) {
                            resolvedFromLat = coords.lat
                            resolvedFromLng = coords.lng
                        }
                    }
                    if (resolvedToLat == 0.0 && resolvedToLng == 0.0) {
                        val coords = PlaceAutocompleteHelper.getCoordinatesFromAddress(this, to)
                        if (coords != null) {
                            resolvedToLat = coords.lat
                            resolvedToLng = coords.lng
                        }
                    }

                    runOnUiThread {
                        val currentUserId = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: ""
                        val newRide = Ride(
                            id = UUID.randomUUID().toString(),
                            driverId = currentUserId,
                            driverName = profile?.name ?: "Anonymous",
                            driverRating = profile?.rating ?: 5.0,
                            totalRides = profile?.rides ?: 0,
                            driverPhotoUrl = profile?.profilePic,
                            from = from,
                            to = to,
                        date = date,
                        time = time,
                        seats = seats,
                        price = price,
                        status = "Available",
                        fromLat = resolvedFromLat,
                        fromLng = resolvedFromLng,
                        toLat = resolvedToLat,
                        toLng = resolvedToLng
                    )
            
                    FirebaseRepository.postRide(newRide) { success, errorMessage ->
                        if (success) {
                            btnPost.text = "Posted"
                            showStatus("Ride Posted Successfully!", true)
                            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                                val intent = Intent(this, MyRidesActivity::class.java)
                                startActivity(intent)
                                finish()
                            }, 2000)
                        } else {
                            btnPost.isEnabled = true
                            btnPost.text = "Post Ride"
                            showStatus("Failed to post ride: ${errorMessage ?: "Unknown error"}", false)
                        }
                    }
                }
            }.start()
        }
    }

        // Bottom Navigation Logic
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

        findViewById<View>(R.id.navMessages).setOnClickListener {
            startActivity(Intent(this, MessagesListActivity::class.java))
            finish()
        }

        findViewById<View>(R.id.navProfile).setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
            finish()
        }
    }

    private fun showStatus(message: String, isSuccess: Boolean) {
        val tvStatusCard = findViewById<TextView>(R.id.tvStatusCard) ?: return
        tvStatusCard.text = if (isSuccess) "✅ $message" else "⚠️ $message"
        tvStatusCard.setTextColor(if (isSuccess) android.graphics.Color.parseColor("#2E7D32") else android.graphics.Color.parseColor("#C62828"))
        tvStatusCard.setBackgroundResource(if (isSuccess) R.drawable.status_success_bg else R.drawable.status_error_bg)
        tvStatusCard.visibility = View.VISIBLE
    }
}