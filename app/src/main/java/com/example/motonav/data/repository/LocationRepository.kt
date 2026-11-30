package com.example.motonav.data.repository

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.motonav.data.model.NavigationCoordinate
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class LocationRepository(private val context: Context) {

    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    private val locationManager: LocationManager? =
        context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    private val _currentLocation = MutableStateFlow(NavigationCoordinate(0.0, 0.0))
    val currentLocation: StateFlow<NavigationCoordinate> = _currentLocation.asStateFlow()

    private val _currentSpeedKmh = MutableStateFlow(0)
    val currentSpeedKmh: StateFlow<Int> = _currentSpeedKmh.asStateFlow()

    private val _currentBearing = MutableStateFlow(0f)
    val currentBearing: StateFlow<Float> = _currentBearing.asStateFlow()

    private val _hasGpsFix = MutableStateFlow(false)
    val hasGpsFix: StateFlow<Boolean> = _hasGpsFix.asStateFlow()

    private var isTracking = false

    private val fusedCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            result.lastLocation?.let { location ->
                updateFromLocation(location)
            }
        }
    }

    private val nativeListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            updateFromLocation(location)
        }
        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
    }

    /**
     * Checks whether runtime location permissions (FINE or COARSE) are granted.
     */
    fun hasLocationPermission(): Boolean {
        val finePermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarsePermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return finePermission || coarsePermission
    }

    /**
     * Checks whether the device hardware Location/GPS services are enabled.
     */
    fun isLocationServicesEnabled(): Boolean {
        return try {
            val lm = locationManager ?: return false
            val isGpsEnabled = lm.isProviderEnabled(LocationManager.GPS_PROVIDER)
            val isNetworkEnabled = lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            isGpsEnabled || isNetworkEnabled
        } catch (e: Exception) {
            Log.e("MotoNav", "Error checking location services enabled: ${e.message}")
            false
        }
    }

    @Deprecated("Use isLocationServicesEnabled instead", ReplaceWith("isLocationServicesEnabled()"))
    fun isGpsEnabled(): Boolean = isLocationServicesEnabled()

    /**
     * Central location processor for all Android location updates (Fused + Native).
     * Dispatches genuine device coordinates, speed, and heading.
     */
    private fun updateFromLocation(location: Location) {
        if (location.latitude != 0.0 || location.longitude != 0.0) {
            _hasGpsFix.value = true
            _currentLocation.value = NavigationCoordinate(location.latitude, location.longitude)
            if (location.hasSpeed()) {
                _currentSpeedKmh.value = (location.speed * 3.6).toInt()
            }
            if (location.hasBearing()) {
                _currentBearing.value = location.bearing
            }

            Log.d(
                "MotoNav Location Update",
                "Lat: ${location.latitude}, Lng: ${location.longitude}, Accuracy: ${location.accuracy}m, Provider: ${location.provider}, Timestamp: ${location.time}"
            )
        }
    }

    /**
     * Starts continuous location updates via FusedLocationProviderClient and native LocationManager.
     */
    @SuppressLint("MissingPermission")
    fun startLocationUpdates() {
        if (!hasLocationPermission()) {
            Log.w("MotoNav", "Location permission not granted. Cannot start location updates.")
            return
        }

        // 1. Immediately inspect last known location from all hardware providers
        checkAllLastKnownLocations()

        // 2. Request a fresh high-accuracy location fix immediately
        requestFreshLocation()

        if (isTracking) return
        isTracking = true

        // 3. Setup high-accuracy fused location updates
        val locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY, 2000L
        ).setMinUpdateIntervalMillis(1000L)
            .setMinUpdateDistanceMeters(1f)
            .build()

        try {
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                fusedCallback,
                Looper.getMainLooper()
            )
            Log.d("MotoNav", "FusedLocationProviderClient updates active")
        } catch (e: Exception) {
            Log.e("MotoNav", "Fused location updates registration failed: ${e.message}")
        }

        // 4. Also register native LocationManager for robustness
        registerNativeLocationListeners()
    }

    /**
     * Queries last known location across GPS, Network, Passive, and Fused providers.
     */
    @SuppressLint("MissingPermission")
    private fun checkAllLastKnownLocations() {
        if (!hasLocationPermission()) return
        try {
            locationManager?.let { lm ->
                val providers = listOf(
                    LocationManager.GPS_PROVIDER,
                    LocationManager.NETWORK_PROVIDER,
                    LocationManager.PASSIVE_PROVIDER
                )
                var best: Location? = null
                for (p in providers) {
                    try {
                        if (lm.isProviderEnabled(p)) {
                            val loc = lm.getLastKnownLocation(p) ?: continue
                            if (best == null || loc.time > best.time || loc.accuracy < best.accuracy) {
                                best = loc
                            }
                        }
                    } catch (_: Exception) {}
                }
                best?.let { updateFromLocation(it) }
            }

            fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                loc?.let { updateFromLocation(it) }
            }
        } catch (e: Exception) {
            Log.e("MotoNav", "Error checking last known locations: ${e.message}")
        }
    }

    /**
     * Obtains a fresh/high-accuracy location immediately from FusedLocationProviderClient.
     */
    @SuppressLint("MissingPermission")
    fun requestFreshLocation(onLocationFound: ((NavigationCoordinate) -> Unit)? = null) {
        if (!hasLocationPermission()) {
            Log.w("MotoNav", "Cannot request fresh location without permission.")
            return
        }

        try {
            val cancellationTokenSource = CancellationTokenSource()
            fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                cancellationTokenSource.token
            ).addOnSuccessListener { loc ->
                if (loc != null) {
                    updateFromLocation(loc)
                    onLocationFound?.invoke(NavigationCoordinate(loc.latitude, loc.longitude))
                } else {
                    Log.d("MotoNav", "getCurrentLocation returned null, querying last known")
                    checkAllLastKnownLocations()
                }
            }.addOnFailureListener { e ->
                Log.w("MotoNav", "Fused getCurrentLocation failed: ${e.message}")
                checkAllLastKnownLocations()
            }
        } catch (e: Exception) {
            Log.e("MotoNav", "Error requesting fresh location: ${e.message}")
            checkAllLastKnownLocations()
        }
    }

    /**
     * Registers native LocationManager listeners as redundant fallback.
     */
    @SuppressLint("MissingPermission")
    private fun registerNativeLocationListeners() {
        if (!hasLocationPermission() || locationManager == null) return
        try {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    2000L,
                    1f,
                    nativeListener,
                    Looper.getMainLooper()
                )
            }
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    2000L,
                    1f,
                    nativeListener,
                    Looper.getMainLooper()
                )
            }
            Log.d("MotoNav", "Native GPS and Network provider listeners registered")
        } catch (e: Exception) {
            Log.e("MotoNav", "Error registering native location listeners: ${e.message}")
        }
    }

    /**
     * Unregisters location listeners to conserve battery when inactive.
     */
    fun stopLocationUpdates() {
        try {
            fusedLocationClient.removeLocationUpdates(fusedCallback)
            locationManager?.removeUpdates(nativeListener)
            isTracking = false
            Log.d("MotoNav", "Location updates stopped")
        } catch (e: Exception) {
            Log.e("MotoNav", "Failed to stop location updates: ${e.message}")
        }
    }
}
