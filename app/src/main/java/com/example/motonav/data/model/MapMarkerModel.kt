package com.example.motonav.data.model

enum class MarkerType {
    ACCIDENT,
    SCENIC_PLACE,
    FUEL_STATION,
    DESTINATION,
    HAZARD
}

data class MapMarkerModel(
    val id: String,
    val title: String,
    val type: MarkerType,
    val latitude: Double,
    val longitude: Double,
    val snippet: String = ""
)
