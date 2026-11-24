package com.example.motonav.data.model

// RouteType kept for backward compatibility with RideHistory
enum class RouteType {
    FASTEST,
    STANDARD
}

data class RouteInfo(
    val id: String,
    val title: String,
    val startLocationName: String,
    val destinationName: String,
    val distanceKm: Double,
    val durationMinutes: Int,
    val waypoints: List<Waypoint> = emptyList(),
    val roadConditions: String = "Good road conditions",
    val description: String = ""
)
