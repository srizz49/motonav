package com.example.motonav.data.repository

import android.util.Log
import com.example.motonav.config.MapConfig
import com.example.motonav.data.model.NavigationCoordinate
import com.example.motonav.data.model.OsrmRoute
import com.example.motonav.data.model.OsrmRouteResponse
import com.example.motonav.data.model.RouteSelection
import com.example.motonav.data.model.ScenicRouteComparison
import com.example.motonav.data.model.ScenicRouteResult
import com.example.motonav.data.model.ScenicWeights
import com.example.motonav.data.remote.OsrmRoutingApi
import com.example.motonav.data.remote.ApiClient
import com.example.motonav.data.remote.BackendScenicRouteDto
import com.example.motonav.data.remote.OsrmRoutingApiWithAlts
import com.example.motonav.data.remote.ScenicCompareRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import retrofit2.Response

/**
 * MotoNav Scenic Route Repository
 *
 * Orchestrates the full Scenic Route AI pipeline:
 * 1. Requests OSRM route with alternatives=true
 * 2. Extracts features from each real route alternative
 * 3. Scores each route using ScenicScoreCalculator
 * 4. Selects the best scenic route
 * 5. Returns a ScenicRouteComparison for the UI
 */
class ScenicRouteRepository {

    private val TAG = "MotoNav.ScenicRoute"

    // Shared scenic weights — could be persisted per user preference
    var weights: ScenicWeights = ScenicWeights()

    private val _lastComparison = MutableStateFlow<ScenicRouteComparison?>(null)
    val lastComparison: StateFlow<ScenicRouteComparison?> = _lastComparison.asStateFlow()

    /**
     * Main entry point: calculates scenic + fastest route for origin → destination.
     *
     * Uses real OSRM road network routing with alternatives=true to get multiple route
     * candidates. Each alternative is scored by ScenicScoreCalculator.
     *
     * @return ScenicRouteComparison or null if routing failed
     */
    suspend fun calculateScenicRoute(
        origin: NavigationCoordinate,
        destination: NavigationCoordinate,
        destinationName: String
    ): Result<ScenicRouteComparison> = withContext(Dispatchers.IO) {

        try {
            Log.d(TAG, "Calculating scenic routes via shared backend: origin=${origin.latitude},${origin.longitude} → dest=${destination.latitude},${destination.longitude}")

            // 1. Primary path: Shared MotoNav Backend Scenic Route AI (identical for Web & Android)
            try {
                val backendRes = ApiClient.apiService.compareScenicRoutes(
                    ScenicCompareRequest(
                        originLat = origin.latitude,
                        originLon = origin.longitude,
                        destLat = destination.latitude,
                        destLon = destination.longitude,
                        destinationName = destinationName
                    )
                )
                val bodyData = backendRes.body()?.data
                if (backendRes.isSuccessful && backendRes.body()?.success == true && bodyData != null) {
                    val fastest = mapDtoToResult(bodyData.fastestRoute)
                    val scenic = bodyData.scenicRoute?.let { mapDtoToResult(it) }
                    val comparison = ScenicRouteComparison(
                        fastestRoute = fastest,
                        scenicRoute = scenic,
                        selectedRoute = RouteSelection.FASTEST,
                        destinationName = destinationName
                    )
                    _lastComparison.value = comparison
                    Log.d(TAG, "Shared backend (${bodyData.scoringEngineVersion}) Fastest=${fastest.scenicScore}, Scenic=${scenic?.scenicScore ?: "N/A"}")
                    return@withContext Result.success(comparison)
                }
            } catch (backendEx: Exception) {
                Log.w(TAG, "Shared backend unavailable (${backendEx.message}), falling back to direct OSRM")
            }

            // 2. Offline/fallback path if local backend is unreachable
            val coords = "${origin.longitude},${origin.latitude};${destination.longitude},${destination.latitude}"
            val response: Response<OsrmRouteResponse> = OsrmRoutingApiWithAlts.instance.calculateRouteWithAlts(coords)

            if (!response.isSuccessful || response.body() == null) {
                Log.e(TAG, "OSRM failed: HTTP ${response.code()}")
                return@withContext Result.failure(Exception("Route calculation failed: HTTP ${response.code()}"))
            }

            val body = response.body()!!
            if (body.code != "Ok" || body.routes.isNullOrEmpty()) {
                Log.e(TAG, "OSRM: no routes returned. code=${body.code}")
                return@withContext Result.failure(Exception("No routes found between locations."))
            }

            val routes = body.routes!!
            Log.d(TAG, "OSRM returned ${routes.size} route alternative(s)")

            // --- Score each alternative ---
            val fastestRoute = routes[0]
            val fastestKm = fastestRoute.distance / 1000.0

            val scoredRoutes = routes.mapIndexed { idx, osrmRoute ->
                val features = RouteFeatureExtractor.extract(osrmRoute)
                ScenicScoreCalculator.score(
                    route = osrmRoute,
                    features = features,
                    fastestKm = fastestKm,
                    weights = weights,
                    routeIndex = idx
                )
            }

            // The fastest route is always index 0 from OSRM
            val fastestScored = scoredRoutes[0]

            // Best scenic route: highest scenic score, excluding the fastest unless it's the only option
            val scenicCandidates = if (scoredRoutes.size > 1) {
                scoredRoutes.drop(1) // prefer a different route for scenic
            } else {
                scoredRoutes // only one route, use it for both
            }

            val bestScenic = scenicCandidates.maxByOrNull { it.scenicScore }

            // If scenic route has lower score than fastest (edge case), still prefer the alternative
            // to give user a meaningful choice if detour is acceptable
            val scenicResult = when {
                bestScenic == null -> null
                scoredRoutes.size == 1 -> null // Only one route available
                else -> bestScenic
            }

            Log.d(TAG, "Fastest score: ${fastestScored.scenicScore}, Scenic: ${scenicResult?.scenicScore ?: "N/A"}")

            val comparison = ScenicRouteComparison(
                fastestRoute = fastestScored,
                scenicRoute = scenicResult,
                selectedRoute = RouteSelection.FASTEST,
                destinationName = destinationName
            )

            _lastComparison.value = comparison
            Result.success(comparison)

        } catch (e: Exception) {
            Log.e(TAG, "Scenic route exception: ${e.message}", e)
            Result.failure(e)
        }
    }

    private fun mapDtoToResult(dto: BackendScenicRouteDto): ScenicRouteResult {
        return ScenicRouteResult(
            routeIndex = dto.routeIndex,
            polyline = dto.polyline,
            distanceKm = dto.distanceKm,
            durationMins = dto.durationMins,
            scenicScore = dto.scenicScore,
            curveDensityScore = dto.curveDensityScore,
            elevationVariationScore = dto.elevationVariationScore,
            naturalAreaScore = dto.naturalAreaScore,
            urbanDensityScore = dto.urbanDensityScore,
            roadTypeScore = dto.roadTypeScore,
            efficiencyScore = dto.efficiencyScore,
            detourPercent = dto.detourPercent,
            scenicReasons = dto.scenicReasons,
            routeFeatures = dto.routeFeatures
        )
    }

    fun clearComparison() {
        _lastComparison.value = null
    }
}
