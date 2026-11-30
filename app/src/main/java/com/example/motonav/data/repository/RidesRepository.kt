package com.example.motonav.data.repository

import com.example.motonav.data.local.AppDatabase
import com.example.motonav.data.local.DataStoreManager
import com.example.motonav.data.model.RideHistory
import com.example.motonav.data.model.RouteType
import com.example.motonav.data.remote.ApiClient
import com.example.motonav.data.remote.MotoNavApiService
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RidesRepository(
    private val dataStoreManager: DataStoreManager? = null,
    private val apiService: MotoNavApiService = ApiClient.apiService
) {

    private val _rideHistory = MutableStateFlow<List<RideHistory>>(AppDatabase.rideHistory.value)
    val rideHistory: StateFlow<List<RideHistory>> = _rideHistory.asStateFlow()
    private val gson = Gson()

    init {
        CoroutineScope(Dispatchers.IO).launch {
            // 1. Load locally saved rides from DataStore
            if (dataStoreManager != null) {
                try {
                    val savedJson = dataStoreManager.savedRidesFlow.first()
                    if (savedJson.isNotBlank()) {
                        val type = object : TypeToken<List<RideHistory>>() {}.type
                        val localRides: List<RideHistory> = gson.fromJson(savedJson, type) ?: emptyList()
                        if (localRides.isNotEmpty()) {
                            AppDatabase.setRideHistory(localRides)
                            _rideHistory.value = localRides
                        }
                    }
                } catch (_: Exception) {}
            }

            // 2. Sync with remote backend if user is logged in
            val currentUserId = dataStoreManager?.userIdFlow?.first() ?: ""
            if (currentUserId.isNotBlank()) {
                refreshRides(currentUserId)
            }
        }
    }

    suspend fun refreshRides(userId: String = "") {
        val resolvedUserId = if (userId.isNotBlank()) userId else (dataStoreManager?.userIdFlow?.first() ?: "")
        if (resolvedUserId.isBlank()) return

        try {
            val response = apiService.getRideHistory(resolvedUserId)
            if (response.isSuccessful && response.body()?.data != null) {
                val rides = response.body()!!.data!!
                _rideHistory.value = rides
                AppDatabase.setRideHistory(rides)
                persistLocally(rides)
            }
        } catch (_: Exception) {}
    }

    private suspend fun persistLocally(rides: List<RideHistory>) {
        if (dataStoreManager != null) {
            try {
                val json = gson.toJson(rides)
                dataStoreManager.setSavedRidesJson(json)
            } catch (_: Exception) {}
        }
    }

    suspend fun saveCompletedRide(
        title: String,
        distanceKm: Double,
        durationMinutes: Int,
        fuelCostInr: Double,
        routeType: RouteType,
        bikeModel: String,
        userId: String = ""
    ): RideHistory {
        val resolvedUserId = if (userId.isNotBlank()) userId else (dataStoreManager?.userIdFlow?.first() ?: "")
        val todayStr = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date())

        val calculatedSpeed = if (durationMinutes > 0) {
            val raw = distanceKm / (durationMinutes / 60.0)
            Math.round(raw * 10) / 10.0
        } else 0.0

        val newRide = RideHistory(
            id = "ride_${System.currentTimeMillis()}",
            title = title,
            date = todayStr,
            distanceKm = Math.round(distanceKm * 10) / 10.0,
            durationMinutes = durationMinutes,
            avgSpeedKmh = calculatedSpeed,
            fuelCostInr = Math.round(fuelCostInr * 10) / 10.0,
            routeType = routeType,
            bikeModel = bikeModel
        )

        AppDatabase.addRideHistory(newRide)
        val updated = AppDatabase.rideHistory.value
        _rideHistory.value = updated
        persistLocally(updated)

        if (resolvedUserId.isNotBlank()) {
            try {
                val body = mapOf(
                    "title" to title,
                    "distanceKm" to distanceKm,
                    "durationMinutes" to durationMinutes,
                    "fuelCostInr" to fuelCostInr,
                    "routeType" to routeType.name,
                    "bikeModel" to bikeModel
                )
                apiService.recordRide(resolvedUserId, body)
                refreshRides(resolvedUserId)
            } catch (_: Exception) {}
        }

        return newRide
    }
}
