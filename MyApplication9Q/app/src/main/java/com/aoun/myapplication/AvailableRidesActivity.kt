package com.aoun.myapplication

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class AvailableRidesActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_available_rides)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            finish()
        }

        val fromSearch = (intent.getStringExtra("FROM") ?: "").trim()
        val toSearch = (intent.getStringExtra("TO") ?: "").trim()
        val dateSearch = (intent.getStringExtra("DATE") ?: "").trim()
        val fromLatSearch = intent.getDoubleExtra("FROM_LAT", 0.0)
        val fromLngSearch = intent.getDoubleExtra("FROM_LNG", 0.0)
        val toLatSearch = intent.getDoubleExtra("TO_LAT", 0.0)
        val toLngSearch = intent.getDoubleExtra("TO_LNG", 0.0)

        val searchSummary = if (fromSearch.isNotEmpty() && toSearch.isNotEmpty()) "$fromSearch -> $toSearch" else "All Available Rides"
        findViewById<TextView>(R.id.tvSubtitle).text = if (dateSearch.isNotEmpty()) "$searchSummary\n$dateSearch" else searchSummary

        val rvRides = findViewById<RecyclerView>(R.id.rvAvailableRides)
        rvRides.layoutManager = LinearLayoutManager(this)

        FirebaseRepository.getRides { allRides ->
            val filteredRides = allRides.filter { ride ->
                val matchesFrom = if (fromSearch.isEmpty()) {
                    true
                } else {
                    if (fromLatSearch != 0.0 && fromLngSearch != 0.0 && ride.fromLat != 0.0 && ride.fromLng != 0.0) {
                        isWithinDistance(fromLatSearch, fromLngSearch, ride.fromLat, ride.fromLng, 5000f)
                    } else {
                        ride.from.contains(fromSearch, ignoreCase = true)
                    }
                }

                val matchesTo = if (toSearch.isEmpty()) {
                    true
                } else {
                    if (toLatSearch != 0.0 && toLngSearch != 0.0 && ride.toLat != 0.0 && ride.toLng != 0.0) {
                        isWithinDistance(toLatSearch, toLngSearch, ride.toLat, ride.toLng, 5000f)
                    } else {
                        ride.to.contains(toSearch, ignoreCase = true)
                    }
                }

                val matchesDate = dateSearch.isEmpty() || ride.date == dateSearch
                val hasSeats = ride.seats > 0
                
                val isFuture = try {
                    val sdf12 = java.text.SimpleDateFormat("dd/MM/yyyy hh:mm a", java.util.Locale.getDefault())
                    val rideDateTime = sdf12.parse("${ride.date} ${ride.time}")
                    rideDateTime?.after(java.util.Date()) ?: true
                } catch (e1: Exception) {
                    try {
                        val sdf24 = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault())
                        val rideDateTime = sdf24.parse("${ride.date} ${ride.time}")
                        rideDateTime?.after(java.util.Date()) ?: true
                    } catch (e2: Exception) {
                        true
                    }
                }

                matchesFrom && matchesTo && matchesDate && hasSeats && isFuture
            }

            findViewById<TextView>(R.id.tvResultCount).text = "${filteredRides.size} Rides found"

            val adapter = AvailableRidesAdapter(filteredRides) { ride ->
                findViewById<TextView>(R.id.tvStatusCard).visibility = View.GONE
                val currentUserId = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: ""
                
                UserRepository.fetchUserProfile { profile ->
                    val passengerName = profile?.name ?: "Anonymous"
                    val passengerPhotoUrl = profile?.profilePic ?: ""
                    FirebaseRepository.bookRide(ride.id, currentUserId, passengerName, passengerPhotoUrl) { success ->
                        if (success) {
                            val notif = AppNotification(
                                title = "New Ride Booking",
                                body = "$passengerName booked a seat on your ride from ${ride.from} to ${ride.to}.",
                                timestamp = System.currentTimeMillis(),
                                isRead = false
                            )
                            FirebaseRepository.sendNotification(ride.driverId, notif)

                            showStatus("Ride with ${ride.driverName} booked successfully!", true)
                            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                                startActivity(Intent(this, MyRidesActivity::class.java))
                                finish()
                            }, 2000)
                        } else {
                            showStatus("Booking failed", false)
                        }
                    }
                }
            }
            rvRides.adapter = adapter
        }

        // Bottom Navigation Logic
        findViewById<View>(R.id.navHome).setOnClickListener {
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

    private fun isWithinDistance(lat1: Double, lng1: Double, lat2: Double, lng2: Double, maxDistanceMeters: Float): Boolean {
        val results = FloatArray(1)
        return try {
            android.location.Location.distanceBetween(lat1, lng1, lat2, lng2, results)
            results[0] <= maxDistanceMeters
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}