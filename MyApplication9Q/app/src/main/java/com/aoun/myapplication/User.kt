package com.aoun.myapplication

data class User(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val bio: String = "Love to travel and meet new people!",
    val rating: Double = 5.0,
    val rides: Int = 0,
    val profilePic: String = ""
)