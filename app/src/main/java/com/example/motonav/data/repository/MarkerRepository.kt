package com.example.motonav.data.repository

import com.example.motonav.data.model.MapMarkerModel
import com.example.motonav.data.model.MarkerType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MarkerRepository {

    private val defaultMarkers = listOf(
        MapMarkerModel("m_1", "⚠️ Pothole & Accident Hazard", MarkerType.ACCIDENT, 18.5250, 73.8580, "Caution: Deep pothole on outer lane"),
        MapMarkerModel("m_2", "🌄 Lonavala Scenic Viewpoint", MarkerType.SCENIC_PLACE, 18.7557, 73.4091, "Panoramic valley vista"),
        MapMarkerModel("m_3", "⛽ Shell Express Station", MarkerType.FUEL_STATION, 18.5300, 73.8620, "Open 24/7 • Free Air & Water")
    )

    private val _markers = MutableStateFlow(defaultMarkers)
    val markers: StateFlow<List<MapMarkerModel>> = _markers.asStateFlow()

    fun addMarker(marker: MapMarkerModel) {
        _markers.value = _markers.value + marker
    }

    fun removeMarker(id: String) {
        _markers.value = _markers.value.filter { it.id != id }
    }
}
