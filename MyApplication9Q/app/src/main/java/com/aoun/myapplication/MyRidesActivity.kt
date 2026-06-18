package com.aoun.myapplication

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MyRidesActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_my_rides)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            finish()
        }
        
        findViewById<View>(R.id.navHome).setOnClickListener {
            val intent = Intent(this, HomeActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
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

        val rvRides = findViewById<RecyclerView>(R.id.rvRides)
        rvRides.layoutManager = LinearLayoutManager(this)

        val currentUserId = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: ""

        val tabBooked = findViewById<View>(R.id.tabBooked)
        val tabOffered = findViewById<View>(R.id.tabOffered)
        val tvTabBooked = findViewById<TextView>(R.id.tvTabBooked)
        val tvTabOffered = findViewById<TextView>(R.id.tvTabOffered)
        val indicatorBooked = findViewById<View>(R.id.indicatorBooked)
        val indicatorOffered = findViewById<View>(R.id.indicatorOffered)

        fun loadBookedRides() {
            FirebaseRepository.getBookedRides(currentUserId) { bookedRides ->
                val adapter = RideAdapter(bookedRides) { ride ->
                    val intent = Intent(this, RideDetailsActivity::class.java)
                    intent.putExtra("RIDE_ID", ride.id)
                    intent.putExtra("DRIVER_ID", ride.driverId)
                    intent.putExtra("PASSENGER_ID", ride.passengerId)
                    intent.putExtra("FROM", ride.from)
                    intent.putExtra("TO", ride.to)
                    intent.putExtra("DATE", ride.date)
                    intent.putExtra("TIME", ride.time)
                    intent.putExtra("SEATS", ride.seats)
                    intent.putExtra("STATUS", ride.status)
                    intent.putExtra("PRICE", ride.price)
                    startActivity(intent)
                }
                rvRides.adapter = adapter
            }
        }

        fun loadOfferedRides() {
            FirebaseRepository.getOfferedRides(currentUserId) { offeredRides ->
                val adapter = RideAdapter(offeredRides) { ride ->
                    val intent = Intent(this, RideDetailsActivity::class.java)
                    intent.putExtra("RIDE_ID", ride.id)
                    intent.putExtra("DRIVER_ID", ride.driverId)
                    intent.putExtra("PASSENGER_ID", ride.passengerId)
                    intent.putExtra("FROM", ride.from)
                    intent.putExtra("TO", ride.to)
                    intent.putExtra("DATE", ride.date)
                    intent.putExtra("TIME", ride.time)
                    intent.putExtra("SEATS", ride.seats)
                    intent.putExtra("STATUS", ride.status)
                    intent.putExtra("PRICE", ride.price)
                    startActivity(intent)
                }
                rvRides.adapter = adapter
            }
        }

        tabBooked.setOnClickListener {
            tvTabBooked.setTextColor(android.graphics.Color.WHITE)
            tvTabBooked.setTypeface(null, android.graphics.Typeface.BOLD)
            indicatorBooked.visibility = View.VISIBLE

            tvTabOffered.setTextColor(android.graphics.Color.parseColor("#B3FFFFFF"))
            tvTabOffered.setTypeface(null, android.graphics.Typeface.NORMAL)
            indicatorOffered.visibility = View.INVISIBLE

            loadBookedRides()
        }

        tabOffered.setOnClickListener {
            tvTabOffered.setTextColor(android.graphics.Color.WHITE)
            tvTabOffered.setTypeface(null, android.graphics.Typeface.BOLD)
            indicatorOffered.visibility = View.VISIBLE

            tvTabBooked.setTextColor(android.graphics.Color.parseColor("#B3FFFFFF"))
            tvTabBooked.setTypeface(null, android.graphics.Typeface.NORMAL)
            indicatorBooked.visibility = View.INVISIBLE

            loadOfferedRides()
        }

        loadBookedRides()
    }
}