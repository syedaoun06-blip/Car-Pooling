package com.aoun.myapplication

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.ListenerRegistration

class MessagesListActivity : AppCompatActivity() {
    private val chatList = mutableListOf<Chat>()
    private lateinit var adapter: ChatListAdapter
    private val currentUserId = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    private val listenerRegistrations = mutableListOf<ListenerRegistration>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_messages_list)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            finish()
        }

        val rvChats = findViewById<RecyclerView>(R.id.rvChats)
        rvChats.layoutManager = LinearLayoutManager(this)

        adapter = ChatListAdapter(chatList) { chat ->
            val intent = Intent(this, ChatActivity::class.java)
            intent.putExtra("RIDER_NAME", chat.driverName)
            intent.putExtra("RIDE_ID", chat.rideId)
            startActivity(intent)
        }
        rvChats.adapter = adapter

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

        findViewById<View>(R.id.navPostRide).setOnClickListener {
            startActivity(Intent(this, PostRideActivity::class.java))
            finish()
        }

        findViewById<View>(R.id.navProfile).setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
            finish()
        }

        loadActiveChats()
    }

    override fun onResume() {
        super.onResume()
        loadActiveChats()
    }

    override fun onDestroy() {
        super.onDestroy()
        for (registration in listenerRegistrations) {
            registration.remove()
        }
        listenerRegistrations.clear()
    }

    private fun loadActiveChats() {
        // Clear existing listeners
        for (reg in listenerRegistrations) {
            reg.remove()
        }
        listenerRegistrations.clear()
        chatList.clear()
        adapter.notifyDataSetChanged()

        if (currentUserId.isEmpty()) return

        FirebaseRepository.getActiveChats(currentUserId) { rides ->
            if (rides.isEmpty()) {
                return@getActiveChats
            }

            val tempChats = mutableMapOf<String, Chat>()
            for (ride in rides) {
                val isDriver = ride.driverId == currentUserId
                val companionName = if (isDriver) {
                    ride.passengerName.takeIf { it.isNotEmpty() } ?: "Passenger"
                } else {
                    ride.driverName.takeIf { it.isNotEmpty() } ?: "Driver"
                }
                val companionPhoto = if (isDriver) {
                    ride.passengerPhotoUrl
                } else {
                    ride.driverPhotoUrl ?: ""
                }

                // Create default chat item
                val chatItem = Chat(
                    driverName = companionName,
                    lastMessage = "No messages yet",
                    time = "",
                    profilePic = companionPhoto,
                    rideId = ride.id
                )
                tempChats[ride.id] = chatItem

                // Listen for the latest message in real-time
                val registration = FirebaseRepository.listenForLatestMessage(ride.id) { latestMsg ->
                    if (latestMsg != null) {
                        val updatedChat = chatItem.copy(
                            lastMessage = latestMsg.message,
                            time = latestMsg.time
                        )
                        tempChats[ride.id] = updatedChat
                    }
                    
                    // Update the adapter list
                    chatList.clear()
                    chatList.addAll(tempChats.values)
                    adapter.notifyDataSetChanged()
                }
                listenerRegistrations.add(registration)
            }

            // Initial populate
            chatList.clear()
            chatList.addAll(tempChats.values)
            adapter.notifyDataSetChanged()
        }
    }
}