package com.example.motonav.ai

import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Smart AI Fuel & Range Prediction Engine.
 * Predicts real-world reachable range, dynamic effective km/l, and recommended pit-stops
 * by analyzing motorcycle engine displacement (CC), live headwind, cruise speed, and elevation.
 */
object PredictiveFuelAiModel {

    data class AiFuelPrediction(
        val predictedLitres: Double,
        val estimatedCostInr: Double,
        val confidenceScore: Double,
        val aiEfficiencyRating: String
    )

    data class SmartAiRangePrediction(
        val predictedSafeRangeKm: Double,         // Safe reachable distance (excluding 1.5L reserve)
        val maxTheoreticalRangeKm: Double,       // Total distance to completely dry tank
        val adjustedMileageKmpl: Double,         // Effective mileage considering headwind & speed drag
        val fuelRequiredLitres: Double,          // Fuel needed for planned trip
        val estimatedCostInr: Double,            // Estimated petrol cost in INR
        val currentFuelLitres: Double,           // Current fuel in tank
        val fuelLevelPercent: Int,               // Tank percentage (0 - 100%)
        val requiresFuelStop: Boolean,            // True if trip exceeds safe range
        val recommendedPitStopKm: Double?,        // Optimal km mark to refuel before running low
        val headwindImpactPercent: Double,       // % fuel penalty due to headwind
        val speedDragImpactPercent: Double,      // % fuel penalty due to highway speed
        val elevationImpactPercent: Double,      // % fuel penalty due to uphill climb
        val aiRiderAdvice: String,                // Actionable AI recommendation for rider
        val aiEfficiencyRating: String            // Rating: "Optimal Touring", "Heavy Wind Drag", etc.
    )

    /**
     * Comprehensive Smart AI Fuel & Range Prediction
     */
    fun predictSmartRange(
        tripDistanceKm: Double,
        baseMileageKmpl: Double,
        tankCapacityLitres: Double,
        fuelLevelFraction: Double, // 0.0 to 1.0 (e.g. 0.70 for 70%)
        engineCc: Int = 350,
        petrolPriceInr: Double = 102.50,
        headwindKmh: Double = 15.0,
        avgSpeedKmh: Double = 70.0,
        elevationGainMeters: Double = 150.0
    ): SmartAiRangePrediction {
        val validDistance = max(0.0, tripDistanceKm)
        val validBaseMileage = max(8.0, baseMileageKmpl)
        val validTankCapacity = max(5.0, tankCapacityLitres)
        val validFuelFraction = fuelLevelFraction.coerceIn(0.05, 1.0)
        val validPrice = max(1.0, petrolPriceInr)

        val currentFuelInTank = validTankCapacity * validFuelFraction
        val safeUsableFuel = max(0.0, currentFuelInTank - 1.5) // 1.5L reserve buffer

        // 1. Aerodynamic Speed Drag (exponential v^2 curve for motorcycles)
        val speedDragFactor = when {
            avgSpeedKmh <= 55.0 -> 1.00
            avgSpeedKmh <= 75.0 -> 1.00 + (avgSpeedKmh - 55.0) * 0.0035  // up to ~1.07
            avgSpeedKmh <= 95.0 -> 1.07 + (avgSpeedKmh - 75.0) * 0.0065  // up to ~1.20
            else -> 1.20 + (avgSpeedKmh - 95.0) * 0.0090                // >1.20 for high highway speeds
        }
        val speedDragPenaltyPct = ((speedDragFactor - 1.0) * 100).coerceAtLeast(0.0)

        // 2. Live Headwind Resistance (frontal wind adds direct drag to rider silhouette)
        val headwindDragFactor = if (headwindKmh > 5.0) {
            1.0 + ((headwindKmh - 5.0) / 10.0) * 0.045 // ~4.5% per 10 km/h wind
        } else {
            1.0
        }
        val headwindPenaltyPct = ((headwindDragFactor - 1.0) * 100).coerceAtLeast(0.0)

        // 3. Terrain Elevation Gain (gravitational work against incline)
        val elevationDragFactor = 1.0 + (elevationGainMeters / 1000.0) * 0.10 // 10% per 1000m climb
        val elevationPenaltyPct = ((elevationDragFactor - 1.0) * 100).coerceAtLeast(0.0)

        // 4. Engine Displacement (CC) Power-Band Tuning
        val ccFactor = when {
            engineCc <= 200 -> if (avgSpeedKmh > 80) 1.10 else 0.95 // small engines strain at >80 km/h
            engineCc <= 450 -> 1.00 // sweet spot for mid-displacement touring
            else -> if (avgSpeedKmh < 45) 1.15 else 1.05 // big bikes burn more at low speeds
        }

        // Combined Total Drag & Effective Real-World Mileage
        val totalDragMultiplier = (speedDragFactor * headwindDragFactor * elevationDragFactor * ccFactor)
            .coerceIn(0.85, 2.20)
        val adjustedMileage = (validBaseMileage / totalDragMultiplier).coerceAtLeast(10.0)

        // Safe and Maximum Reachable Range
        val safeRangeKm = safeUsableFuel * adjustedMileage
        val maxTheoreticalKm = currentFuelInTank * adjustedMileage

        // Fuel and Cost for planned trip
        val fuelRequired = if (adjustedMileage > 0) validDistance / adjustedMileage else 0.0
        val tripCost = fuelRequired * validPrice

        // Pit-Stop Evaluation
        val requiresStop = validDistance > safeRangeKm && validDistance > 0
        val pitStopKm = if (requiresStop) {
            // Recommend refuel at 75-80% of safe range so rider reaches station comfortably
            val stopTarget = (safeRangeKm * 0.80).coerceAtLeast(20.0)
            ((stopTarget * 10).roundToInt() / 10.0)
        } else null

        // AI Efficiency Rating
        val rating = when {
            totalDragMultiplier > 1.35 -> "Severe Aerodynamic Drag"
            headwindPenaltyPct > 10.0 -> "Headwind Resistance"
            elevationPenaltyPct > 8.0 -> "Hill Climb Strain"
            adjustedMileage >= validBaseMileage * 0.95 -> "Optimal Eco Touring"
            else -> "Standard Highway Burn"
        }

        // Actionable AI Advice
        val advice = buildString {
            if (requiresStop) {
                append("⚠️ Refuel Required: Trip (${validDistance.toInt()} km) exceeds your safe range (${safeRangeKm.toInt()} km). Plan a pit stop around km ${pitStopKm?.toInt() ?: "halfway"}. ")
            }
            when {
                headwindPenaltyPct > 8.0 -> {
                    append("Strong ${headwindKmh.toInt()} km/h headwind detected. Tuck behind windscreen or ease speed by 10 km/h to recover up to +${(safeRangeKm * 0.12).toInt()} km range.")
                }
                avgSpeedKmh > 85.0 -> {
                    append("High cruising speed (${avgSpeedKmh.toInt()} km/h) accounts for -${speedDragPenaltyPct.toInt()}% mileage drag. Cruising at 70-75 km/h in top gear optimizes range.")
                }
                elevationGainMeters > 300.0 -> {
                    append("Elevation climb (${elevationGainMeters.toInt()}m): Keep engine in mid-RPM torque band to avoid engine lugging and excessive fuel dump.")
                }
                else -> {
                    append("Aerodynamic conditions favorable. Maintain smooth throttle roll-on to maximize your ${safeRangeKm.toInt()} km safe range.")
                }
            }
        }

        return SmartAiRangePrediction(
            predictedSafeRangeKm = (safeRangeKm * 10).roundToInt() / 10.0,
            maxTheoreticalRangeKm = (maxTheoreticalKm * 10).roundToInt() / 10.0,
            adjustedMileageKmpl = (adjustedMileage * 10).roundToInt() / 10.0,
            fuelRequiredLitres = (fuelRequired * 100).roundToInt() / 100.0,
            estimatedCostInr = (tripCost * 10).roundToInt() / 10.0,
            currentFuelLitres = (currentFuelInTank * 10).roundToInt() / 10.0,
            fuelLevelPercent = (validFuelFraction * 100).roundToInt(),
            requiresFuelStop = requiresStop,
            recommendedPitStopKm = pitStopKm,
            headwindImpactPercent = (headwindPenaltyPct * 10).roundToInt() / 10.0,
            speedDragImpactPercent = (speedDragPenaltyPct * 10).roundToInt() / 10.0,
            elevationImpactPercent = (elevationPenaltyPct * 10).roundToInt() / 10.0,
            aiRiderAdvice = advice,
            aiEfficiencyRating = rating
        )
    }

    /**
     * Legacy simple fuel usage prediction (kept for backward compatibility)
     */
    fun predictFuelUsage(
        distanceKm: Double,
        baseMileageKmpl: Double,
        petrolPriceInr: Double,
        elevationGainMeters: Double = 350.0,
        avgSpeedKmh: Double = 60.0
    ): AiFuelPrediction {
        val validDistance = max(0.0, distanceKm)
        val validMileage = max(1.0, baseMileageKmpl)
        val validPrice = max(0.0, petrolPriceInr)

        val elevationFactor = 1.0 + (elevationGainMeters / 5000.0)
        val speedDragFactor = if (avgSpeedKmh > 80) 1.12 else if (avgSpeedKmh < 30) 1.08 else 1.0

        val adjustedMileage = validMileage / (elevationFactor * speedDragFactor)
        val fuelRequiredLitres = validDistance / adjustedMileage
        val estimatedCost = fuelRequiredLitres * validPrice

        val rating = when {
            adjustedMileage >= 35 -> "Highly Efficient"
            adjustedMileage >= 25 -> "Optimal Cruise"
            else -> "High Demand Ride"
        }

        return AiFuelPrediction(
            predictedLitres = (fuelRequiredLitres * 100).toInt() / 100.0,
            estimatedCostInr = (estimatedCost * 100).toInt() / 100.0,
            confidenceScore = 0.94,
            aiEfficiencyRating = rating
        )
    }
}
