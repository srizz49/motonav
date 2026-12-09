package com.example.motonav.data.repository

import android.util.Log
import com.example.motonav.data.local.AppDatabase
import com.example.motonav.data.local.DataStoreManager
import com.example.motonav.data.model.Bike
import com.example.motonav.data.model.User
import com.google.firebase.firestore.FirebaseFirestore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await

class ProfileRepository(
    private val dataStoreManager: DataStoreManager? = null
) {

    private val TAG = "MotoNav.ProfileRepo"
    private val gson = Gson()
    private val bikesMutex = Mutex()
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    private val _user = MutableStateFlow(User())
    val user: StateFlow<User> = _user.asStateFlow()

    private val _bikes = MutableStateFlow<List<Bike>>(emptyList())
    val bikes: StateFlow<List<Bike>> = _bikes.asStateFlow()

    private val _isLoadingBikes = MutableStateFlow(false)
    val isLoadingBikes: StateFlow<Boolean> = _isLoadingBikes.asStateFlow()

    init {
        CoroutineScope(Dispatchers.IO).launch {
            if (dataStoreManager == null) return@launch
            dataStoreManager.userIdFlow
                .distinctUntilChanged()
                .collect { userId ->
                val userName = dataStoreManager.userNameFlow.first()
                val userEmail = dataStoreManager.userEmailFlow.first()
                if (userId.isNotBlank()) {
                    _user.value = _user.value.copy(id = userId, name = userName, email = userEmail)
                    loadLocalBikesForUser(userId)
                    refreshProfile(userId)
                    refreshBikes(userId)
                } else {
                    _user.value = User()
                    _bikes.value = emptyList()
                    AppDatabase.setBikes(emptyList())
                }
            }
        }
    }

    private suspend fun resolveUserId(explicitUserId: String): String {
        if (explicitUserId.isNotBlank()) return explicitUserId
        val fromState = _user.value.id
        if (fromState.isNotBlank()) return fromState
        val fromStore = dataStoreManager?.userIdFlow?.first() ?: ""
        if (fromStore.isNotBlank()) return fromStore
        return "guest"
    }

    private suspend fun loadLocalBikesForUser(userId: String) {
        _isLoadingBikes.value = true
        try {
            val json = dataStoreManager?.savedBikesFlowForUser(userId)?.first() ?: ""
            val loaded: List<Bike> = if (json.isNotBlank()) {
                val type = object : TypeToken<List<Bike>>() {}.type
                gson.fromJson<List<Bike>>(json, type) ?: emptyList()
            } else {
                emptyList()
            }
            val scoped = loaded.map { if (it.userId.isBlank()) it.copy(userId = userId) else it }
            _bikes.value = scoped
            AppDatabase.setBikes(scoped)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse local bikes for userId=$userId: ${e.message}")
            _bikes.value = emptyList()
            AppDatabase.setBikes(emptyList())
        } finally {
            _isLoadingBikes.value = false
        }
    }

    private suspend fun persistLocalBikesForUser(userId: String, bikesList: List<Bike>) {
        val json = gson.toJson(bikesList)
        dataStoreManager?.setSavedBikesJsonForUser(userId, json)
    }

    fun setUser(user: User) {
        _user.value = user
    }

    suspend fun refreshProfile(userId: String = _user.value.id) {
        val uid = resolveUserId(userId)
        if (uid == "guest") return
        try {
            val doc = firestore.collection("users").document(uid).get().await()
            if (doc.exists()) {
                _user.value = _user.value.copy(
                    id = uid,
                    name = doc.getString("name") ?: _user.value.name,
                    email = doc.getString("email") ?: _user.value.email,
                    profileImageUri = doc.getString("profileImageUri"),
                    bio = doc.getString("bio") ?: _user.value.bio,
                    memberSince = doc.getString("memberSince") ?: _user.value.memberSince,
                    totalRidesCount = (doc.getLong("totalRidesCount") ?: 0L).toInt(),
                    totalDistanceKm = doc.getDouble("totalDistanceKm") ?: 0.0
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Firestore refreshProfile error: ${e.message}")
        }
    }

    suspend fun refreshBikes(userId: String = _user.value.id) {
        val uid = resolveUserId(userId)
        _isLoadingBikes.value = true
        try {
            loadLocalBikesForUser(uid)
            if (uid != "guest") {
                try {
                    val snapshot = firestore.collection("users")
                        .document(uid)
                        .collection("bikes")
                        .get()
                        .await()

                    val remoteBikes = snapshot.documents.mapNotNull { doc ->
                        val make = doc.getString("make") ?: return@mapNotNull null
                        val model = doc.getString("model") ?: return@mapNotNull null
                        Bike(
                            id = doc.getString("id") ?: doc.id,
                            make = make,
                            model = model,
                            year = doc.getLong("year")?.toInt(),
                            mileageKmpl = doc.getDouble("mileageKmpl") ?: 30.0,
                            fuelTankCapacityLitres = doc.getDouble("fuelTankCapacityLitres") ?: 15.0,
                            engineCc = doc.getLong("engineCc")?.toInt() ?: 350,
                            isDefault = doc.getBoolean("isDefault") ?: false,
                            userId = uid,
                            registrationNumber = doc.getString("registrationNumber") ?: "",
                            imageUri = doc.getString("imageUri") ?: ""
                        )
                    }

                    if (remoteBikes.isNotEmpty()) {
                        bikesMutex.withLock {
                            _bikes.value = remoteBikes
                            AppDatabase.setBikes(remoteBikes)
                            persistLocalBikesForUser(uid, remoteBikes)
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Firestore refreshBikes fallback to local: ${e.message}")
                }
            }
        } finally {
            _isLoadingBikes.value = false
        }
    }

    suspend fun addOrUpdateBike(bike: Bike, userId: String = _user.value.id): Result<Bike> {
        val uid = resolveUserId(userId)
        val scopedBike = bike.copy(userId = uid)

        return try {
            val updatedList = bikesMutex.withLock {
                val current = _bikes.value.toMutableList()
                val existingIdx = current.indexOfFirst { b ->
                    b.id == scopedBike.id ||
                        (scopedBike.registrationNumber.isNotBlank() &&
                            b.registrationNumber.equals(scopedBike.registrationNumber, ignoreCase = true) &&
                            b.make.equals(scopedBike.make, ignoreCase = true) &&
                            b.model.equals(scopedBike.model, ignoreCase = true))
                }
                val finalId = if (existingIdx >= 0) current[existingIdx].id else scopedBike.id
                val shouldBeDefault = scopedBike.isDefault || (current.isEmpty() && existingIdx == -1)
                val normalizedBike = scopedBike.copy(id = finalId, isDefault = shouldBeDefault)

                if (normalizedBike.isDefault) {
                    for (i in current.indices) {
                        current[i] = current[i].copy(isDefault = false)
                    }
                }

                if (existingIdx >= 0) {
                    current[existingIdx] = normalizedBike
                } else {
                    current.add(normalizedBike)
                }

                if (current.isNotEmpty() && current.none { it.isDefault }) {
                    current[0] = current[0].copy(isDefault = true)
                }

                _bikes.value = current
                AppDatabase.setBikes(current)
                persistLocalBikesForUser(uid, current)
                current.toList()
            }

            if (uid != "guest") {
                try {
                    val bikesCol = firestore.collection("users").document(uid).collection("bikes")
                    val batch = firestore.batch()
                    for (b in updatedList) {
                        val data = hashMapOf(
                            "id" to b.id,
                            "userId" to uid,
                            "make" to b.make,
                            "model" to b.model,
                            "year" to b.year,
                            "mileageKmpl" to b.mileageKmpl,
                            "fuelTankCapacityLitres" to b.fuelTankCapacityLitres,
                            "engineCc" to b.engineCc,
                            "isDefault" to b.isDefault,
                            "registrationNumber" to b.registrationNumber,
                            "imageUri" to b.imageUri
                        )
                        batch.set(bikesCol.document(b.id), data)
                    }
                    batch.commit().await()
                } catch (e: Exception) {
                    Log.w(TAG, "Firestore bike save warning: ${e.message}")
                }
            }

            val savedBike = updatedList.first { it.id == scopedBike.id }
            Result.success(savedBike)
        } catch (e: Exception) {
            Log.e(TAG, "Error saving bike: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun addBike(bike: Bike, userId: String = _user.value.id): Result<Bike> {
        return addOrUpdateBike(bike, userId)
    }

    suspend fun deleteBike(bikeId: String, userId: String = _user.value.id): Result<Unit> {
        val uid = resolveUserId(userId)
        return try {
            val remaining = bikesMutex.withLock {
                val updated = _bikes.value.filterNot { it.id == bikeId }.toMutableList()
                if (updated.isNotEmpty() && updated.none { it.isDefault }) {
                    updated[0] = updated[0].copy(isDefault = true)
                }
                _bikes.value = updated
                AppDatabase.setBikes(updated)
                persistLocalBikesForUser(uid, updated)
                updated.toList()
            }

            if (uid != "guest") {
                try {
                    val bikesCol = firestore.collection("users").document(uid).collection("bikes")
                    bikesCol.document(bikeId).delete().await()
                    remaining.firstOrNull { it.isDefault }?.let { def ->
                        bikesCol.document(def.id).update("isDefault", true).await()
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Firestore bike delete warning: ${e.message}")
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting bike: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun setDefaultBike(bikeId: String, userId: String = _user.value.id): Result<Unit> {
        val uid = resolveUserId(userId)
        return try {
            val updatedList = bikesMutex.withLock {
                val updated = _bikes.value.map { it.copy(isDefault = it.id == bikeId) }
                _bikes.value = updated
                AppDatabase.setBikes(updated)
                persistLocalBikesForUser(uid, updated)
                updated
            }
            dataStoreManager?.setDefaultBikeId(bikeId)
            if (uid != "guest") {
                try {
                    val bikesCol = firestore.collection("users").document(uid).collection("bikes")
                    val batch = firestore.batch()
                    for (b in updatedList) {
                        batch.update(bikesCol.document(b.id), "isDefault", b.isDefault)
                    }
                    batch.commit().await()
                } catch (_: Exception) {}
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateUserBio(bio: String, userId: String = _user.value.id) {
        val uid = resolveUserId(userId)
        _user.value = _user.value.copy(bio = bio)
        if (uid != "guest") {
            try {
                firestore.collection("users").document(uid).update("bio", bio).await()
            } catch (_: Exception) {}
        }
    }
}
