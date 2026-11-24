package com.example.motonav.data.repository

import com.example.motonav.data.model.RouteInfo
import com.example.motonav.data.model.Waypoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class RouteRepository {

    private val _currentRoute = MutableStateFlow<RouteInfo?>(null)
    val currentRoute: StateFlow<RouteInfo?> = _currentRoute.asStateFlow()

    // Kept for compatibility with RouteViewModel
    val fastestRoute = _currentRoute

    private val _waypoints = MutableStateFlow<List<Waypoint>>(emptyList())
    val waypoints: StateFlow<List<Waypoint>> = _waypoints.asStateFlow()

    fun updateCalculatedRoute(
        destName: String,
        distKm: Double,
        durMins: Int
    ) {
        _currentRoute.value = RouteInfo(
            id = "route_current",
            title = "Route to $destName",
            startLocationName = "Current Location",
            destinationName = destName,
            distanceKm = distKm,
            durationMinutes = durMins,
            roadConditions = "Road navigation via OSRM"
        )
    }

    fun addWaypoint(waypoint: Waypoint) {
        _waypoints.value = _waypoints.value + waypoint
    }

    fun removeWaypoint(id: String) {
        _waypoints.value = _waypoints.value.filter { it.id != id }
    }

    fun reorderWaypoints(newList: List<Waypoint>) {
        _waypoints.value = newList
    }

    fun clearRoute() {
        _currentRoute.value = null
        _waypoints.value = emptyList()
    }
}
