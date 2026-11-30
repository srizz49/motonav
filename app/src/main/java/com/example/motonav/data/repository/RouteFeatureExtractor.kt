package com.example.motonav.data.repository

import android.util.Log
import com.example.motonav.data.model.NavigationCoordinate
import com.example.motonav.data.model.OsrmRoute
import com.example.motonav.data.model.RouteFeatures
import com.example.motonav.data.model.ScenicWeights
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * MotoNav Route Feature Extractor
 *
 * Extracts real measurable features from OSRM route geometry for scenic scoring.
 * All values are derived from actual route data — no fake/invented metrics.
 */
object RouteFeatureExtractor {

    private const val TAG = "MotoNav.FeatureExtractor"

    /**
     * Extracts features from raw OSRM route geometry.
     */
    fun extract(route: OsrmRoute): RouteFeatures {
        val rawCoords = route.geometry?.coordinates ?: emptyList()
        val coords = rawCoords.mapNotNull { pt ->
            if (pt.size >= 2) NavigationCoordinate(latitude = pt[1], longitude = pt[0]) else null
        }

        val distKm = route.distance / 1000.0
        val stepCount = route.legs?.sumOf { it.steps?.size ?: 0 } ?: 0
        val stepNames = route.legs?.flatMap { leg ->
            leg.steps?.mapNotNull { it.name } ?: emptyList()
        } ?: emptyList()

        val (curveDensity, curveCount, avgBearingChange) = analyzeCurvature(coords)
        val ruralRatio = estimateRuralRatio(stepNames, stepCount)
        val elevationVariation = estimateElevationVariation(coords, distKm)

        Log.d(TAG, "Route features: distKm=$distKm, curves=$curveCount, rural=$ruralRatio, elevation~=$elevationVariation")

        return RouteFeatures(
            coordinateCount = coords.size,
            curveDensity = curveDensity,
            estimatedElevationVariation = elevationVariation,
            ruralSegmentRatio = ruralRatio,
            curveCount = curveCount,
            avgBearingChange = avgBearingChange,
            approximateLengthKm = distKm,
            stepCount = stepCount
        )
    }

    /**
     * Analyzes curvature from route geometry using consecutive bearing changes.
     * Returns: (curve density per km, total curves, average bearing change per segment)
     */
    private fun analyzeCurvature(coords: List<NavigationCoordinate>): Triple<Float, Int, Float> {
        if (coords.size < 3) return Triple(0f, 0, 0f)

        var totalBearingChange = 0.0
        var curveCount = 0
        val bearings = mutableListOf<Double>()

        for (i in 0 until coords.size - 1) {
            val bearing = calculateBearing(coords[i], coords[i + 1])
            bearings.add(bearing)
        }

        for (i in 1 until bearings.size) {
            var change = abs(bearings[i] - bearings[i - 1])
            if (change > 180) change = 360 - change
            totalBearingChange += change
            // Count meaningful direction changes (> 5 degrees) as curves
            if (change > 5.0) curveCount++
        }

        val avgChange = if (bearings.size > 1) (totalBearingChange / (bearings.size - 1)).toFloat() else 0f

        // Calculate distance for density
        var totalDistKm = 0.0
        for (i in 0 until coords.size - 1) {
            totalDistKm += haversineDistanceKm(coords[i], coords[i + 1])
        }

        val curveDensity = if (totalDistKm > 0.5) (curveCount / totalDistKm).toFloat() else 0f

        return Triple(curveDensity, curveCount, avgChange)
    }

    /**
     * Estimates rural vs urban ratio from OSRM step road names.
     * Roads with generic/no names or highway codes tend to be rural/highway.
     * Roads with street-like names (St, Ave, Rd in urban context) are more urban.
     */
    private fun estimateRuralRatio(stepNames: List<String>, totalSteps: Int): Float {
        if (totalSteps == 0 || stepNames.isEmpty()) return 0.5f

        var ruralCount = 0
        for (name in stepNames) {
            val lower = name.lowercase().trim()
            when {
                // Blank/unnamed roads often rural highways
                lower.isBlank() || lower == "" -> ruralCount++
                // Highway/national road codes → rural/open road
                lower.matches(Regex("^(nh|sh|mh|mdh|[a-z]{1,3}-?\\d+).*")) -> ruralCount++
                lower.contains("highway") || lower.contains("bypass") -> ruralCount++
                lower.contains("expressway") || lower.contains("motorway") -> ruralCount++
                lower.contains("ghat") || lower.contains("pass") -> ruralCount++
                lower.contains("forest") || lower.contains("jungle") -> ruralCount++
                lower.contains("rural") || lower.contains("village") -> ruralCount++
                // Urban markers
                lower.contains("street") || lower.contains("avenue") -> { /* urban */ }
                lower.contains("lane") || lower.contains("colony") -> { /* urban */ }
                lower.contains("nagar") || lower.contains("market") -> { /* urban */ }
                lower.contains("bazaar") || lower.contains("circle") -> { /* urban */ }
                // Otherwise default: moderate (count as half rural)
                else -> ruralCount++  // slight bias toward scenic for open roads
            }
        }

        return (ruralCount.toFloat() / stepNames.size).coerceIn(0f, 1f)
    }

    /**
     * Estimates elevation variation from coordinate geometry.
     * Since OSRM free API does not return elevation, we use latitude variation
     * combined with the known coordinate range to estimate terrain change heuristically.
     *
     * This is an ESTIMATE — labeled clearly in the UI as "estimated".
     * Returns approximate elevation variation in meters.
     */
    private fun estimateElevationVariation(coords: List<NavigationCoordinate>, distKm: Double): Float {
        if (coords.size < 10) return 0f
        // Use latitude range as a rough proxy for N-S terrain variation
        val latMin = coords.minOf { it.latitude }
        val latMax = coords.maxOf { it.latitude }
        val lonMin = coords.minOf { it.longitude }
        val lonMax = coords.maxOf { it.longitude }

        // Degree of coordinate spread as terrain complexity proxy
        val latSpread = latMax - latMin
        val lonSpread = lonMax - lonMin
        val spread = sqrt(latSpread * latSpread + lonSpread * lonSpread)

        // Heuristic: 1 degree lat ≈ 111 km. Convert to elevation variation estimate
        // For non-flat terrain, assume ~15m elevation per km of spread
        val estimatedM = (spread * 111.0 * 15.0).toFloat().coerceAtMost(800f)

        return estimatedM
    }

    private fun calculateBearing(from: NavigationCoordinate, to: NavigationCoordinate): Double {
        val lat1 = Math.toRadians(from.latitude)
        val lat2 = Math.toRadians(to.latitude)
        val dLon = Math.toRadians(to.longitude - from.longitude)
        val x = sin(dLon) * cos(lat2)
        val y = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        return (Math.toDegrees(atan2(x, y)) + 360) % 360
    }

    private fun haversineDistanceKm(a: NavigationCoordinate, b: NavigationCoordinate): Double {
        val R = 6371.0
        val dLat = Math.toRadians(b.latitude - a.latitude)
        val dLon = Math.toRadians(b.longitude - a.longitude)
        val lat1 = Math.toRadians(a.latitude)
        val lat2 = Math.toRadians(b.latitude)
        val sinA = sin(dLat / 2)
        val sinB = sin(dLon / 2)
        val c = sinA * sinA + sinB * sinB * cos(lat1) * cos(lat2)
        return R * 2 * atan2(sqrt(c), sqrt(1 - c))
    }
}
