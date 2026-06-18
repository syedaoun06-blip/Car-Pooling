package com.aoun.myapplication

data class Chat(
    val driverName: String,
    val lastMessage: String,
    val time: String,
    val profilePic: String = "",
    val rideId: String = ""
)