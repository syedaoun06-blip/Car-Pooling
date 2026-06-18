package com.aoun.myapplication

data class Ride(
    val id: String = "",
    val driverName: String = "",
    val driverRating: Double = 0.0,
    val totalRides: Int = 0,
    val from: String = "",
    val to: String = "",
    val date: String = "",
    val time: String = "",
    val seats: Int = 0,
    val price: Double = 0.0,
    val status: String = "Available",
    val driverPhotoUrl: String? = null,
    val driverId: String = "",
    val passengerId: String = "",
    val passengerName: String = "",
    val passengerPhotoUrl: String = "",
    val fromLat: Double = 0.0,
    val fromLng: Double = 0.0,
    val toLat: Double = 0.0,
    val toLng: Double = 0.0
)