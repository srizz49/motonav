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
    val type: String? = null,
    val address: Map<String, String>? = null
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

data class TurnStep(
    val instruction: String,
    val roadName: String,
    val distanceMeters: Int,
    val maneuverType: String,
    val modifier: String,
    val latitude: Double,
    val longitude: Double
)

object TurnInstructionFormatter {
    fun format(type: String?, modifier: String?, roadName: String?, distanceM: Int): String {
        val road = if (!roadName.isNullOrBlank()) "onto $roadName" else ""
        return when (type) {
            "depart" -> if (road.isNotBlank()) "Head ahead $road" else "Head ahead on route"
            "arrive" -> "Arrive at destination"
            "roundabout", "rotary" -> "Enter the roundabout, take exit $road"
            "uturn" -> "Make a U-turn $road"
            "merge" -> "Merge $road"
            "fork" -> when (modifier) {
                "left", "slight left" -> "Keep left at the fork $road"
                "right", "slight right" -> "Keep right at the fork $road"
                else -> "Stay on the route at the fork"
            }
            else -> when (modifier) {
                "left" -> "Turn left $road"
                "right" -> "Turn right $road"
                "slight left" -> "Slight left $road"
                "slight right" -> "Slight right $road"
                "sharp left" -> "Sharp left $road"
                "sharp right" -> "Sharp right $road"
                "straight" -> if (road.isNotBlank()) "Continue straight $road" else "Continue straight"
                "uturn" -> "Make a U-turn $road"
                else -> if (road.isNotBlank()) "Continue $road" else "Continue on route"
            }
        }
    }
}
