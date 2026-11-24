package com.example.motonav.data.model

enum class MarkerType {
    FUEL_STATION,
    DESTINATION,
    CURRENT_LOCATION
}

data class MapMarkerModel(
    val id: String,
    val title: String,
    val type: MarkerType,
    val latitude: Double,
    val longitude: Double,
    val snippet: String = ""
)
