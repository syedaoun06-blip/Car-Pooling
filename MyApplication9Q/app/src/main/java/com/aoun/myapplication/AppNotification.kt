package com.aoun.myapplication

data class AppNotification(
    val id: String = "",
    val title: String = "",
    val body: String = "",
    val timestamp: Long = 0L,
    val isRead: Boolean = false
)
