package com.aoun.myapplication

data class PlaceSuggestion(
    val name: String,
    val lat: Double,
    val lng: Double
) {
    override fun toString(): String = name // Adapter displays this name in the dropdown
}
