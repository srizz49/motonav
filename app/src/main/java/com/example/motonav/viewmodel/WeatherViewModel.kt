package com.example.motonav.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motonav.data.model.WeatherData
import com.example.motonav.data.repository.WeatherRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class WeatherUiState(
    val activeTab: String = "MY_LOCATION", // MY_LOCATION vs DESTINATION
    val myLocationWeather: WeatherData = WeatherData(locationName = "My Location (GPS)", latitude = 18.5204, longitude = 73.8567),
    val destinationWeather: WeatherData = WeatherData(locationName = "Yercaud Destination", latitude = 11.7753, longitude = 78.2093),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class WeatherViewModel(
    private val weatherRepository: WeatherRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(WeatherUiState())
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    init {
        refreshWeather()
    }

    fun selectTab(tab: String) {
        _uiState.value = _uiState.value.copy(activeTab = tab)
    }

    fun refreshWeather() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            val current = _uiState.value
            val locW = weatherRepository.fetchWeatherForLocation(
                lat = current.myLocationWeather.latitude,
                lng = current.myLocationWeather.longitude,
                locationName = current.myLocationWeather.locationName,
                isDestination = false
            )
            val destW = weatherRepository.fetchWeatherForLocation(
                lat = current.destinationWeather.latitude,
                lng = current.destinationWeather.longitude,
                locationName = current.destinationWeather.locationName,
                isDestination = true
            )

            _uiState.value = _uiState.value.copy(
                myLocationWeather = locW,
                destinationWeather = destW,
                isLoading = false
            )
        }
    }

    fun updateGpsLocation(lat: Double, lng: Double, name: String = "Current Location") {
        viewModelScope.launch {
            val locW = weatherRepository.fetchWeatherForLocation(lat, lng, name, isDestination = false)
            _uiState.value = _uiState.value.copy(myLocationWeather = locW)
        }
    }
}
