package com.example.motonav.data.repository

import android.util.Log
import com.example.motonav.data.local.AppDatabase
import com.example.motonav.data.local.DataStoreManager
import com.example.motonav.data.model.RideHistory
import com.example.motonav.data.model.RouteType
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RidesRepository(
    private val dataStoreManager: DataStoreManager? = null
) {

    private val TAG = "MotoNav.RidesRepo"
    private val _rideHistory = MutableStateFlow<List<RideHistory>>(AppDatabase.rideHistory.value)
    val rideHistory: StateFlow<List<RideHistory>> = _rideHistory.asStateFlow()
    private val gson = Gson()
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    init {
        CoroutineScope(Dispatchers.IO).launch {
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

                dataStoreManager.userIdFlow.collect { uid ->
                    if (uid.isNotBlank()) {
                        refreshRides(uid)
                    } else {
                        AppDatabase.setRideHistory(emptyList())
                        _rideHistory.value = emptyList()
                    }
                }
            }
        }
    }

    suspend fun refreshRides(userId: String = "") {
        val resolvedUserId = if (userId.isNotBlank()) userId else (dataStoreManager?.userIdFlow?.first() ?: "")
        if (resolvedUserId.isBlank()) return

        try {
            val snapshot = firestore.collection("users")
                .document(resolvedUserId)
                .collection("rides")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .await()

            val rides = snapshot.documents.mapNotNull { doc ->
                val title = doc.getString("title") ?: return@mapNotNull null
                val typeStr = doc.getString("routeType") ?: "FASTEST"
                val routeType = try { RouteType.valueOf(typeStr) } catch (_: Exception) { RouteType.FASTEST }
                RideHistory(
                    id = doc.getString("id") ?: doc.id,
                    title = title,
                    date = doc.getString("date") ?: "",
                    distanceKm = doc.getDouble("distanceKm") ?: 0.0,
                    durationMinutes = doc.getLong("durationMinutes")?.toInt() ?: 0,
                    avgSpeedKmh = doc.getDouble("avgSpeedKmh") ?: 0.0,
                    fuelCostInr = doc.getDouble("fuelCostInr") ?: 0.0,
                    routeType = routeType,
                    bikeModel = doc.getString("bikeModel") ?: "Motorcycle"
                )
            }

            if (rides.isNotEmpty()) {
                _rideHistory.value = rides
                AppDatabase.setRideHistory(rides)
                persistLocally(rides)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Firestore refreshRides warning: ${e.message}")
        }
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

        val nowMs = System.currentTimeMillis()
        val newRide = RideHistory(
            id = "ride_$nowMs",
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
                val rideMap = hashMapOf(
                    "id" to newRide.id,
                    "title" to newRide.title,
                    "date" to newRide.date,
                    "distanceKm" to newRide.distanceKm,
                    "durationMinutes" to newRide.durationMinutes,
                    "avgSpeedKmh" to newRide.avgSpeedKmh,
                    "fuelCostInr" to newRide.fuelCostInr,
                    "routeType" to newRide.routeType.name,
                    "bikeModel" to newRide.bikeModel,
                    "createdAt" to nowMs
                )
                firestore.collection("users")
                    .document(resolvedUserId)
                    .collection("rides")
                    .document(newRide.id)
                    .set(rideMap)
                    .await()
            } catch (e: Exception) {
                Log.w(TAG, "Firestore saveCompletedRide warning: ${e.message}")
            }
        }

        return newRide
    }
}
