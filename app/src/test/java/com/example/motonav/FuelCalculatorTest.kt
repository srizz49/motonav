package com.example.motonav

import com.example.motonav.ai.PredictiveFuelAiModel
import com.example.motonav.data.model.FuelEstimate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FuelCalculatorTest {

    @Test
    fun testFuelCalculation_correctFuelRequiredAndCosts() {
        val distanceKm = 150.0
        val mileageKmpl = 30.0
        val pricePerLitreInr = 100.0

        val estimate = FuelEstimate(
            distanceKm = distanceKm,
            mileageKmpl = mileageKmpl,
            pricePerLitreInr = pricePerLitreInr
        )

        // Fuel required = 150 / 30 = 5.0 Litres
        assertEquals(5.0, estimate.fuelRequiredLitres, 0.001)

        // One way cost = 5.0 * 100 = 500.0 INR
        assertEquals(500.0, estimate.oneWayCostInr, 0.001)

        // Round trip cost = 500.0 * 2 = 1000.0 INR
        assertEquals(1000.0, estimate.roundTripCostInr, 0.001)
    }

    @Test
    fun testFuelCalculation_zeroMileageHandledSafely() {
        val estimate = FuelEstimate(
            distanceKm = 100.0,
            mileageKmpl = 0.0,
            pricePerLitreInr = 102.50
        )

        assertEquals(0.0, estimate.fuelRequiredLitres, 0.001)
        assertEquals(0.0, estimate.oneWayCostInr, 0.001)
    }

    @Test
    fun testFuelCalculation_roundTripDoubleOneWay() {
        val estimate = FuelEstimate(
            distanceKm = 142.5,
            mileageKmpl = 28.5,
            pricePerLitreInr = 102.5
        )

        assertTrue(estimate.roundTripCostInr == estimate.oneWayCostInr * 2.0)
    }

    @Test
    fun testSmartAiRangePrediction_computesSafeRangeAndDynamicMileage() {
        val prediction = PredictiveFuelAiModel.predictSmartRange(
            tripDistanceKm = 100.0,
            baseMileageKmpl = 30.0,
            tankCapacityLitres = 17.0,
            fuelLevelFraction = 0.80, // 80% = 13.6L; usable = 12.1L
            engineCc = 450,
            petrolPriceInr = 102.50,
            headwindKmh = 10.0,
            avgSpeedKmh = 70.0,
            elevationGainMeters = 100.0
        )

        assertTrue(prediction.predictedSafeRangeKm > 200.0)
        assertTrue(prediction.adjustedMileageKmpl in 20.0..32.0)
        assertFalse(prediction.requiresFuelStop)
        assertTrue(prediction.fuelRequiredLitres > 0.0)
        assertNotNull(prediction.aiRiderAdvice)
    }

    @Test
    fun testSmartAiRangePrediction_headwindReducesSafeRange() {
        val calmPrediction = PredictiveFuelAiModel.predictSmartRange(
            tripDistanceKm = 150.0,
            baseMileageKmpl = 35.0,
            tankCapacityLitres = 15.0,
            fuelLevelFraction = 1.0,
            headwindKmh = 0.0,
            avgSpeedKmh = 60.0
        )

        val stormyPrediction = PredictiveFuelAiModel.predictSmartRange(
            tripDistanceKm = 150.0,
            baseMileageKmpl = 35.0,
            tankCapacityLitres = 15.0,
            fuelLevelFraction = 1.0,
            headwindKmh = 35.0, // High headwind
            avgSpeedKmh = 60.0
        )

        assertTrue(stormyPrediction.predictedSafeRangeKm < calmPrediction.predictedSafeRangeKm)
        assertTrue(stormyPrediction.headwindImpactPercent > calmPrediction.headwindImpactPercent)
    }

    @Test
    fun testSmartAiRangePrediction_triggersPitStopWhenTripExceedsRange() {
        // Small tank with low fuel on a long trip
        val prediction = PredictiveFuelAiModel.predictSmartRange(
            tripDistanceKm = 250.0,
            baseMileageKmpl = 28.0,
            tankCapacityLitres = 11.5,
            fuelLevelFraction = 0.40, // 4.6L total, usable 3.1L -> ~80 km range
            engineCc = 310,
            petrolPriceInr = 102.50
        )

        assertTrue(prediction.requiresFuelStop)
        assertNotNull(prediction.recommendedPitStopKm)
        assertTrue(prediction.recommendedPitStopKm!! < prediction.predictedSafeRangeKm)
        assertTrue(prediction.aiRiderAdvice.contains("Refuel Required", ignoreCase = true))
    }
}
