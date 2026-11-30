package com.example.motonav.data.model

/**
 * Represents a fully analyzed and scored route alternative for Scenic Route AI.
 */
data class ScenicRouteResult(
    val routeIndex: Int,
    val polyline: List<NavigationCoordinate>,
    val distanceKm: Double,
    val durationMins: Int,
    val scenicScore: Int,              // 0-100
    val curveDensityScore: Float,      // 0-1
    val elevationVariationScore: Float,// 0-1
    val naturalAreaScore: Float,       // 0-1
    val urbanDensityScore: Float,      // 0-1 (1 = low urban = good)
    val roadTypeScore: Float,          // 0-1
    val efficiencyScore: Float,        // 0-1
    val detourPercent: Double,         // how much longer than fastest (%)
    val scenicReasons: List<String>,   // human-readable AI explanation lines
    val routeFeatures: RouteFeatures
)

/**
 * Raw feature data extracted from a route for scoring.
 */
data class RouteFeatures(
    val coordinateCount: Int,
    val curveDensity: Float,           // avg bearing change per km
    val estimatedElevationVariation: Float, // meters (from geometry heuristic)
    val ruralSegmentRatio: Float,      // 0-1 estimate from road name heuristics
    val curveCount: Int,
    val avgBearingChange: Float,       // degrees per segment
    val approximateLengthKm: Double,
    val stepCount: Int
)

/**
 * Container for the full scenic route comparison result.
 */
data class ScenicRouteComparison(
    val fastestRoute: ScenicRouteResult,
    val scenicRoute: ScenicRouteResult?,   // null if no scenic alternative found
    val selectedRoute: RouteSelection,
    val destinationName: String,
    val originName: String = "Current Location"
)

enum class RouteSelection {
    FASTEST, SCENIC
}

/**
 * Weights for the scenic scoring formula — configurable per user preference.
 */
data class ScenicWeights(
    val naturalSceneryWeight: Float = 0.30f,
    val curveDensityWeight: Float = 0.20f,
    val elevationWeight: Float = 0.15f,
    val lowUrbanDensityWeight: Float = 0.15f,
    val roadTypeWeight: Float = 0.10f,
    val efficiencyWeight: Float = 0.10f
) {
    init {
        val total = naturalSceneryWeight + curveDensityWeight + elevationWeight +
                lowUrbanDensityWeight + roadTypeWeight + efficiencyWeight
        require(kotlin.math.abs(total - 1.0f) < 0.01f) {
            "Scenic weights must sum to 1.0, got $total"
        }
    }
}

/**
 * State for the scenic route UI.
 */
data class ScenicRouteUiState(
    val isLoading: Boolean = false,
    val comparison: ScenicRouteComparison? = null,
    val selectedRoute: RouteSelection = RouteSelection.FASTEST,
    val error: String? = null,
    val destinationName: String = "",
    val destinationLat: Double = 0.0,
    val destinationLon: Double = 0.0
)
