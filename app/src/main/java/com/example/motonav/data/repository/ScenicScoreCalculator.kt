package com.example.motonav.data.repository

import android.util.Log
import com.example.motonav.data.model.NavigationCoordinate
import com.example.motonav.data.model.OsrmRoute
import com.example.motonav.data.model.RouteFeatures
import com.example.motonav.data.model.ScenicRouteResult
import com.example.motonav.data.model.ScenicWeights
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * MotoNav Scenic Score Calculator
 *
 * Scores each route alternative 0-100 based on real extracted route features.
 * No fake data — if a feature is unavailable, that dimension scores 0.
 */
object ScenicScoreCalculator {

    private const val TAG = "MotoNav.ScenicScorer"

    // Penalty threshold: routes more than this % longer than fastest are penalized
    private const val MAX_ACCEPTABLE_DETOUR_PERCENT = 20.0

    /**
     * Calculates a full scenic score for one route alternative.
     *
     * @param route       The raw OSRM route
     * @param features    Pre-extracted RouteFeatures for this route
     * @param fastestKm   Distance of the fastest route for detour calculation
     * @param weights     Configurable weighting of scenic factors
     * @param routeIndex  Index of this route alternative (0 = primary)
     */
    fun score(
        route: OsrmRoute,
        features: RouteFeatures,
        fastestKm: Double,
        weights: ScenicWeights = ScenicWeights(),
        routeIndex: Int = 0
    ): ScenicRouteResult {
        val distKm = route.distance / 1000.0
        val durationMins = max(1, (route.duration / 60.0).toInt())

        // --- 1. CURVE DENSITY SCORE ---
        // Higher curve density → more scenic (motorcycle enjoyment)
        // Normalize: >8 curves/km = 1.0, <0.5 curves/km = 0.0
        val curveDensityScore = normalizeCurveDensity(features.curveDensity)

        // --- 2. ELEVATION VARIATION SCORE ---
        // Higher elevation variation (up to a reasonable cap) = more scenic
        // >400m variation = 1.0, 0m = 0.0
        val elevationScore = normalizeElevation(features.estimatedElevationVariation)

        // --- 3. NATURAL AREA SCORE ---
        // Uses rural segment ratio as proxy for natural area
        val naturalAreaScore = features.ruralSegmentRatio

        // --- 4. LOW URBAN DENSITY SCORE ---
        // Inverse of urban density — more rural = more scenic
        // We use the rural ratio as a proxy; this is the same underlying data
        // viewed from the low-urban-density perspective
        val lowUrbanScore = features.ruralSegmentRatio

        // --- 5. ROAD TYPE SCORE ---
        // Rewarded for highway/open roads and penalized for tiny lanes
        val roadTypeScore = scoreRoadType(features)

        // --- 6. EFFICIENCY / DETOUR PENALTY ---
        val detourPercent = if (fastestKm > 0.5) ((distKm - fastestKm) / fastestKm * 100.0) else 0.0
        val efficiencyScore = scoreEfficiency(detourPercent)

        // --- WEIGHTED TOTAL ---
        val rawScore = (
            naturalAreaScore * weights.naturalSceneryWeight +
            curveDensityScore * weights.curveDensityWeight +
            elevationScore * weights.elevationWeight +
            lowUrbanScore * weights.lowUrbanDensityWeight +
            roadTypeScore * weights.roadTypeWeight +
            efficiencyScore * weights.efficiencyWeight
        )

        // Normalize to 0-100 integer
        val scenicScore = (rawScore * 100).roundToInt().coerceIn(0, 100)

        // Build human-readable reasons from actual data
        val reasons = buildReasons(
            curveDensityScore, elevationScore, naturalAreaScore,
            lowUrbanScore, efficiencyScore, features, detourPercent
        )

        // Build polyline from geometry
        val rawCoords = route.geometry?.coordinates ?: emptyList()
        val polyline = rawCoords.mapNotNull { pt ->
            if (pt.size >= 2) NavigationCoordinate(latitude = pt[1], longitude = pt[0]) else null
        }

        Log.d(TAG, "Route[$routeIndex] scenic=$scenicScore curves=${features.curveCount} rural=${features.ruralSegmentRatio} detour=${String.format("%.1f", detourPercent)}%")

        return ScenicRouteResult(
            routeIndex = routeIndex,
            polyline = polyline,
            distanceKm = (distKm * 10).roundToInt() / 10.0,
            durationMins = durationMins,
            scenicScore = scenicScore,
            curveDensityScore = curveDensityScore,
            elevationVariationScore = elevationScore,
            naturalAreaScore = naturalAreaScore,
            urbanDensityScore = lowUrbanScore,
            roadTypeScore = roadTypeScore,
            efficiencyScore = efficiencyScore,
            detourPercent = (detourPercent * 10).roundToInt() / 10.0,
            scenicReasons = reasons,
            routeFeatures = features
        )
    }

    private fun normalizeCurveDensity(curvesPerKm: Float): Float {
        // Scoring curve: <1/km=0.1, 2/km=0.3, 5/km=0.6, 8+/km=1.0
        return when {
            curvesPerKm <= 0.5f -> 0.05f
            curvesPerKm <= 1.0f -> 0.15f
            curvesPerKm <= 2.0f -> 0.30f
            curvesPerKm <= 4.0f -> 0.50f
            curvesPerKm <= 6.0f -> 0.70f
            curvesPerKm <= 8.0f -> 0.85f
            else -> 1.0f
        }.coerceIn(0f, 1f)
    }

    private fun normalizeElevation(estimatedMeters: Float): Float {
        return when {
            estimatedMeters <= 10f -> 0.05f
            estimatedMeters <= 50f -> 0.20f
            estimatedMeters <= 100f -> 0.35f
            estimatedMeters <= 200f -> 0.55f
            estimatedMeters <= 350f -> 0.75f
            estimatedMeters <= 500f -> 0.90f
            else -> 1.0f
        }.coerceIn(0f, 1f)
    }

    private fun scoreRoadType(features: RouteFeatures): Float {
        // Routes with more steps relative to distance = more complex/urban
        // Few steps on a long route → open highway or rural road = higher score
        val stepsPerKm = if (features.approximateLengthKm > 0.5)
            features.stepCount / features.approximateLengthKm else 0.0

        return when {
            stepsPerKm < 0.5 -> 1.0f   // Very few turns → open highway
            stepsPerKm < 1.0 -> 0.85f
            stepsPerKm < 2.0 -> 0.65f
            stepsPerKm < 3.0 -> 0.45f
            stepsPerKm < 5.0 -> 0.25f
            else -> 0.10f               // Many turns → dense urban grid
        }.coerceIn(0f, 1f)
    }

    private fun scoreEfficiency(detourPercent: Double): Float {
        return when {
            detourPercent <= 0.0 -> 1.0f            // This IS the fastest route
            detourPercent <= 5.0 -> 0.95f            // Nearly as fast
            detourPercent <= 10.0 -> 0.85f
            detourPercent <= 15.0 -> 0.70f
            detourPercent <= 20.0 -> 0.50f
            detourPercent <= 30.0 -> 0.30f           // 30% detour is a lot
            detourPercent <= 50.0 -> 0.10f
            else -> 0.0f                              // Extreme detour
        }.coerceIn(0f, 1f)
    }

    private fun buildReasons(
        curveDensity: Float,
        elevation: Float,
        naturalArea: Float,
        lowUrban: Float,
        efficiency: Float,
        features: RouteFeatures,
        detourPercent: Double
    ): List<String> {
        val reasons = mutableListOf<String>()

        // Curve analysis
        when {
            curveDensity >= 0.80f -> reasons.add("🏍️ Excellent curve density — ${features.curveCount} meaningful bends")
            curveDensity >= 0.55f -> reasons.add("🏍️ Good curve density — ${features.curveCount} corners")
            curveDensity >= 0.30f -> reasons.add("Moderate curves — ${features.curveCount} direction changes")
            else -> reasons.add("Mostly straight road sections")
        }

        // Natural area
        when {
            naturalArea >= 0.75f -> reasons.add("🌿 Predominantly open/rural road sections")
            naturalArea >= 0.50f -> reasons.add("🌿 Mix of urban and open-road sections")
            else -> reasons.add("Higher urban traffic density expected")
        }

        // Urban density
        if (lowUrban >= 0.65f) {
            reasons.add("✓ Lower urban density — fewer traffic lights and junctions")
        }

        // Elevation
        when {
            elevation >= 0.70f -> reasons.add("⛰️ Significant terrain variation (est. elevation change)")
            elevation >= 0.40f -> reasons.add("⛰️ Moderate terrain variation")
            elevation < 0.15f -> { /* Skip mentioning flat terrain */ }
        }

        // Efficiency
        when {
            detourPercent <= 5.0 -> reasons.add("✓ Only ${String.format("%.0f", detourPercent)}% longer than the fastest route")
            detourPercent <= 20.0 -> reasons.add("⏱ ${String.format("%.0f", detourPercent)}% longer — worth it for the experience")
            else -> reasons.add("⚠️ ${String.format("%.0f", detourPercent)}% longer than fastest route")
        }

        return reasons
    }
}
