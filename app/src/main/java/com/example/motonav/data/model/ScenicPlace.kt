package com.example.motonav.data.model

data class ScenicPlace(
    val id: String = "",
    val name: String = "",
    val category: String = "",
    val description: String = "",
    val imageUrl: String = "",
    val rating: Double = 0.0,
    val reviewCount: Int = 0,
    val distanceKm: Double = 0.0,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val isSaved: Boolean = false
)
