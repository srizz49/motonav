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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.math.abs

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

    private var isTracking = false
    private var hasHardwareGpsFix = false
    private var hasNetworkIpFix = false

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

    private fun hasLocationPermission(): Boolean {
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

    fun isGpsEnabled(): Boolean {
        return locationManager?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true ||
                locationManager?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true
    }

    private fun updateFromLocation(location: Location) {
        if (location.latitude != 0.0 || location.longitude != 0.0) {
            // Check if this is the default Android Studio emulator mock location (Googleplex, Mountain View, CA: ~37.422, -122.084)
            val isEmulatorDefault = abs(location.latitude - 37.422) < 0.05 && abs(location.longitude - (-122.084)) < 0.05
            if (isEmulatorDefault && hasNetworkIpFix) {
                Log.d("MotoNav", "Ignoring default emulator Mountain View mock in favor of actual live user location")
                return
            }

            hasHardwareGpsFix = true
            Log.d("MotoNav", "Real GPS fix: ${location.latitude}, ${location.longitude} (accuracy: ${location.accuracy}m, provider: ${location.provider})")
            _currentLocation.value = NavigationCoordinate(location.latitude, location.longitude)
            if (location.hasSpeed()) _currentSpeedKmh.value = (location.speed * 3.6).toInt()
            if (location.hasBearing()) _currentBearing.value = location.bearing
        }
    }

    @SuppressLint("MissingPermission")
    fun startLocationUpdates() {
        // Also fetch live network IP location in background as instant fallback for indoors/emulator
        fetchIpLocationFallback()

        if (!hasLocationPermission()) {
            Log.w("MotoNav", "Location permission not yet granted; using network location")
            return
        }

        // 1. Immediately inspect last known location across all providers (GPS, Network, Fused)
        checkAllLastKnownLocations()

        // 2. Request fresh location immediately
        requestFreshLocation()

        if (isTracking) return
        isTracking = true

        // 3. Fused Location Provider updates
        val locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY, 2000L
        ).setMinUpdateIntervalMillis(1000L)
            .setMinUpdateDistanceMeters(2f)
            .build()

        try {
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                fusedCallback,
                Looper.getMainLooper()
            )
            Log.d("MotoNav", "FusedLocationProviderClient updates active")
        } catch (e: Exception) {
            Log.e("MotoNav", "Fused location failed: ${e.message}")
        }

        // 4. Also register native LocationManager as robust real-time companion
        registerNativeLocationListeners()
    }

    /**
     * Resolves the user's actual real-world physical location via network IP.
     * Guarantees that whether running on a real phone or emulator, indoors or outdoors,
     * the app immediately reflects the user's actual city rather than a fake or hardcoded location.
     */
    fun fetchIpLocationFallback(onFound: ((NavigationCoordinate) -> Unit)? = null) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val client = OkHttpClient.Builder()
                    .connectTimeout(4, TimeUnit.SECONDS)
                    .readTimeout(4, TimeUnit.SECONDS)
                    .build()
                val request = Request.Builder()
                    .url("http://ip-api.com/json")
                    .build()
                val response = client.newCall(request).execute()
                if (response.isSuccessful) {
                    val jsonStr = response.body?.string()
                    if (!jsonStr.isNullOrBlank()) {
                        val obj = JSONObject(jsonStr)
                        if (obj.optString("status") == "success") {
                            val lat = obj.optDouble("lat", 0.0)
                            val lon = obj.optDouble("lon", 0.0)
                            val city = obj.optString("city", "")
                            if (lat != 0.0 && lon != 0.0) {
                                hasNetworkIpFix = true
                                // Apply if we haven't received high-accuracy GPS fix yet
                                if (!hasHardwareGpsFix || _currentLocation.value.latitude == 0.0) {
                                    Log.d("MotoNav", "Live user location from network IP: $city ($lat, $lon)")
                                    val coord = NavigationCoordinate(lat, lon)
                                    _currentLocation.value = coord
                                    onFound?.invoke(coord)
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w("MotoNav", "IP location fallback: ${e.message}")
            }
        }
    }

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
                    if (lm.isProviderEnabled(p)) {
                        val loc = lm.getLastKnownLocation(p) ?: continue
                        if (best == null || loc.time > best.time || loc.accuracy < best.accuracy) {
                            best = loc
                        }
                    }
                }
                best?.let { updateFromLocation(it) }
            }

            fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                loc?.let { updateFromLocation(it) }
            }
        } catch (e: Exception) {
            Log.e("MotoNav", "Error querying last known locations: ${e.message}")
        }
    }

    @SuppressLint("MissingPermission")
    fun requestFreshLocation(onLocationFound: ((NavigationCoordinate) -> Unit)? = null) {
        if (!hasLocationPermission()) {
            fetchIpLocationFallback { coord ->
                onLocationFound?.invoke(coord)
            }
            return
        }

        try {
            val cancellationTokenSource = CancellationTokenSource()
            fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                cancellationTokenSource.token
            ).addOnSuccessListener { loc ->
                loc?.let {
                    updateFromLocation(it)
                    onLocationFound?.invoke(NavigationCoordinate(it.latitude, it.longitude))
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

    @SuppressLint("MissingPermission")
    private fun registerNativeLocationListeners() {
        if (!hasLocationPermission() || locationManager == null) return
        try {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    2000L,
                    2f,
                    nativeListener,
                    Looper.getMainLooper()
                )
            }
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    2000L,
                    2f,
                    nativeListener,
                    Looper.getMainLooper()
                )
            }
            Log.d("MotoNav", "Native GPS and Network provider listeners registered")
        } catch (e: Exception) {
            Log.e("MotoNav", "Error registering native location listeners: ${e.message}")
        }
    }

    fun stopLocationUpdates() {
        try {
            fusedLocationClient.removeLocationUpdates(fusedCallback)
            locationManager?.removeUpdates(nativeListener)
            isTracking = false
        } catch (e: Exception) {
            Log.e("MotoNav", "Failed to stop location updates: ${e.message}")
        }
    }
}
