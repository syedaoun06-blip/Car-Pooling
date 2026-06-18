package com.aoun.myapplication

data class ChatMessage(
    val message: String = "",
    val time: String = "",
    val isSentByMe: Boolean = false,
    val senderId: String = "" // Added senderId for multi-user chat
)