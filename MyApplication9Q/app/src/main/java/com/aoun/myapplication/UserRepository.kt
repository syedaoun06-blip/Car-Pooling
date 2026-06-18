package com.aoun.myapplication

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

object UserRepository {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    
    var currentUser: User? = null

    fun fetchUserProfile(onComplete: (User?) -> Unit) {
        val uid = auth.currentUser?.uid ?: run {
            onComplete(null)
            return
        }
        db.collection("users").document(uid).get()
            .addOnSuccessListener { document ->
                currentUser = document.toObject(User::class.java)
                onComplete(currentUser)
            }
            .addOnFailureListener {
                onComplete(null)
            }
    }

    fun updateProfile(user: User, onComplete: (Boolean) -> Unit) {
        val uid = auth.currentUser?.uid ?: run {
            onComplete(false)
            return
        }
        db.collection("users").document(uid).set(user)
            .addOnSuccessListener {
                currentUser = user
                onComplete(true)
            }
            .addOnFailureListener {
                onComplete(false)
            }
    }
}