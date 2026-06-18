package com.aoun.myapplication

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.ImageView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.location.Geocoder
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.activity.result.contract.ActivityResultContracts
import java.util.Calendar
import java.util.Locale

class HomeActivity : AppCompatActivity() {
    private var fromLat = 0.0
    private var fromLng = 0.0
    private var toLat = 0.0
    private var toLng = 0.0

    private var selectedFromText = ""
    private var selectedToText = ""

    private var notificationsListener: com.google.firebase.firestore.ListenerRegistration? = null

    private val requestLocationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
            fetchCurrentLocation()
        } else {
            findViewById<TextView>(R.id.tvLocation).text = "Location Denied"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_home)
        
        // Check if user is logged in
        if (FirebaseAuth.getInstance().currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        val currentUserId = FirebaseAuth.getInstance().currentUser?.uid ?: ""
        if (currentUserId.isNotEmpty()) {
            notificationsListener = FirebaseRepository.listenForNotifications(applicationContext, currentUserId)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
                }
            }
        }

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val etFrom = findViewById<AutoCompleteTextView>(R.id.etFrom)
        val etTo = findViewById<AutoCompleteTextView>(R.id.etTo)
        val etDate = findViewById<EditText>(R.id.etDate)
        val btnSearch = findViewById<Button>(R.id.btnSearch)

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

        etDate.setOnClickListener {
            val c = Calendar.getInstance()
            val dialog = DatePickerDialog(this, { _, year, month, day ->
                etDate.setText(String.format(Locale.getDefault(), "%02d/%02d/%04d", day, month + 1, year))
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH))
            dialog.datePicker.minDate = System.currentTimeMillis() - 1000
            dialog.show()
        }

        btnSearch.setOnClickListener {
            val from = etFrom.text.toString().trim()
            val to = etTo.text.toString().trim()

            etFrom.error = null
            etTo.error = null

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

            if (from != selectedFromText) {
                fromLat = 0.0
                fromLng = 0.0
            }
            if (to != selectedToText) {
                toLat = 0.0
                toLng = 0.0
            }

            btnSearch.isEnabled = false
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
                    btnSearch.isEnabled = true
                    val intent = Intent(this, AvailableRidesActivity::class.java)
                    intent.putExtra("FROM", from)
                    intent.putExtra("TO", to)
                    intent.putExtra("DATE", etDate.text.toString().trim())
                    intent.putExtra("FROM_LAT", resolvedFromLat)
                    intent.putExtra("FROM_LNG", resolvedFromLng)
                    intent.putExtra("TO_LAT", resolvedToLat)
                    intent.putExtra("TO_LNG", resolvedToLng)
                    startActivity(intent)
                }
            }.start()
        }

        findViewById<View>(R.id.btnMyRides).setOnClickListener {
            startActivity(Intent(this, MyRidesActivity::class.java))
        }
        findViewById<View>(R.id.navMyRides).setOnClickListener {
            startActivity(Intent(this, MyRidesActivity::class.java))
        }
        
        findViewById<View>(R.id.btnOfferRide).setOnClickListener {
            startActivity(Intent(this, PostRideActivity::class.java))
        }
        findViewById<View>(R.id.navPostRide).setOnClickListener {
            startActivity(Intent(this, PostRideActivity::class.java))
        }

        findViewById<View>(R.id.navMessages).setOnClickListener {
            startActivity(Intent(this, MessagesListActivity::class.java))
        }

        findViewById<View>(R.id.navProfile).setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }
        
        findViewById<View>(R.id.profileCard).setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }

        checkLocationPermissionAndFetch(true)
    }

    override fun onResume() {
        super.onResume()
        
        // Clear destination text and reset coordinates
        findViewById<AutoCompleteTextView>(R.id.etTo)?.apply {
            setText("")
            error = null
        }
        toLat = 0.0
        toLng = 0.0
        selectedToText = ""

        // Clear pickup text and reset coordinates (so current location logic can re-fill if needed)
        findViewById<AutoCompleteTextView>(R.id.etFrom)?.apply {
            setText("")
            error = null
        }
        fromLat = 0.0
        fromLng = 0.0
        selectedFromText = ""

        updateHeader()
        loadRecentActivities()
        checkLocationPermissionAndFetch(false)
    }

    private fun updateHeader() {
        val tvUserName = findViewById<TextView>(R.id.tvUserName)
        if (tvUserName != null) {
            val cachedName = FirebaseAuth.getInstance().currentUser?.displayName
                ?: FirebaseAuth.getInstance().currentUser?.email?.substringBefore('@')
                ?: "User"
            tvUserName.text = cachedName
        }

        UserRepository.fetchUserProfile { user ->
            val name = user?.name
                ?: FirebaseAuth.getInstance().currentUser?.displayName
                ?: FirebaseAuth.getInstance().currentUser?.email?.substringBefore('@')
                ?: "User"
            if (tvUserName != null) {
                tvUserName.text = name
            }

            val ivProfilePic = findViewById<ImageView>(R.id.ivProfilePic)
            val profilePic = user?.profilePic
            if (ivProfilePic != null) {
                if (!profilePic.isNullOrEmpty()) {
                    try {
                        ivProfilePic.clearColorFilter()
                        ivProfilePic.setPadding(0, 0, 0, 0)
                        val decodedString = android.util.Base64.decode(profilePic, android.util.Base64.DEFAULT)
                        com.bumptech.glide.Glide.with(this)
                            .load(decodedString)
                            .circleCrop()
                            .placeholder(R.drawable.ic_person)
                            .error(R.drawable.ic_person)
                            .into(ivProfilePic)
                    } catch (e: Exception) {
                        ivProfilePic.setImageResource(R.drawable.ic_person)
                        ivProfilePic.setPadding(8, 8, 8, 8)
                    }
                } else {
                    ivProfilePic.setImageResource(R.drawable.ic_person)
                    ivProfilePic.setPadding(8, 8, 8, 8)
                }
            }
        }
    }

    private fun loadRecentActivities() {
        val currentUserId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val rvRecentActivities = findViewById<RecyclerView>(R.id.rvRecentActivities)
        val tvNoActivities = findViewById<TextView>(R.id.tvNoActivities)
        
        rvRecentActivities.layoutManager = LinearLayoutManager(this)

        FirebaseRepository.getBookedRides(currentUserId) { bookedRides ->
            FirebaseRepository.getOfferedRides(currentUserId) { offeredRides ->
                val allRides = (bookedRides + offeredRides).sortedByDescending { it.date }
                val recentRides = allRides.take(3)

                if (recentRides.isEmpty()) {
                    tvNoActivities.visibility = View.VISIBLE
                    rvRecentActivities.visibility = View.GONE
                } else {
                    tvNoActivities.visibility = View.GONE
                    rvRecentActivities.visibility = View.VISIBLE
                    
                    val adapter = RideAdapter(recentRides) { ride ->
                        val intent = Intent(this, RideDetailsActivity::class.java)
                        intent.putExtra("FROM", ride.from)
                        intent.putExtra("TO", ride.to)
                        intent.putExtra("DATE", ride.date)
                        intent.putExtra("TIME", ride.time)
                        intent.putExtra("SEATS", ride.seats)
                        intent.putExtra("STATUS", ride.status)
                        intent.putExtra("PRICE", ride.price)
                        startActivity(intent)
                    }
                    rvRecentActivities.adapter = adapter
                }
            }
        }
    }

    private fun checkLocationPermissionAndFetch(requestIfMissing: Boolean) {
        val permissions = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        val hasFine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        
        if (hasFine || hasCoarse) {
            fetchCurrentLocation()
        } else {
            if (requestIfMissing) {
                requestLocationPermissionLauncher.launch(permissions)
            } else {
                findViewById<TextView>(R.id.tvLocation).text = "Location Denied"
            }
        }
    }

    private fun fetchCurrentLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return
        }

        try {
            val locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val providers = locationManager.getProviders(true)
            var bestLocation: Location? = null
            
            for (provider in providers) {
                try {
                    val l = locationManager.getLastKnownLocation(provider) ?: continue
                    if (bestLocation == null || l.accuracy < bestLocation.accuracy) {
                        bestLocation = l
                    }
                } catch (e: SecurityException) {
                    // Ignore security exception for restricted providers
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            bestLocation?.let { updateLocationText(it) }

            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    updateLocationText(location)
                    try {
                        locationManager.removeUpdates(this)
                    } catch (e: SecurityException) {
                        e.printStackTrace()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                override fun onProviderEnabled(provider: String) {}
                override fun onProviderDisabled(provider: String) {}
            }

            // Register updates on both Network and GPS providers if enabled
            try {
                if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                    locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0L, 0f, listener)
                }
            } catch (e: SecurityException) {
                // Ignore if coarse permission does not allow network provider
            } catch (e: Exception) {
                e.printStackTrace()
            }

            try {
                if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0L, 0f, listener)
                }
            } catch (e: SecurityException) {
                // Ignore if coarse permission does not allow GPS provider
            } catch (e: Exception) {
                e.printStackTrace()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun fallbackReverseGeocode(location: Location) {
        Thread {
            val city = PlaceAutocompleteHelper.reverseGeocode(location.latitude, location.longitude)
            runOnUiThread {
                val displayText = city ?: String.format(Locale.US, "%.4f, %.4f", location.latitude, location.longitude)
                findViewById<TextView>(R.id.tvLocation).text = displayText
                val etFrom = findViewById<AutoCompleteTextView>(R.id.etFrom)
                if (etFrom != null && etFrom.text.isEmpty()) {
                    etFrom.setText(displayText)
                    fromLat = location.latitude
                    fromLng = location.longitude
                    selectedFromText = displayText
                }
            }
        }.start()
    }

    private fun updateLocationText(location: Location) {
        try {
            val geocoder = Geocoder(this, Locale.getDefault())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                geocoder.getFromLocation(location.latitude, location.longitude, 1) { addresses ->
                    if (addresses.isNotEmpty()) {
                        val city = addresses[0].locality ?: addresses[0].subAdminArea ?: addresses[0].adminArea ?: "Unknown"
                        runOnUiThread {
                            findViewById<TextView>(R.id.tvLocation).text = city
                            val etFrom = findViewById<AutoCompleteTextView>(R.id.etFrom)
                            if (etFrom != null && etFrom.text.isEmpty()) {
                                etFrom.setText(city)
                                fromLat = location.latitude
                                fromLng = location.longitude
                                selectedFromText = city
                            }
                        }
                    } else {
                        fallbackReverseGeocode(location)
                    }
                }
            } else {
                val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
                if (!addresses.isNullOrEmpty()) {
                    val city = addresses[0].locality ?: addresses[0].subAdminArea ?: addresses[0].adminArea ?: "Unknown"
                    findViewById<TextView>(R.id.tvLocation).text = city
                    val etFrom = findViewById<AutoCompleteTextView>(R.id.etFrom)
                    if (etFrom != null && etFrom.text.isEmpty()) {
                        etFrom.setText(city)
                        fromLat = location.latitude
                        fromLng = location.longitude
                        selectedFromText = city
                    }
                } else {
                    fallbackReverseGeocode(location)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            fallbackReverseGeocode(location)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        notificationsListener?.remove()
    }
}