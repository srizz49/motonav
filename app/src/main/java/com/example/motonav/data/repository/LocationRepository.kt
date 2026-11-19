package com.example.motonav.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import com.example.motonav.data.model.NavigationCoordinate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class LocationRepository(private val context: Context) : LocationListener {

    private var locationManager: LocationManager? = null

    private val _currentLocation = MutableStateFlow(NavigationCoordinate(18.5204, 73.8567))
    val currentLocation: StateFlow<NavigationCoordinate> = _currentLocation.asStateFlow()

    private val _currentSpeedKmh = MutableStateFlow(0)
    val currentSpeedKmh: StateFlow<Int> = _currentSpeedKmh.asStateFlow()

    private val _currentBearing = MutableStateFlow(0f)
    val currentBearing: StateFlow<Float> = _currentBearing.asStateFlow()

    @SuppressLint("MissingPermission")
    fun startLocationUpdates() {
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
        } catch (_: Exception) {}
    }

    override fun onLocationChanged(location: Location) {
        _currentLocation.value = NavigationCoordinate(location.latitude, location.longitude)
        if (location.hasSpeed()) {
            _currentSpeedKmh.value = (location.speed * 3.6).toInt()
        }
        if (location.hasBearing()) {
            _currentBearing.value = location.bearing
        }
    }

    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    override fun onProviderEnabled(provider: String) {}
    override fun onProviderDisabled(provider: String) {}

    fun stopLocationUpdates() {
        try {
            locationManager?.removeUpdates(this)
        } catch (_: Exception) {}
    }
}
