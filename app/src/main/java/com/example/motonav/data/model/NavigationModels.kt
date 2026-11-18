package com.example.motonav.data.model

data class NavigationCoordinate(
    val latitude: Double,
    val longitude: Double
)

data class OsmSearchLocation(
    val place_id: Long,
    val display_name: String,
    val lat: String,
    val lon: String,
    val type: String? = null
)

data class OsrmRouteResponse(
    val code: String,
    val routes: List<OsrmRoute>? = null
)

data class OsrmRoute(
    val distance: Double,
    val duration: Double,
    val geometry: OsrmGeometry?,
    val legs: List<OsrmLeg>? = null
)

data class OsrmGeometry(
    val coordinates: List<List<Double>>? = null,
    val type: String? = null
)

data class OsrmLeg(
    val distance: Double,
    val duration: Double,
    val steps: List<OsrmStep>? = null
)

data class OsrmStep(
    val distance: Double,
    val duration: Double,
    val name: String? = null,
    val maneuver: OsrmManeuver? = null
)

data class OsrmManeuver(
    val type: String? = null,
    val modifier: String? = null,
    val location: List<Double>? = null
)

data class ManeuverInstruction(
    val instructionText: String,
    val distanceMeters: Int,
    val maneuverType: String,
    val roadName: String
)
