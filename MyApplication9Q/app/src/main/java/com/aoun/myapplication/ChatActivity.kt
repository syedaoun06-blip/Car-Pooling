package com.aoun.myapplication

import android.os.Bundle
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import java.text.SimpleDateFormat
import java.util.*

class ChatActivity : AppCompatActivity() {

    private lateinit var chatAdapter: ChatAdapter
    private val messages = mutableListOf<ChatMessage>()
    private lateinit var riderName: String
    private lateinit var rideId: String
    private val currentUserId = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    private var recipientUserId = ""
    private var senderName = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_chat)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        riderName = intent.getStringExtra("RIDER_NAME") ?: "Driver"
        rideId = intent.getStringExtra("RIDE_ID") ?: "default_room"
        
        findViewById<TextView>(R.id.tvDriverName).text = riderName

        findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            finish()
        }

        FirebaseRepository.getRide(rideId) { ride ->
            if (ride != null) {
                if (currentUserId == ride.driverId) {
                    recipientUserId = ride.passengerId
                    senderName = ride.driverName
                } else {
                    recipientUserId = ride.driverId
                    senderName = ride.passengerName
                }
            }
        }

        val rvChat = findViewById<RecyclerView>(R.id.rvChat)
        chatAdapter = ChatAdapter(messages)
        rvChat.layoutManager = LinearLayoutManager(this)
        rvChat.adapter = chatAdapter

        val etMessage = findViewById<EditText>(R.id.etMessage)
        val btnSend = findViewById<ImageButton>(R.id.btnSend)

        btnSend.setOnClickListener {
            val text = etMessage.text.toString().trim()
            if (text.isNotEmpty()) {
                findViewById<TextView>(R.id.tvStatusCard).visibility = android.view.View.GONE
                val time = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
                val newMessage = ChatMessage(
                    message = text,
                    time = time,
                    isSentByMe = true,
                    senderId = currentUserId
                )
                
                FirebaseRepository.sendMessage(rideId, newMessage) { success ->
                    if (success) {
                        if (recipientUserId.isNotEmpty()) {
                            val notifName = if (senderName.isNotEmpty()) senderName else "Co-traveler"
                            val notif = AppNotification(
                                title = "New Message from $notifName",
                                body = text,
                                timestamp = System.currentTimeMillis(),
                                isRead = false
                            )
                            FirebaseRepository.sendNotification(recipientUserId, notif)
                        }
                    } else {
                        showStatus("Failed to send message", false)
                    }
                }
                etMessage.setText("")
            }
        }

        listenForMessages()
    }

    private fun showStatus(message: String, isSuccess: Boolean) {
        val tvStatusCard = findViewById<TextView>(R.id.tvStatusCard) ?: return
        tvStatusCard.text = if (isSuccess) "✅ $message" else "⚠️ $message"
        tvStatusCard.setTextColor(if (isSuccess) android.graphics.Color.parseColor("#2E7D32") else android.graphics.Color.parseColor("#C62828"))
        tvStatusCard.setBackgroundResource(if (isSuccess) R.drawable.status_success_bg else R.drawable.status_error_bg)
        tvStatusCard.visibility = android.view.View.VISIBLE
    }

    private fun listenForMessages() {
        FirebaseRepository.listenForMessages(rideId) { newMessages ->
            messages.clear()
            // Map messages to set isSentByMe based on currentUserId
            messages.addAll(newMessages.map { it.copy(isSentByMe = it.senderId == currentUserId) })
            chatAdapter.notifyDataSetChanged()
            if (messages.isNotEmpty()) {
                findViewById<RecyclerView>(R.id.rvChat).scrollToPosition(messages.size - 1)
            }
        }
    }
}