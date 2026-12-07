package com.example.motonav.data.repository

import android.util.Log
import com.example.motonav.data.local.AppDatabase
import com.example.motonav.data.local.DataStoreManager
import com.example.motonav.data.model.Bike
import com.example.motonav.data.model.User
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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class ProfileRepository(
    private val dataStoreManager: DataStoreManager? = null,
    private val apiService: MotoNavApiService = ApiClient.apiService
) {

    private val TAG = "MotoNav.ProfileRepo"
    private val gson = Gson()
    private val bikesMutex = Mutex()

    private val _user = MutableStateFlow(User())
    val user: StateFlow<User> = _user.asStateFlow()

    private val _bikes = MutableStateFlow<List<Bike>>(emptyList())
    val bikes: StateFlow<List<Bike>> = _bikes.asStateFlow()

    private val _isLoadingBikes = MutableStateFlow(false)
    val isLoadingBikes: StateFlow<Boolean> = _isLoadingBikes.asStateFlow()

    init {
        CoroutineScope(Dispatchers.IO).launch {
            if (dataStoreManager == null) return@launch
            dataStoreManager.userIdFlow.collect { userId ->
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
            Log.d(TAG, "Loaded ${scoped.size} local bikes for userId=$userId")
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
        Log.d(TAG, "Persisted ${bikesList.size} bikes for userId=$userId")
    }

    fun setUser(user: User) {
        _user.value = user
    }

    suspend fun refreshProfile(userId: String = _user.value.id) {
        val uid = resolveUserId(userId)
        if (uid == "guest") return
        try {
            val response = apiService.getProfile(uid)
            if (response.isSuccessful && response.body()?.data != null) {
                _user.value = response.body()!!.data!!
            }
        } catch (_: Exception) {}
    }

    suspend fun refreshBikes(userId: String = _user.value.id) {
        val uid = resolveUserId(userId)
        _isLoadingBikes.value = true
        try {
            loadLocalBikesForUser(uid)
            if (uid != "guest") {
                try {
                    val response = apiService.getBikes(uid)
                    if (response.isSuccessful && response.body()?.data != null) {
                        val remoteBikes = response.body()!!.data!!.map { it.copy(userId = uid) }
                        if (remoteBikes.isNotEmpty()) {
                            bikesMutex.withLock {
                                // Merge local and remote by id, preferring local details like imageUri/registration
                                val localById = _bikes.value.associateBy { it.id }
                                val merged = (remoteBikes.map { remote ->
                                    val local = localById[remote.id]
                                    if (local != null) {
                                        remote.copy(
                                            registrationNumber = remote.registrationNumber.ifBlank { local.registrationNumber },
                                            imageUri = remote.imageUri.ifBlank { local.imageUri }
                                        )
                                    } else remote
                                } + _bikes.value.filter { l -> remoteBikes.none { r -> r.id == l.id } })
                                _bikes.value = merged
                                AppDatabase.setBikes(merged)
                                persistLocalBikesForUser(uid, merged)
                            }
                        }
                    }
                } catch (_: Exception) {
                    // Offline or local server unreachable: local DataStore remains source of truth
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
            val finalBike = bikesMutex.withLock {
                val current = _bikes.value.toMutableList()
                val existingIdx = current.indexOfFirst { it.id == scopedBike.id }
                val shouldBeDefault = scopedBike.isDefault || (current.isEmpty() && existingIdx == -1)
                val normalizedBike = scopedBike.copy(isDefault = shouldBeDefault)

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

                // Guarantee at least one default bike if list is non-empty
                if (current.isNotEmpty() && current.none { it.isDefault }) {
                    current[0] = current[0].copy(isDefault = true)
                }

                _bikes.value = current
                AppDatabase.setBikes(current)
                persistLocalBikesForUser(uid, current)
                normalizedBike
            }

            if (uid != "guest") {
                try {
                    apiService.addBike(uid, finalBike)
                } catch (_: Exception) {}
            }
            Result.success(finalBike)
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
            bikesMutex.withLock {
                val updated = _bikes.value.filterNot { it.id == bikeId }.toMutableList()
                if (updated.isNotEmpty() && updated.none { it.isDefault }) {
                    updated[0] = updated[0].copy(isDefault = true)
                }
                _bikes.value = updated
                AppDatabase.setBikes(updated)
                persistLocalBikesForUser(uid, updated)
            }

            if (uid != "guest") {
                try {
                    apiService.deleteBike(uid, bikeId)
                } catch (_: Exception) {}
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
            bikesMutex.withLock {
                val updated = _bikes.value.map { it.copy(isDefault = it.id == bikeId) }
                _bikes.value = updated
                AppDatabase.setBikes(updated)
                persistLocalBikesForUser(uid, updated)
            }
            dataStoreManager?.setDefaultBikeId(bikeId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateUserBio(bio: String, userId: String = _user.value.id) {
        val uid = resolveUserId(userId)
        _user.value = _user.value.copy(bio = bio)
        try {
            apiService.updateProfile(mapOf("id" to uid, "bio" to bio))
        } catch (_: Exception) {}
    }
}
