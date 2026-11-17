package com.example.motonav.data.repository

import com.example.motonav.data.local.AppDatabase
import com.example.motonav.data.local.DataStoreManager
import com.example.motonav.data.model.ScenicPlace
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ExploreRepository(
    private val dataStoreManager: DataStoreManager? = null
) {

    private val _scenicPlaces = MutableStateFlow<List<ScenicPlace>>(AppDatabase.scenicPlaces.value)
    val scenicPlaces: StateFlow<List<ScenicPlace>> = _scenicPlaces.asStateFlow()

    fun refreshPlaces(userId: String = "", category: String = "All", query: String = "") {
        _scenicPlaces.value = AppDatabase.scenicPlaces.value
    }

    fun getPlaceById(id: String): ScenicPlace? {
        return scenicPlaces.value.find { it.id == id }
    }

    fun toggleSavePlace(placeId: String, userId: String = "") {
        AppDatabase.toggleSavePlace(placeId)
        _scenicPlaces.value = _scenicPlaces.value.map {
            if (it.id == placeId) it.copy(isSaved = !it.isSaved) else it
        }
    }
}
