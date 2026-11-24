package com.example.motonav.data.repository

import com.example.motonav.data.model.MapMarkerModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MarkerRepository {

    private val _markers = MutableStateFlow<List<MapMarkerModel>>(emptyList())
    val markers: StateFlow<List<MapMarkerModel>> = _markers.asStateFlow()

    fun addMarker(marker: MapMarkerModel) {
        _markers.value = _markers.value + marker
    }

    fun removeMarker(id: String) {
        _markers.value = _markers.value.filter { it.id != id }
    }

    fun clearMarkers() {
        _markers.value = emptyList()
    }
}
