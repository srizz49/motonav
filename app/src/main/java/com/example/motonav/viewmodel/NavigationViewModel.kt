package com.example.motonav.viewmodel

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.max

data class NavigationUiState(
    val nextInstruction: String = "Proceed on current route",
    val secondaryInstruction: String = "Follow live GPS route",
    val distanceToNextTurn: String = "150 m",
    val currentSpeedKmh: Int = 0,
    val speedLimitKmh: Int = 60,
    val remainingDistanceKm: Double = 142.5,
    val remainingMinutes: Int = 120,
    val etaString: String = "12:30 PM",
    val currentLatitude: Double = 18.5204,
    val currentLongitude: Double = 73.8567,
    val destinationLatitude: Double = 18.7557,
    val destinationLongitude: Double = 73.4091,
    val isReRouting: Boolean = false,
    val isMuted: Boolean = false,
    val isNavigating: Boolean = true,
    val hasLocationPermission: Boolean = true
)

class NavigationViewModel : ViewModel(), LocationListener {

    private val _uiState = MutableStateFlow(NavigationUiState())
    val uiState: StateFlow<NavigationUiState> = _uiState.asStateFlow()

    private var locationManager: LocationManager? = null

    @SuppressLint("MissingPermission")
    fun startRealGpsTracking(context: Context) {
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
    }

    override fun onLocationChanged(location: Location) {
        if (!_uiState.value.isNavigating) return

        val speedKmh = if (location.hasSpeed()) (location.speed * 3.6).toInt() else _uiState.value.currentSpeedKmh

        // Calculate actual real GPS distance to destination
        val destLoc = Location("dest").apply {
            latitude = _uiState.value.destinationLatitude
            longitude = _uiState.value.destinationLongitude
        }
        val distanceMeters = location.distanceTo(destLoc)
        val remKm = (distanceMeters / 1000.0 * 10).toInt() / 10.0
        val effectiveSpeed = max(30, speedKmh)
        val remMins = ((remKm / (effectiveSpeed / 60.0))).toInt()

        _uiState.value = _uiState.value.copy(
            currentLatitude = location.latitude,
            currentLongitude = location.longitude,
            currentSpeedKmh = speedKmh,
            remainingDistanceKm = remKm,
            remainingMinutes = remMins,
            distanceToNextTurn = if (distanceMeters < 500) "${distanceMeters.toInt()} m" else "${(distanceMeters / 1000.0 * 10).toInt() / 10.0} km"
        )
    }

    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    override fun onProviderEnabled(provider: String) {}
    override fun onProviderDisabled(provider: String) {}

    fun toggleMute() {
        _uiState.value = _uiState.value.copy(isMuted = !_uiState.value.isMuted)
    }

    fun stopNavigation() {
        _uiState.value = _uiState.value.copy(isNavigating = false)
        try {
            locationManager?.removeUpdates(this)
        } catch (_: Exception) {}
    }

    override fun onCleared() {
        super.onCleared()
        stopNavigation()
    }
}
