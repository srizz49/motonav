package com.example.motonav.viewmodel

import android.content.Context
import android.location.Location
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motonav.data.model.WeatherData
import com.example.motonav.data.repository.LocationRepository
import com.example.motonav.data.repository.WeatherRepository
import com.example.motonav.di.AppModule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class WeatherUiState(
    val activeTab: String = "MY_LOCATION", // MY_LOCATION vs DESTINATION
    val myLocationWeather: WeatherData = WeatherData(locationName = "Acquiring live location..."),
    val destinationWeather: WeatherData = WeatherData(locationName = "No Destination Set"),
    val hasGpsLocation: Boolean = false,
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

class WeatherViewModel(
    private val weatherRepository: WeatherRepository = AppModule.weatherRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(WeatherUiState())
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private var locationRepository: LocationRepository? = null
    private var lastFetchedGpsLat = 0.0
    private var lastFetchedGpsLng = 0.0

    fun selectTab(tab: String) {
        _uiState.value = _uiState.value.copy(activeTab = tab)
    }

    fun initLocation(context: Context) {
        if (locationRepository == null) {
            val repo = LocationRepository(context.applicationContext)
            locationRepository = repo
            repo.startLocationUpdates()

            viewModelScope.launch {
                repo.currentLocation.collect { loc ->
                    if (loc.latitude != 0.0 || loc.longitude != 0.0) {
                        val distanceMoved = FloatArray(1)
                        Location.distanceBetween(
                            lastFetchedGpsLat, lastFetchedGpsLng,
                            loc.latitude, loc.longitude,
                            distanceMoved
                        )
                        // Fetch weather if first fix or moved more than 300 meters
                        if (lastFetchedGpsLat == 0.0 || distanceMoved[0] > 300f) {
                            Log.d("WeatherVM", "Live coordinates updated: ${loc.latitude}, ${loc.longitude}")
                            updateWeatherForGps(loc.latitude, loc.longitude)
                        }
                    }
                }
            }
        } else {
            locationRepository?.startLocationUpdates()
            locationRepository?.requestFreshLocation { loc ->
                updateWeatherForGps(loc.latitude, loc.longitude)
            }
        }
    }

    fun syncWithMap(mapViewModel: MapViewModel) {
        val mapState = mapViewModel.uiState.value
        if (mapState.hasRealLocation && (mapState.currentPosition.latitude != 0.0 || mapState.currentPosition.longitude != 0.0)) {
            updateWeatherForGps(mapState.currentPosition.latitude, mapState.currentPosition.longitude)
        }

        val dest = mapState.destinationPosition
        if (dest != null && (dest.latitude != 0.0 || dest.longitude != 0.0)) {
            viewModelScope.launch {
                val destW = weatherRepository.fetchWeatherForLocation(
                    lat = dest.latitude,
                    lng = dest.longitude,
                    locationName = mapState.destinationName.take(50).ifBlank { "Destination" },
                    isDestination = true
                )
                _uiState.value = _uiState.value.copy(destinationWeather = destW)
            }
        }
    }

    private fun updateWeatherForGps(lat: Double, lng: Double) {
        lastFetchedGpsLat = lat
        lastFetchedGpsLng = lng

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, hasGpsLocation = true)
            val w = weatherRepository.fetchWeatherForLocation(
                lat = lat,
                lng = lng,
                locationName = null, // Trigger reverse geocoding to actual live locality
                isDestination = false
            )
            _uiState.value = _uiState.value.copy(
                myLocationWeather = w,
                isLoading = false
            )
        }
    }

    fun refreshWeather() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val current = _uiState.value

            if (current.myLocationWeather.latitude != 0.0 && current.myLocationWeather.longitude != 0.0) {
                val locW = weatherRepository.fetchWeatherForLocation(
                    lat = current.myLocationWeather.latitude,
                    lng = current.myLocationWeather.longitude,
                    locationName = null, // re-verify name
                    isDestination = false
                )
                _uiState.value = _uiState.value.copy(myLocationWeather = locW, isLoading = false)
            } else {
                locationRepository?.requestFreshLocation { loc ->
                    updateWeatherForGps(loc.latitude, loc.longitude)
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        locationRepository?.stopLocationUpdates()
    }
}
