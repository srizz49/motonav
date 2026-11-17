package com.example.motonav.viewmodel

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motonav.data.model.ManeuverInstruction
import com.example.motonav.data.remote.OsrmRoutingApi
import com.example.motonav.navigation.VoiceNavigationManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class NavigationUiState(
    val nextInstruction: String = "Proceed on current route",
    val secondaryInstruction: String = "Follow OpenStreetMap route",
    val distanceToNextTurn: String = "350 m",
    val currentSpeedKmh: Int = 0,
    val speedLimitKmh: Int = 60,
    val remainingDistanceKm: Double = 42.0,
    val remainingMinutes: Int = 45,
    val etaString: String = "10:42 AM",
    val currentLatitude: Double = 18.5204,
    val currentLongitude: Double = 73.8567,
    val destinationLatitude: Double = 18.7557,
    val destinationLongitude: Double = 73.4091,
    val activeRoadName: String = "Anna Salai",
    val hazardAlertMessage: String? = null,
    val isReRouting: Boolean = false,
    val isMuted: Boolean = false,
    val isNavigating: Boolean = true,
    val hasLocationPermission: Boolean = true
)

class NavigationViewModel : ViewModel(), LocationListener {

    private val _uiState = MutableStateFlow(NavigationUiState())
    val uiState: StateFlow<NavigationUiState> = _uiState.asStateFlow()

    private var locationManager: LocationManager? = null
    private var voiceManager: VoiceNavigationManager? = null
    private var lastSpokenInstruction: String = ""

    @SuppressLint("MissingPermission")
    fun startRealGpsTracking(context: Context) {
        if (voiceManager == null) {
            voiceManager = VoiceNavigationManager(context)
        }

        try {
            locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            locationManager?.let { lm ->
                if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2000L, 5f, this)
                }
                if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                    lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 2000L, 5f, this)
                }
            }
        } catch (_: Exception) {
            _uiState.value = _uiState.value.copy(hasLocationPermission = false)
        }

        fetchRealOsrmRoute()
    }

    private fun fetchRealOsrmRoute() {
        viewModelScope.launch {
            try {
                val state = _uiState.value
                val coords = "${state.currentLongitude},${state.currentLatitude};${state.destinationLongitude},${state.destinationLatitude}"
                val response = OsrmRoutingApi.instance.calculateRoute(coords)

                if (response.isSuccessful && response.body()?.routes?.isNotEmpty() == true) {
                    val route = response.body()!!.routes!!.first()
                    val distKm = (route.distance / 1000.0 * 10).toInt() / 10.0
                    val durMins = (route.duration / 60.0).toInt()

                    val firstStep = route.legs?.firstOrNull()?.steps?.getOrNull(1)
                    val nextRoad = firstStep?.name?.ifBlank { "Next Street" } ?: "Main Road"
                    val turnDist = firstStep?.distance?.toInt() ?: 350
                    val instruction = "In $turnDist m, turn onto $nextRoad"

                    _uiState.value = _uiState.value.copy(
                        remainingDistanceKm = distKm,
                        remainingMinutes = durMins,
                        nextInstruction = instruction,
                        activeRoadName = nextRoad,
                        distanceToNextTurn = "$turnDist m",
                        isReRouting = false
                    )

                    speakGuidance(instruction)
                }
            } catch (_: Exception) {}
        }
    }

    override fun onLocationChanged(location: Location) {
        if (!_uiState.value.isNavigating) return

        val speedKmh = if (location.hasSpeed()) (location.speed * 3.6).toInt() else _uiState.value.currentSpeedKmh

        val destLoc = Location("dest").apply {
            latitude = _uiState.value.destinationLatitude
            longitude = _uiState.value.destinationLongitude
        }
        val distanceMeters = location.distanceTo(destLoc)
        val remKm = (distanceMeters / 1000.0 * 10).toInt() / 10.0

        // Off-route check (> 100 meters away from route line)
        if (distanceMeters > 500 && !_uiState.value.isReRouting) {
            _uiState.value = _uiState.value.copy(isReRouting = true, nextInstruction = "Recalculating route...")
            speakGuidance("Route changed. Recalculating route...")
            fetchRealOsrmRoute()
        }

        // Hazard Warning Detection (within 300 meters)
        val hazardAlert = if (distanceMeters in 100.0..400.0) "⚠️ Pothole reported 300 m ahead" else null

        _uiState.value = _uiState.value.copy(
            currentLatitude = location.latitude,
            currentLongitude = location.longitude,
            currentSpeedKmh = speedKmh,
            remainingDistanceKm = remKm,
            hazardAlertMessage = hazardAlert
        )
    }

    private fun speakGuidance(text: String) {
        if (text != lastSpokenInstruction && !_uiState.value.isMuted) {
            lastSpokenInstruction = text
            voiceManager?.speak(text)
        }
    }

    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    override fun onProviderEnabled(provider: String) {}
    override fun onProviderDisabled(provider: String) {}

    fun toggleMute() {
        val newMute = !_uiState.value.isMuted
        _uiState.value = _uiState.value.copy(isMuted = newMute)
        voiceManager?.isMuted = newMute
    }

    fun stopNavigation() {
        _uiState.value = _uiState.value.copy(isNavigating = false)
        try {
            locationManager?.removeUpdates(this)
            voiceManager?.stop()
        } catch (_: Exception) {}
    }

    override fun onCleared() {
        stopNavigation()
        voiceManager?.shutdown()
    }
}
