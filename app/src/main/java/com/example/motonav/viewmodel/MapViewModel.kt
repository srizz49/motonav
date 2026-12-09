package com.example.motonav.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motonav.data.model.MapMarkerModel
import com.example.motonav.data.model.NavigationCoordinate
import com.example.motonav.data.model.OsmSearchLocation
import com.example.motonav.data.model.RouteSelection
import com.example.motonav.data.model.ScenicRouteComparison
import com.example.motonav.data.remote.NominatimSearchApi
import com.example.motonav.data.remote.OsrmRoutingApi
import com.example.motonav.data.repository.LocationRepository
import com.example.motonav.di.AppModule
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class MapUiState(
    val currentPosition: NavigationCoordinate = NavigationCoordinate(0.0, 0.0),
    val hasRealLocation: Boolean = false,
    val destinationPosition: NavigationCoordinate? = null,
    val destinationName: String = "",
    val searchQuery: String = "",
    val searchResults: List<OsmSearchLocation> = emptyList(),
    val isSearching: Boolean = false,
    val routePolyline: List<NavigationCoordinate> = emptyList(),
    val fastestPolyline: List<NavigationCoordinate> = emptyList(),
    val scenicPolyline: List<NavigationCoordinate> = emptyList(),
    val scenicComparison: ScenicRouteComparison? = null,
    val selectedRouteMode: RouteSelection = RouteSelection.FASTEST,
    val markers: List<MapMarkerModel> = emptyList(),
    val distanceKm: Double = 0.0,
    val durationMins: Int = 0,
    val isLoadingRoute: Boolean = false,
    val errorMessage: String? = null,
    val isLocationPermissionGranted: Boolean = false,
    val isLocationServicesEnabled: Boolean = true
)

class MapViewModel : ViewModel() {

    private var locationRepository: LocationRepository? = null
    private var lastSearchTimestamp: Long = 0L
    private var locationCollectJob: Job? = null
    private var searchJob: Job? = null
    private var routeCalcJob: Job? = null

    private val _uiState = MutableStateFlow(MapUiState())
    val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

    fun checkLocationServices(context: Context): Boolean {
        val repo = locationRepository ?: LocationRepository(context.applicationContext).also {
            locationRepository = it
        }
        val isEnabled = repo.isLocationServicesEnabled()
        _uiState.value = _uiState.value.copy(isLocationServicesEnabled = isEnabled)
        return isEnabled
    }

    fun initLocation(context: Context) {
        val repo = locationRepository ?: LocationRepository(context.applicationContext).also {
            locationRepository = it
        }

        val hasPermission = repo.hasLocationPermission()
        val isServicesEnabled = repo.isLocationServicesEnabled()

        _uiState.value = _uiState.value.copy(
            isLocationPermissionGranted = hasPermission,
            isLocationServicesEnabled = isServicesEnabled
        )

        if (!hasPermission) {
            _uiState.value = _uiState.value.copy(
                errorMessage = "Location permission is required to show your current location."
            )
            return
        }

        if (!isServicesEnabled) {
            _uiState.value = _uiState.value.copy(
                errorMessage = "Location services are disabled. Enable location to use your current position."
            )
        }

        repo.startLocationUpdates()

        if (locationCollectJob?.isActive != true) {
            locationCollectJob = viewModelScope.launch {
                repo.currentLocation.collect { coord ->
                    // Accept real GPS coordinates from device
                    if (coord.latitude != 0.0 || coord.longitude != 0.0) {
                        val wasFirstFix = !_uiState.value.hasRealLocation
                        val prev = _uiState.value.currentPosition
                        val movedEnough = kotlin.math.abs(prev.latitude - coord.latitude) > 0.00001 ||
                            kotlin.math.abs(prev.longitude - coord.longitude) > 0.00001
                        if (wasFirstFix || movedEnough) {
                            _uiState.value = _uiState.value.copy(
                                currentPosition = coord,
                                hasRealLocation = true,
                                isLocationPermissionGranted = true,
                                isLocationServicesEnabled = true,
                                errorMessage = if (_uiState.value.errorMessage?.contains("Location") == true) null else _uiState.value.errorMessage
                            )
                        }

                        // If user already picked a destination, recalculate route automatically with real GPS
                        if (wasFirstFix && _uiState.value.destinationPosition != null && _uiState.value.routePolyline.isEmpty()) {
                            calculateRoute()
                        }
                    }
                }
            }
        }
    }

    fun refreshLocation() {
        locationRepository?.requestFreshLocation { coord ->
            if (coord.latitude != 0.0 || coord.longitude != 0.0) {
                _uiState.value = _uiState.value.copy(
                    currentPosition = coord,
                    hasRealLocation = true,
                    isLocationPermissionGranted = true
                )
            }
        }
    }

    fun updateCurrentLocationManually(latitude: Double, longitude: Double) {
        val coord = NavigationCoordinate(latitude, longitude)
        _uiState.value = _uiState.value.copy(
            currentPosition = coord,
            hasRealLocation = true,
            isLocationPermissionGranted = true,
            errorMessage = null
        )
        if (_uiState.value.destinationPosition != null) {
            calculateRoute()
        }
    }

    fun onLocationPermissionGranted(context: Context) {
        _uiState.value = _uiState.value.copy(
            isLocationPermissionGranted = true,
            errorMessage = null
        )
        initLocation(context)
    }

    fun onLocationPermissionDenied() {
        _uiState.value = _uiState.value.copy(
            isLocationPermissionGranted = false,
            hasRealLocation = false,
            errorMessage = "Location permission is required to show your current location and route from your position."
        )
    }

    /**
     * Updates query text only. Autocomplete/search-as-you-type is intentionally NOT implemented
     * to strictly adhere to Nominatim's public API fair-use policy (< 1 request/sec, no search-as-you-type).
     */
    fun onSearchQueryChanged(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
    }

    /**
     * Executes geocoding search against Nominatim only when the user explicitly triggers Search.
     */
    fun performSearch(query: String = _uiState.value.searchQuery) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Please enter a destination to search.")
            return
        }

        val currentTime = System.currentTimeMillis()
        if (currentTime - lastSearchTimestamp < 1000) {
            Log.d("MotoNav", "Throttling search to comply with Nominatim limit (max 1 request/sec)")
            return
        }
        lastSearchTimestamp = currentTime

        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            Log.d("MotoNav", "Performing Nominatim search for: $trimmed")
            _uiState.value = _uiState.value.copy(isSearching = true, errorMessage = null)
            try {
                val response = NominatimSearchApi.instance.searchPlaces(query = trimmed, limit = 5)
                if (response.isSuccessful && response.body() != null) {
                    val results = response.body()!!
                    Log.d("MotoNav", "Nominatim search returned ${results.size} results")
                    if (results.isEmpty()) {
                        _uiState.value = _uiState.value.copy(
                            searchResults = emptyList(),
                            isSearching = false,
                            errorMessage = "No locations found for '$trimmed'."
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(
                            searchResults = results,
                            isSearching = false,
                            errorMessage = null
                        )
                    }
                } else {
                    Log.e("MotoNav", "Nominatim search error code: ${response.code()}")
                    _uiState.value = _uiState.value.copy(
                        isSearching = false,
                        errorMessage = "Search failed. Check your internet connection."
                    )
                }
            } catch (e: Exception) {
                Log.e("MotoNav", "Nominatim search network error: ${e.message}")
                _uiState.value = _uiState.value.copy(
                    isSearching = false,
                    errorMessage = "Unable to connect to search service. Check your internet connection."
                )
            }
        }
    }

    fun selectSearchResult(result: OsmSearchLocation) {
        val lat = result.lat.toDoubleOrNull()
        val lng = result.lon.toDoubleOrNull()

        if (lat == null || lng == null) {
            _uiState.value = _uiState.value.copy(errorMessage = "Invalid coordinates for selected destination.")
            return
        }

        val destCoord = NavigationCoordinate(lat, lng)
        _uiState.value = _uiState.value.copy(
            destinationPosition = destCoord,
            destinationName = result.display_name,
            searchResults = emptyList(),
            searchQuery = result.display_name,
            errorMessage = null
        )

        calculateRoute(destCoord)
    }

    fun clearDestination() {
        _uiState.value = _uiState.value.copy(
            destinationPosition = null,
            destinationName = "",
            searchQuery = "",
            searchResults = emptyList(),
            routePolyline = emptyList(),
            distanceKm = 0.0,
            durationMins = 0,
            errorMessage = null
        )
        AppModule.routeRepository.clearRoute()
    }

    fun calculateRoute(targetDest: NavigationCoordinate? = null) {
        val dest = targetDest ?: _uiState.value.destinationPosition
        if (dest == null) {
            _uiState.value = _uiState.value.copy(errorMessage = "Please select a destination first.")
            return
        }

        val start = _uiState.value.currentPosition
        if (!_uiState.value.hasRealLocation || (start.latitude == 0.0 && start.longitude == 0.0)) {
            _uiState.value = _uiState.value.copy(
                errorMessage = "Waiting for real device GPS location to calculate route..."
            )
            locationRepository?.requestFreshLocation()
            return
        }

        routeCalcJob?.cancel()
        routeCalcJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingRoute = true, errorMessage = null)
            val destName = _uiState.value.destinationName.ifBlank { "Destination" }
            Log.d("MotoNav", "Calculating real road & scenic routes from GPS (${start.latitude}, ${start.longitude}) to $destName")

            val result = AppModule.scenicRouteRepository.calculateScenicRoute(
                origin = start,
                destination = dest,
                destinationName = destName
            )

            result.onSuccess { comparison ->
                val selectedMode = _uiState.value.selectedRouteMode
                val activeResult = if (selectedMode == RouteSelection.SCENIC && comparison.scenicRoute != null) {
                    comparison.scenicRoute
                } else {
                    comparison.fastestRoute
                }

                _uiState.value = _uiState.value.copy(
                    scenicComparison = comparison,
                    fastestPolyline = comparison.fastestRoute.polyline,
                    scenicPolyline = comparison.scenicRoute?.polyline ?: emptyList<NavigationCoordinate>(),
                    routePolyline = activeResult.polyline,
                    distanceKm = activeResult.distanceKm,
                    durationMins = activeResult.durationMins,
                    isLoadingRoute = false,
                    errorMessage = null
                )

                AppModule.routeRepository.updateCalculatedRoute(
                    destName = destName,
                    distKm = activeResult.distanceKm,
                    durMins = activeResult.durationMins
                )
            }.onFailure { ex ->
                Log.e("MotoNav", "Routing failed: ${ex.message}")
                _uiState.value = _uiState.value.copy(
                    isLoadingRoute = false,
                    errorMessage = "Unable to calculate route: ${ex.message ?: "Network error"}"
                )
            }
        }
    }

    fun selectRouteMode(mode: RouteSelection) {
        val comparison = _uiState.value.scenicComparison ?: return
        val activeResult = if (mode == RouteSelection.SCENIC && comparison.scenicRoute != null) {
            comparison.scenicRoute
        } else {
            comparison.fastestRoute
        }

        _uiState.value = _uiState.value.copy(
            selectedRouteMode = mode,
            routePolyline = activeResult.polyline,
            distanceKm = activeResult.distanceKm,
            durationMins = activeResult.durationMins
        )

        AppModule.routeRepository.updateCalculatedRoute(
            destName = _uiState.value.destinationName.ifBlank { "Destination" },
            distKm = activeResult.distanceKm,
            durMins = activeResult.durationMins
        )
    }

    override fun onCleared() {
        locationRepository?.stopLocationUpdates()
    }

    /**
     * Applies an externally computed route (e.g., from Scenic Route AI) to the map.
     * This is called when the user selects a route in ScenicRouteScreen and wants
     * to view/start it on the map.
     */
    fun applyExternalRoute(
        polyline: List<NavigationCoordinate>,
        distanceKm: Double,
        durationMins: Int,
        destinationName: String
    ) {
        if (polyline.isEmpty()) return

        // Set destination to last point of polyline if not already set
        val destCoord = polyline.last()
        _uiState.value = _uiState.value.copy(
            routePolyline = polyline,
            distanceKm = distanceKm,
            durationMins = durationMins,
            destinationPosition = destCoord,
            destinationName = destinationName,
            isLoadingRoute = false,
            errorMessage = null
        )

        // Propagate to routeRepository
        AppModule.routeRepository.updateCalculatedRoute(
            destName = destinationName,
            distKm = distanceKm,
            durMins = durationMins
        )

        Log.d("MotoNav", "MapViewModel: external route applied — $distanceKm km, ${polyline.size} pts, dest=$destinationName")
    }

    /**
     * Triggers a Scenic Route AI calculation for the current state (must have destination set).
     * Returns the current GPS position and destination for the caller to pass to ScenicRouteViewModel.
     */
    fun getScenicRouteParams(): Pair<NavigationCoordinate, NavigationCoordinate>? {
        val state = _uiState.value
        val dest = state.destinationPosition ?: return null
        if (!state.hasRealLocation) return null
        return Pair(state.currentPosition, dest)
    }
}
