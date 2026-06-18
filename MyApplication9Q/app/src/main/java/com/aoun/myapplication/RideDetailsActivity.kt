package com.aoun.myapplication

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.Date

class RideDetailsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_ride_details)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            finish()
        }

        val rideId = intent.getStringExtra("RIDE_ID") ?: ""
        val driverId = intent.getStringExtra("DRIVER_ID") ?: ""
        val passengerId = intent.getStringExtra("PASSENGER_ID") ?: ""
        val from = intent.getStringExtra("FROM")
        val to = intent.getStringExtra("TO")
        val date = intent.getStringExtra("DATE") ?: ""
        val time = intent.getStringExtra("TIME") ?: ""
        val seats = intent.getIntExtra("SEATS", 0)
        val status = intent.getStringExtra("STATUS") ?: "Available"
        val price = intent.getDoubleExtra("PRICE", 0.0)

        findViewById<TextView>(R.id.tvFrom).text = from
        findViewById<TextView>(R.id.tvTo).text = to
        findViewById<TextView>(R.id.tvDate).text = date
        findViewById<TextView>(R.id.tvTime).text = time
        findViewById<TextView>(R.id.tvSeats).text = "$seats Seats"

        val tvStatus = findViewById<TextView>(R.id.tvStatus)
        tvStatus.text = status

        // Style the status badge dynamically
        val (statusBg, statusText) = when (status) {
            "Confirmed" -> "#E8F5E9" to "#2E7D32" // Light Green / Dark Green
            "Available" -> "#FFF9C4" to "#FBC02D" // Light Yellow / Gold
            "Cancelled" -> "#FFEBEE" to "#C62828" // Light Red / Dark Red
            else -> "#E0E0E0" to "#616161"
        }
        tvStatus.setBackgroundColor(android.graphics.Color.parseColor(statusBg))
        tvStatus.setTextColor(android.graphics.Color.parseColor(statusText))

        val tvPrice = findViewById<TextView>(R.id.tvPrice)
        if (tvPrice != null) {
            tvPrice.text = "$$price"
        }

        val currentUserId = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: ""
        val btnCancel = findViewById<Button>(R.id.btnCancelRide)

        // Parse date/time to check if the ride is in the future
        val rideDateTime: Date? = try {
            val sdf12 = SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.getDefault())
            sdf12.parse("$date $time")
        } catch (e1: Exception) {
            try {
                val sdf24 = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                sdf24.parse("$date $time")
            } catch (e2: Exception) {
                null
            }
        }

        val isFuture = rideDateTime?.after(Date()) ?: true

        if (isFuture && status != "Cancelled" && btnCancel != null && rideId.isNotEmpty()) {
            val diffMs = if (rideDateTime != null) rideDateTime.time - System.currentTimeMillis() else Long.MAX_VALUE

            if (currentUserId == driverId) {
                btnCancel.text = "Cancel Offered Ride"
                btnCancel.visibility = View.VISIBLE
                btnCancel.setOnClickListener {
                    // Check Driver Cancellation Limit Policy
                    if (status == "Confirmed" && diffMs < 3600000) { // Under 1 Hour
                        Toast.makeText(this, "Cannot cancel a booked ride within 1 hour of departure. Please coordinate with your passenger.", Toast.LENGTH_LONG).show()
                    } else {
                        btnCancel.isEnabled = false
                        btnCancel.text = "Cancelling..."
                        FirebaseRepository.cancelRide(rideId) { success ->
                            if (success) {
                                if (status == "Confirmed" && passengerId.isNotEmpty()) {
                                    val notif = AppNotification(
                                        title = "Ride Cancelled by Driver",
                                        body = "The ride from $from to $to on $date has been cancelled by the driver.",
                                        timestamp = System.currentTimeMillis(),
                                        isRead = false
                                    )
                                    FirebaseRepository.sendNotification(passengerId, notif)
                                }
                                btnCancel.text = "Cancelled"
                                tvStatus.text = "Cancelled"
                                tvStatus.setBackgroundColor(android.graphics.Color.parseColor("#FFEBEE"))
                                tvStatus.setTextColor(android.graphics.Color.parseColor("#C62828"))
                                Toast.makeText(this, "Ride cancelled successfully!", Toast.LENGTH_SHORT).show()
                                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ finish() }, 1500)
                            } else {
                                btnCancel.isEnabled = true
                                btnCancel.text = "Cancel Offered Ride"
                                Toast.makeText(this, "Failed to cancel ride.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            } else if (currentUserId == passengerId && status == "Confirmed") {
                btnCancel.text = "Cancel Booking"
                btnCancel.visibility = View.VISIBLE
                btnCancel.setOnClickListener {
                    // Check Passenger Cancellation Limit Policy
                    if (diffMs < 3600000) { // Under 1 Hour
                        Toast.makeText(this, "Cannot cancel booking within 1 hour of departure. Please contact the driver.", Toast.LENGTH_LONG).show()
                    } else {
                        btnCancel.isEnabled = false
                        btnCancel.text = "Cancelling..."
                        FirebaseRepository.cancelBooking(rideId) { success ->
                            if (success) {
                                if (driverId.isNotEmpty()) {
                                    val notif = AppNotification(
                                        title = "Booking Cancelled",
                                        body = "A passenger has cancelled their booking for your ride from $from to $to on $date.",
                                        timestamp = System.currentTimeMillis(),
                                        isRead = false
                                    )
                                    FirebaseRepository.sendNotification(driverId, notif)
                                }
                                btnCancel.text = "Cancelled"
                                tvStatus.text = "Available"
                                tvStatus.setBackgroundColor(android.graphics.Color.parseColor("#FFF9C4"))
                                tvStatus.setTextColor(android.graphics.Color.parseColor("#FBC02D"))
                                Toast.makeText(this, "Booking cancelled successfully!", Toast.LENGTH_SHORT).show()
                                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ finish() }, 1500)
                            } else {
                                btnCancel.isEnabled = true
                                btnCancel.text = "Cancel Booking"
                                Toast.makeText(this, "Failed to cancel booking.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            }
        }
    }
}