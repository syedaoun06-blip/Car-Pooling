package com.aoun.myapplication

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

object FirebaseRepository {
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    // --- Authentication ---
    fun signUpUser(user: User, password: String, onComplete: (Boolean, String?) -> Unit) {
        auth.createUserWithEmailAndPassword(user.email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val uid = auth.currentUser?.uid ?: ""
                    val userWithUid = user.copy(uid = uid)
                    db.collection("users").document(uid).set(userWithUid)
                        .addOnSuccessListener { onComplete(true, null) }
                        .addOnFailureListener { onComplete(false, it.message) }
                } else {
                    onComplete(false, task.exception?.message)
                }
            }
    }

    fun loginUser(email: String, password: String, onComplete: (Boolean, String?) -> Unit) {
        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onComplete(true, null)
                } else {
                    onComplete(false, task.exception?.message)
                }
            }
    }

    // --- Rides ---
    fun getRides(onResult: (List<Ride>) -> Unit) {
        db.collection("rides")
            .get()
            .addOnSuccessListener { result ->
                val rides = result.mapNotNull { it.toObject(Ride::class.java).copy(id = it.id) }
                onResult(rides)
            }
            .addOnFailureListener { onResult(emptyList()) }
    }

    fun postRide(ride: Ride, onComplete: (Boolean, String?) -> Unit) {
        db.collection("rides")
            .add(ride)
            .addOnSuccessListener { onComplete(true, null) }
            .addOnFailureListener { exception ->
                android.util.Log.e("FirebaseRepository", "Post ride failed", exception)
                onComplete(false, exception.message)
            }
    }

    fun bookRide(
        rideId: String,
        passengerId: String,
        passengerName: String,
        passengerPhotoUrl: String,
        onComplete: (Boolean) -> Unit
    ) {
        db.collection("rides").document(rideId)
            .update(
                "status", "Confirmed",
                "passengerId", passengerId,
                "passengerName", passengerName,
                "passengerPhotoUrl", passengerPhotoUrl
            )
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener { onComplete(false) }
    }

    fun getActiveChats(userId: String, onResult: (List<Ride>) -> Unit) {
        db.collection("rides")
            .whereEqualTo("status", "Confirmed")
            .whereEqualTo("driverId", userId)
            .get()
            .addOnSuccessListener { driverResult ->
                val driverRides = driverResult.mapNotNull { it.toObject(Ride::class.java).copy(id = it.id) }
                db.collection("rides")
                    .whereEqualTo("status", "Confirmed")
                    .whereEqualTo("passengerId", userId)
                    .get()
                    .addOnSuccessListener { passengerResult ->
                        val passengerRides = passengerResult.mapNotNull { it.toObject(Ride::class.java).copy(id = it.id) }
                        val combined = (driverRides + passengerRides).distinctBy { it.id }
                        onResult(combined)
                    }
                    .addOnFailureListener { onResult(driverRides) }
            }
            .addOnFailureListener {
                db.collection("rides")
                    .whereEqualTo("status", "Confirmed")
                    .whereEqualTo("passengerId", userId)
                    .get()
                    .addOnSuccessListener { passengerResult ->
                        val passengerRides = passengerResult.mapNotNull { it.toObject(Ride::class.java).copy(id = it.id) }
                        onResult(passengerRides)
                    }
                    .addOnFailureListener { onResult(emptyList()) }
            }
    }

    fun listenForLatestMessage(rideId: String, onResult: (ChatMessage?) -> Unit): com.google.firebase.firestore.ListenerRegistration {
        return db.collection("rides").document(rideId).collection("messages")
            .orderBy("time", Query.Direction.DESCENDING)
            .limit(1)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val message = snapshot?.documents?.firstOrNull()?.toObject(ChatMessage::class.java)
                onResult(message)
            }
    }

    fun getBookedRides(passengerId: String, onResult: (List<Ride>) -> Unit) {
        db.collection("rides")
            .whereEqualTo("status", "Confirmed")
            .whereEqualTo("passengerId", passengerId)
            .get()
            .addOnSuccessListener { result ->
                val rides = result.mapNotNull { it.toObject(Ride::class.java).copy(id = it.id) }
                onResult(rides)
            }
            .addOnFailureListener { onResult(emptyList()) }
    }

    fun getOfferedRides(driverId: String, onResult: (List<Ride>) -> Unit) {
        db.collection("rides")
            .whereEqualTo("driverId", driverId)
            .get()
            .addOnSuccessListener { result ->
                val rides = result.mapNotNull { it.toObject(Ride::class.java).copy(id = it.id) }
                onResult(rides)
            }
            .addOnFailureListener { onResult(emptyList()) }
    }

    // --- Chat ---
    fun sendMessage(rideId: String, message: ChatMessage, onComplete: (Boolean) -> Unit) {
        db.collection("rides").document(rideId).collection("messages")
            .add(message)
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener { onComplete(false) }
    }

    fun listenForMessages(rideId: String, onResult: (List<ChatMessage>) -> Unit) {
        db.collection("rides").document(rideId).collection("messages")
            .orderBy("time", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val messages = snapshot?.mapNotNull { it.toObject(ChatMessage::class.java) } ?: emptyList()
                onResult(messages)
            }
    }
    fun getRide(rideId: String, onResult: (Ride?) -> Unit) {
        if (rideId.isEmpty()) {
            onResult(null)
            return
        }
        db.collection("rides").document(rideId)
            .get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    onResult(document.toObject(Ride::class.java)?.copy(id = document.id))
                } else {
                    onResult(null)
                }
            }
            .addOnFailureListener { onResult(null) }
    }

    fun cancelRide(rideId: String, onComplete: (Boolean) -> Unit) {
        db.collection("rides").document(rideId)
            .update("status", "Cancelled")
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener { onComplete(false) }
    }

    fun cancelBooking(rideId: String, onComplete: (Boolean) -> Unit) {
        db.collection("rides").document(rideId)
            .update(
                "status", "Available",
                "passengerId", "",
                "passengerName", "",
                "passengerPhotoUrl", ""
            )
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener { onComplete(false) }
    }

    // --- Notifications ---
    fun sendNotification(receiverId: String, notification: AppNotification, onComplete: (Boolean) -> Unit = {}) {
        if (receiverId.isEmpty()) {
            onComplete(false)
            return
        }
        val docRef = db.collection("users").document(receiverId).collection("notifications").document()
        val finalNotification = notification.copy(id = docRef.id)
        docRef.set(finalNotification)
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener { onComplete(false) }
    }

    fun listenForNotifications(context: Context, userId: String): com.google.firebase.firestore.ListenerRegistration? {
        if (userId.isEmpty()) return null
        return db.collection("users").document(userId).collection("notifications")
            .whereEqualTo("isRead", false)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("FirebaseRepository", "Listen for notifications failed", error)
                    return@addSnapshotListener
                }
                if (snapshot != null && !snapshot.isEmpty) {
                    for (document in snapshot.documents) {
                        val notification = document.toObject(AppNotification::class.java)
                        if (notification != null) {
                            NotificationHelper.showNotification(context, notification.title, notification.body)
                            db.collection("users").document(userId).collection("notifications")
                                .document(document.id)
                                .update("isRead", true)
                        }
                    }
                }
            }
    }
}