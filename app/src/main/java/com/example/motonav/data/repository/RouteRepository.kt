package com.example.motonav.data.repository

import com.example.motonav.data.model.RouteInfo
import com.example.motonav.data.model.RouteType
import com.example.motonav.data.model.Waypoint
import com.example.motonav.data.remote.ApiClient
import com.example.motonav.data.remote.MotoNavApiService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RouteRepository(
    private val apiService: MotoNavApiService = ApiClient.apiService
) {

    private val defaultWaypoints = listOf(
        Waypoint("wp_1", "Lonavala Viewpoint", "NH 48, Lonavala", 18.7557, 73.4091, isStopover = true, isScenicViewpoint = true),
        Waypoint("wp_2", "Khandala Hairpin Bend", "Ghat Section", 18.7610, 73.3762, isStopover = false, isScenicViewpoint = true),
        Waypoint("wp_3", "Tiger Point Refreshments", "Amby Valley Rd", 18.6942, 73.3812, isStopover = true, isScenicViewpoint = true)
    )

    private val _scenicRoute = MutableStateFlow(
        RouteInfo(
            id = "route_scenic",
            title = "Scenic Route to Destination",
            startLocationName = "Current Location (GPS)",
            destinationName = "Yercaud Hill Station",
            type = RouteType.SCENIC,
            distanceKm = 47.8,
            durationMinutes = 68,
            scenicScore = 91,
            twistyScore = 9,
            waypoints = defaultWaypoints,
            roadConditions = "Scenic mountain curves, 8 viewpoints",
            description = "Selected for maximum riding enjoyment with sweeping valley views."
        )
    )

    private val _fastestRoute = MutableStateFlow(
        RouteInfo(
            id = "route_fastest",
            title = "Fastest Highway Express",
            startLocationName = "Current Location (GPS)",
            destinationName = "Yercaud Hill Station",
            type = RouteType.FASTEST,
            distanceKm = 42.3,
            durationMinutes = 52,
            scenicScore = 5,
            twistyScore = 4,
            waypoints = emptyList(),
            roadConditions = "4-lane dual carriageway highway",
            description = "Optimized for minimal transit time and straight highway cruising."
        )
    )

    val scenicRoute: StateFlow<RouteInfo> = _scenicRoute.asStateFlow()
    val fastestRoute: StateFlow<RouteInfo> = _fastestRoute.asStateFlow()

    private val _waypoints = MutableStateFlow(defaultWaypoints)
    val waypoints: StateFlow<List<Waypoint>> = _waypoints.asStateFlow()

    init {
        CoroutineScope(Dispatchers.IO).launch {
            refreshRoutes()
        }
    }

    fun updateCalculatedRoutes(
        destName: String,
        fDistKm: Double,
        fDurMins: Int,
        sDistKm: Double,
        sDurMins: Int,
        sScore: Int
    ) {
        _fastestRoute.value = _fastestRoute.value.copy(
            destinationName = destName,
            title = "Fastest Route to $destName",
            distanceKm = fDistKm,
            durationMinutes = fDurMins
        )
        _scenicRoute.value = _scenicRoute.value.copy(
            destinationName = destName,
            title = "Scenic Route to $destName",
            distanceKm = sDistKm,
            durationMinutes = sDurMins,
            scenicScore = sScore
        )
    }

    suspend fun refreshRoutes() {
        try {
            val response = apiService.getRoutes()
            if (response.isSuccessful && response.body()?.data != null) {
                val data = response.body()!!.data!!
                data.scenic?.let { _scenicRoute.value = it }
                data.fastest?.let { _fastestRoute.value = it }
                data.scenic?.waypoints?.let { _waypoints.value = it }
            }
        } catch (_: Exception) {}
    }

    fun addWaypoint(waypoint: Waypoint) {
        _waypoints.value = _waypoints.value + waypoint
        updateScenicRouteWaypoints(_waypoints.value)
    }

    fun removeWaypoint(id: String) {
        _waypoints.value = _waypoints.value.filter { it.id != id }
        updateScenicRouteWaypoints(_waypoints.value)
    }

    fun reorderWaypoints(newList: List<Waypoint>) {
        _waypoints.value = newList
        updateScenicRouteWaypoints(newList)
    }

    private fun updateScenicRouteWaypoints(list: List<Waypoint>) {
        _scenicRoute.value = _scenicRoute.value.copy(waypoints = list)
    }
}
