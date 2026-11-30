package com.example.motonav.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motonav.data.model.NavigationCoordinate
import com.example.motonav.data.model.RouteSelection
import com.example.motonav.data.model.ScenicRouteComparison
import com.example.motonav.data.model.ScenicRouteUiState
import com.example.motonav.data.repository.ScenicRouteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * MotoNav Scenic Route ViewModel
 *
 * Manages the Scenic Route AI pipeline and state.
 * Keeps the UI responsive by running all calculations on IO dispatcher via the repository.
 */
class ScenicRouteViewModel(
    private val repository: ScenicRouteRepository
) : ViewModel() {

    private val TAG = "MotoNav.ScenicVM"

    private val _uiState = MutableStateFlow(ScenicRouteUiState())
    val uiState: StateFlow<ScenicRouteUiState> = _uiState.asStateFlow()

    /**
     * Triggers scenic route calculation for the current GPS location → destination.
     *
     * @param origin          Real GPS current location (never hardcoded)
     * @param destination     Selected destination coordinates
     * @param destinationName Human-readable destination name
     */
    fun calculateScenicRoute(
        origin: NavigationCoordinate,
        destination: NavigationCoordinate,
        destinationName: String
    ) {
        if (origin.latitude == 0.0 && origin.longitude == 0.0) {
            _uiState.value = _uiState.value.copy(
                error = "Cannot calculate scenic route: waiting for real GPS location.",
                isLoading = false
            )
            return
        }

        _uiState.value = _uiState.value.copy(
            isLoading = true,
            error = null,
            destinationName = destinationName,
            destinationLat = destination.latitude,
            destinationLon = destination.longitude
        )

        viewModelScope.launch {
            Log.d(TAG, "Starting scenic route calculation for: $destinationName")
            val result = repository.calculateScenicRoute(
                origin = origin,
                destination = destination,
                destinationName = destinationName
            )

            result.onSuccess { comparison ->
                val scenicNote = if (comparison.scenicRoute == null) {
                    "Only one route found. Showing fastest route with scenic analysis."
                } else null

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    comparison = comparison,
                    selectedRoute = RouteSelection.FASTEST,
                    error = scenicNote
                )
                Log.d(TAG, "Scenic route success: scenic=${comparison.scenicRoute?.scenicScore ?: "N/A"}")
            }

            result.onFailure { e ->
                Log.e(TAG, "Scenic route failed: ${e.message}")
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    comparison = null,
                    error = "Could not calculate scenic route: ${e.message ?: "Network error"}"
                )
            }
        }
    }

    /**
     * User selects which route to use (FASTEST or SCENIC).
     */
    fun selectRoute(selection: RouteSelection) {
        val current = _uiState.value.comparison ?: return
        _uiState.value = _uiState.value.copy(
            selectedRoute = selection,
            comparison = current.copy(selectedRoute = selection)
        )
        Log.d(TAG, "User selected route: $selection")
    }

    /**
     * Returns the polyline for the currently selected route (for map display).
     */
    fun getSelectedPolyline(): List<NavigationCoordinate> {
        val state = _uiState.value
        val comparison = state.comparison ?: return emptyList()
        return when (state.selectedRoute) {
            RouteSelection.FASTEST -> comparison.fastestRoute.polyline
            RouteSelection.SCENIC -> comparison.scenicRoute?.polyline ?: comparison.fastestRoute.polyline
        }
    }

    /**
     * Returns the selected route's distance in km.
     */
    fun getSelectedDistanceKm(): Double {
        val state = _uiState.value
        val comparison = state.comparison ?: return 0.0
        return when (state.selectedRoute) {
            RouteSelection.FASTEST -> comparison.fastestRoute.distanceKm
            RouteSelection.SCENIC -> comparison.scenicRoute?.distanceKm ?: comparison.fastestRoute.distanceKm
        }
    }

    /**
     * Returns the selected route's duration in minutes.
     */
    fun getSelectedDurationMins(): Int {
        val state = _uiState.value
        val comparison = state.comparison ?: return 0
        return when (state.selectedRoute) {
            RouteSelection.FASTEST -> comparison.fastestRoute.durationMins
            RouteSelection.SCENIC -> comparison.scenicRoute?.durationMins ?: comparison.fastestRoute.durationMins
        }
    }

    /**
     * Builds a chatbot-friendly context string about the current scenic route.
     * This is injected into AI Copilot prompts so the bot can answer route questions.
     */
    fun buildRouteContext(): String {
        val state = _uiState.value
        val comparison = state.comparison ?: return ""
        val selected = when (state.selectedRoute) {
            RouteSelection.FASTEST -> comparison.fastestRoute
            RouteSelection.SCENIC -> comparison.scenicRoute ?: comparison.fastestRoute
        }
        return buildString {
            append("Selected Route: ${if (state.selectedRoute == RouteSelection.SCENIC) "Scenic Route AI" else "Fastest Route"}. ")
            append("Destination: ${comparison.destinationName}. ")
            append("Distance: ${selected.distanceKm} km. ")
            append("Duration: ${selected.durationMins} min. ")
            if (state.selectedRoute == RouteSelection.SCENIC) {
                append("Scenic Score: ${selected.scenicScore}/100. ")
                append("Reasons: ${selected.scenicReasons.joinToString("; ")}. ")
            }
            comparison.scenicRoute?.let {
                append("Scenic alternative scored ${it.scenicScore}/100 at ${it.distanceKm} km.")
            }
        }
    }

    fun clearState() {
        repository.clearComparison()
        _uiState.value = ScenicRouteUiState()
    }
}
