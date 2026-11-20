package com.example.motonav.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motonav.data.model.MapMarkerModel
import com.example.motonav.data.model.NavigationCoordinate
import com.example.motonav.data.model.OsmSearchLocation
import com.example.motonav.data.remote.NominatimSearchApi
import com.example.motonav.data.remote.OsrmRoutingApi
import com.example.motonav.data.repository.LocationRepository
import com.example.motonav.data.repository.MarkerRepository
import com.example.motonav.data.repository.RouteScoringEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class MapUiState(
    val currentPosition: NavigationCoordinate = NavigationCoordinate(18.5204, 73.8567),
    val destinationPosition: NavigationCoordinate? = NavigationCoordinate(11.7753, 78.2093), // Yercaud
    val destinationName: String = "Yercaud Hill Station",
    val searchQuery: String = "",
    val searchResults: List<OsmSearchLocation> = emptyList(),
    val isSearching: Boolean = false,
    val selectedRouteType: String = "RECOMMENDED", // FASTEST vs SCENIC vs RECOMMENDED
    val fastestDistanceKm: Double = 42.3,
    val fastestDurationMins: Int = 52,
    val scenicDistanceKm: Double = 47.8,
    val scenicDurationMins: Int = 68,
    val scenicScore: Int = 91,
    val routePolyline: List<NavigationCoordinate> = emptyList(),
    val markers: List<MapMarkerModel> = emptyList(),
    val bikeMileageKmpl: Double = 40.0,
    val fuelPriceInr: Double = 105.0,
    val fuelRequiredLitres: Double = 1.06,
    val fuelCostInr: Double = 113.0,
    val isLoadingRoute: Boolean = false,
    val errorMessage: String? = null
)

class MapViewModel : ViewModel() {

    private val markerRepository = MarkerRepository()
    private var locationRepository: LocationRepository? = null
    private var searchDebounceJob: Job? = null

    val markers: StateFlow<List<MapMarkerModel>> = markerRepository.markers

    private val _uiState = MutableStateFlow(MapUiState(markers = markerRepository.markers.value))
    val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

    fun initLocation(context: Context) {
        if (locationRepository == null) {
            locationRepository = LocationRepository(context.applicationContext)
            locationRepository?.startLocationUpdates()

            viewModelScope.launch {
                locationRepository?.currentLocation?.collect { coord ->
                    _uiState.value = _uiState.value.copy(currentPosition = coord)
                }
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        searchDebounceJob?.cancel()
        if (query.length >= 3) {
            searchDebounceJob = viewModelScope.launch {
                delay(400) // 400ms Debounce
                performSearch(query)
            }
        } else {
            _uiState.value = _uiState.value.copy(searchResults = emptyList())
        }
    }

    fun performSearch(query: String = _uiState.value.searchQuery) {
        if (query.isBlank()) return
        viewModelScope.launch {
            Log.d("MotoNav", "========== MOTO NAV SEARCH ==========")
            Log.d("MotoNav", "MOTO NAV SEARCH REQUEST: $query")
            _uiState.value = _uiState.value.copy(isSearching = true)
            try {
                val response = NominatimSearchApi.instance.searchPlaces(query)
                val code = response.code()
                Log.d("MotoNav", "MOTO NAV SEARCH RESPONSE CODE: $code")
                if (response.isSuccessful && response.body() != null) {
                    val results = response.body()!!
                    Log.d("MotoNav", "MOTO NAV SEARCH RESULT COUNT: ${results.size}")
                    results.firstOrNull()?.let { first ->
                        Log.d("MotoNav", "MOTO NAV FIRST RESULT: ${first.display_name}")
                        Log.d("MotoNav", "MOTO NAV LATITUDE: ${first.lat}")
                        Log.d("MotoNav", "MOTO NAV LONGITUDE: ${first.lon}")
                    }
                    _uiState.value = _uiState.value.copy(
                        searchResults = results,
                        isSearching = false
                    )
                } else {
                    Log.d("MotoNav", "MOTO NAV SEARCH ERROR: ${response.message()}")
                    _uiState.value = _uiState.value.copy(isSearching = false)
                }
            } catch (e: Exception) {
                Log.d("MotoNav", "MOTO NAV SEARCH ERROR: ${e.localizedMessage}")
                _uiState.value = _uiState.value.copy(isSearching = false)
            }
        }
    }

    fun selectSearchResult(result: OsmSearchLocation) {
        val lat = result.lat.toDoubleOrNull() ?: return
        val lng = result.lon.toDoubleOrNull() ?: return

        val destCoord = NavigationCoordinate(lat, lng)
        _uiState.value = _uiState.value.copy(
            destinationPosition = destCoord,
            destinationName = result.display_name,
            searchResults = emptyList(),
            searchQuery = result.display_name
        )

        calculateRealRoute(destCoord)
    }

    fun selectRouteType(type: String) {
        _uiState.value = _uiState.value.copy(selectedRouteType = type)
        recalculateFuel()
    }

    fun calculateRealRoute(targetDest: NavigationCoordinate? = null) {
        val dest = targetDest ?: _uiState.value.destinationPosition ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingRoute = true, errorMessage = null)
            val start = _uiState.value.currentPosition
            val coords = "${start.longitude},${start.latitude};${dest.longitude},${dest.latitude}"

            try {
                val response = OsrmRoutingApi.instance.calculateRoute(coords)
                if (response.isSuccessful && response.body()?.routes?.isNotEmpty() == true) {
                    val primaryRoute = response.body()!!.routes!!.first()

                    val rawCoords = primaryRoute.geometry?.coordinates ?: emptyList()
                    val polyline = rawCoords.mapNotNull { pt ->
                        if (pt.size >= 2) NavigationCoordinate(pt[1], pt[0]) else null
                    }

                    val fDist = (primaryRoute.distance / 1000.0 * 10).toInt() / 10.0
                    val fDur = (primaryRoute.duration / 60.0).toInt()

                    val sDist = (fDist * 1.12 * 10).toInt() / 10.0
                    val sDur = (fDur * 1.25).toInt()
                    val score = RouteScoringEngine.calculateScenicScore(primaryRoute)

                    _uiState.value = _uiState.value.copy(
                        fastestDistanceKm = fDist,
                        fastestDurationMins = fDur,
                        scenicDistanceKm = sDist,
                        scenicDurationMins = sDur,
                        scenicScore = score,
                        routePolyline = polyline,
                        isLoadingRoute = false
                    )

                    recalculateFuel()
                }
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoadingRoute = false,
                    errorMessage = "Unable to connect to OSRM route service."
                )
            }
        }
    }

    fun updateFuelInputs(mileageKmpl: String, fuelPriceInr: String) {
        val m = mileageKmpl.toDoubleOrNull() ?: 40.0
        val p = fuelPriceInr.toDoubleOrNull() ?: 105.0
        _uiState.value = _uiState.value.copy(bikeMileageKmpl = m, fuelPriceInr = p)
        recalculateFuel()
    }

    private fun recalculateFuel() {
        val state = _uiState.value
        val activeDist = if (state.selectedRouteType == "FASTEST") state.fastestDistanceKm else state.scenicDistanceKm
        val reqLitres = activeDist / state.bikeMileageKmpl
        val cost = reqLitres * state.fuelPriceInr

        _uiState.value = state.copy(
            fuelRequiredLitres = (reqLitres * 100).toInt() / 100.0,
            fuelCostInr = (cost * 10).toInt() / 10.0
        )
    }

    override fun onCleared() {
        locationRepository?.stopLocationUpdates()
    }
}
