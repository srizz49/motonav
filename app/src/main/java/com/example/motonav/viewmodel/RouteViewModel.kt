package com.example.motonav.viewmodel

import androidx.lifecycle.ViewModel
import com.example.motonav.data.model.RouteInfo
import com.example.motonav.data.model.Waypoint
import com.example.motonav.data.repository.RouteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class RouteUiState(
    val selectedStartLocation: String = "Current Location",
    val selectedDestination: String = "",
    val currentRoute: RouteInfo? = null,
    val waypoints: List<Waypoint> = emptyList(),
    val isLoading: Boolean = false
)

class RouteViewModel(
    private val routeRepository: RouteRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        RouteUiState(
            currentRoute = routeRepository.currentRoute.value,
            waypoints = routeRepository.waypoints.value
        )
    )
    val uiState: StateFlow<RouteUiState> = _uiState.asStateFlow()

    fun setDestination(destination: String) {
        _uiState.value = _uiState.value.copy(selectedDestination = destination)
    }

    fun setStartLocation(location: String) {
        _uiState.value = _uiState.value.copy(selectedStartLocation = location)
    }

    fun addWaypoint(name: String) {
        val newWp = Waypoint(
            id = "wp_${System.currentTimeMillis()}",
            name = name,
            latitude = 0.0,
            longitude = 0.0,
            isStopover = true
        )
        routeRepository.addWaypoint(newWp)
        _uiState.value = _uiState.value.copy(waypoints = routeRepository.waypoints.value)
    }

    fun removeWaypoint(id: String) {
        routeRepository.removeWaypoint(id)
        _uiState.value = _uiState.value.copy(waypoints = routeRepository.waypoints.value)
    }
}
