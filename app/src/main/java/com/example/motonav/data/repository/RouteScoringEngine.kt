package com.example.motonav.data.repository

import com.example.motonav.data.model.OsrmRoute
import kotlin.math.max

object RouteScoringEngine {

    fun calculateScenicScore(
        route: OsrmRoute,
        viewpointsCount: Int = 5,
        greenAreaScore: Int = 8,
        twistinessRating: Int = 9
    ): Int {
        val distKm = route.distance / 1000.0
        val baseScore = 60

        val viewpointFactor = (viewpointsCount * 4).coerceAtMost(20)
        val greenFactor = (greenAreaScore * 2).coerceAtMost(15)
        val twistyFactor = (twistinessRating * 1.5).toInt().coerceAtMost(15)
        val lengthPenalty = if (distKm > 200) 10 else 0

        val totalScore = baseScore + viewpointFactor + greenFactor + twistyFactor - lengthPenalty
        return totalScore.coerceIn(40, 98)
    }
}
