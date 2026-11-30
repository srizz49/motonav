package com.example.motonav

import com.example.motonav.data.model.NavigationCoordinate
import com.example.motonav.data.model.OsrmGeometry
import com.example.motonav.data.model.OsrmRoute
import com.example.motonav.data.model.RouteFeatures
import com.example.motonav.data.model.ScenicWeights
import com.example.motonav.data.repository.RouteFeatureExtractor
import com.example.motonav.data.repository.ScenicScoreCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScenicRouteAiTest {

    @Test
    fun testHighCurvatureRouteScoresHigherThanStraightRoute() {
        val straightFeatures = RouteFeatures(
            coordinateCount = 50,
            curveDensity = 0.2f,
            estimatedElevationVariation = 10f,
            ruralSegmentRatio = 0.3f,
            curveCount = 2,
            avgBearingChange = 2f,
            approximateLengthKm = 10.0,
            stepCount = 4
        )

        val curvyFeatures = RouteFeatures(
            coordinateCount = 120,
            curveDensity = 8.5f,
            estimatedElevationVariation = 300f,
            ruralSegmentRatio = 0.8f,
            curveCount = 85,
            avgBearingChange = 25f,
            approximateLengthKm = 10.0,
            stepCount = 15
        )

        val straightRoute = OsrmRoute(distance = 10000.0, duration = 600.0, geometry = null)
        val curvyRoute = OsrmRoute(distance = 10000.0, duration = 600.0, geometry = null)

        val straightResult = ScenicScoreCalculator.score(straightRoute, straightFeatures, fastestKm = 10.0)
        val curvyResult = ScenicScoreCalculator.score(curvyRoute, curvyFeatures, fastestKm = 10.0)

        assertTrue(
            "Curvy route (${curvyResult.scenicScore}) should score significantly higher than straight route (${straightResult.scenicScore})",
            curvyResult.scenicScore > straightResult.scenicScore
        )
    }

    @Test
    fun testExtremeDetourPenalizesScenicScore() {
        val scenicFeatures = RouteFeatures(
            coordinateCount = 100,
            curveDensity = 6.0f,
            estimatedElevationVariation = 250f,
            ruralSegmentRatio = 0.9f,
            curveCount = 60,
            avgBearingChange = 15f,
            approximateLengthKm = 20.0,
            stepCount = 10
        )

        val reasonableRoute = OsrmRoute(distance = 10500.0, duration = 650.0, geometry = null) // +5% detour
        val extremeRoute = OsrmRoute(distance = 20000.0, duration = 1200.0, geometry = null)  // +100% detour

        val reasonableResult = ScenicScoreCalculator.score(reasonableRoute, scenicFeatures, fastestKm = 10.0)
        val extremeResult = ScenicScoreCalculator.score(extremeRoute, scenicFeatures, fastestKm = 10.0)

        assertTrue(
            "Reasonable detour route (${reasonableResult.scenicScore}) must score higher than extreme detour route (${extremeResult.scenicScore})",
            reasonableResult.scenicScore > extremeResult.scenicScore
        )
    }

    @Test
    fun testRouteFeatureExtractionFromCoordinates() {
        val coords = listOf(
            NavigationCoordinate(18.5204, 73.8567),
            NavigationCoordinate(18.5250, 73.8600),
            NavigationCoordinate(18.5300, 73.8500),
            NavigationCoordinate(18.5350, 73.8650),
            NavigationCoordinate(18.5400, 73.8520)
        )

        val rawCoords = coords.map { listOf(it.longitude, it.latitude) }
        val dummyRoute = OsrmRoute(
            distance = 5000.0,
            duration = 300.0,
            geometry = OsrmGeometry(coordinates = rawCoords)
        )

        val extracted = RouteFeatureExtractor.extract(dummyRoute)

        assertEquals(5, extracted.coordinateCount)
        assertTrue("Extracted curve count should be greater than 0", extracted.curveCount > 0)
        assertTrue("Approximate length should be close to 5.0 km", extracted.approximateLengthKm in 4.0..6.0)
    }

    @Test
    fun testScenicWeightsSumToOne() {
        val defaultWeights = ScenicWeights()
        val total = defaultWeights.naturalSceneryWeight +
                defaultWeights.curveDensityWeight +
                defaultWeights.elevationWeight +
                defaultWeights.lowUrbanDensityWeight +
                defaultWeights.roadTypeWeight +
                defaultWeights.efficiencyWeight

        assertEquals(1.0f, total, 0.001f)
    }
}
