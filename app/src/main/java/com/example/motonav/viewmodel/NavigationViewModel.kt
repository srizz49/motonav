package com.example.motonav.viewmodel

import android.content.Context
import android.location.Location
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motonav.data.model.NavigationCoordinate
import com.example.motonav.data.model.OsrmRoute
import com.example.motonav.data.model.RouteSelection
import com.example.motonav.data.model.TurnInstructionFormatter
import com.example.motonav.data.model.TurnStep
import com.example.motonav.data.remote.OsrmRoutingApi
import com.example.motonav.data.remote.OsrmRoutingApiWithAlts
import com.example.motonav.data.repository.LocationRepository
import com.example.motonav.di.AppModule
import com.example.motonav.navigation.VoiceNavigationManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class NavigationUiState(
    val isNavigating: Boolean = true,
    val isCameraLocked: Boolean = true,
    val isNorthUp: Boolean = false,
    val routeSelectionMode: RouteSelection = RouteSelection.FASTEST,
    val currentPosition: NavigationCoordinate = NavigationCoordinate(0.0, 0.0),
    val currentSpeedKmh: Int = 0,
    val currentBearing: Float = 0f,
    val destinationPosition: NavigationCoordinate = NavigationCoordinate(0.0, 0.0),
    val destinationName: String = "",
    val routePolyline: List<NavigationCoordinate> = emptyList(),
    val steps: List<TurnStep> = emptyList(),
    val currentStepIndex: Int = 0,
    val nextInstruction: String = "Proceed along the route",
    val nextRoadName: String = "",
    val distanceToNextTurnMeters: Int = 0,
    val distanceToNextTurnText: String = "",
    val secondaryInstruction: String = "",
    val currentManeuverType: String = "straight",
    val currentManeuverModifier: String = "straight",
    val remainingDistanceKm: Double = 0.0,
    val remainingMinutes: Int = 0,
    val tripDistanceTraveledKm: Double = 0.0,
    val etaString: String = "",
    val isMuted: Boolean = false,
    val hasArrived: Boolean = false,
    val isReRouting: Boolean = false
)

class NavigationViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(NavigationUiState())
    val uiState: StateFlow<NavigationUiState> = _uiState.asStateFlow()

    private var locationRepository: LocationRepository? = null
    private var voiceManager: VoiceNavigationManager? = null
    private var lastSpokenInstruction: String = ""
    private var hasAnnouncedCurrentStep = false
    private var lastRerouteTimestamp: Long = 0L

    // Real-Time Trip Distance Odometer & Persistence
    private var lastTrackedCoord: NavigationCoordinate? = null
    private var accumulatedTraveledMeters: Double = 0.0
    private var tripStartTimeMillis: Long = 0L
    private var initialPlannedDistanceKm: Double = 0.0
    private var hasSavedCurrentRide: Boolean = false

    fun startNavigation(
        start: NavigationCoordinate,
        destination: NavigationCoordinate,
        destName: String,
        initialPolyline: List<NavigationCoordinate>,
        initialDistanceKm: Double,
        initialDurationMins: Int,
        routeSelectionMode: RouteSelection = RouteSelection.FASTEST
    ) {
        val eta = calculateEtaString(initialDurationMins)
        tripStartTimeMillis = System.currentTimeMillis()
        accumulatedTraveledMeters = 0.0
        initialPlannedDistanceKm = initialDistanceKm
        lastTrackedCoord = start
        hasSavedCurrentRide = false

        _uiState.value = NavigationUiState(
            isNavigating = true,
            isCameraLocked = true,
            routeSelectionMode = routeSelectionMode,
            currentPosition = start,
            destinationPosition = destination,
            destinationName = destName,
            routePolyline = initialPolyline,
            remainingDistanceKm = initialDistanceKm,
            remainingMinutes = initialDurationMins,
            tripDistanceTraveledKm = 0.0,
            etaString = eta
        )

        fetchOsrmTurnSteps(start, destination)
    }

    fun initTracking(context: Context) {
        if (voiceManager == null) {
            voiceManager = VoiceNavigationManager(context.applicationContext)
        }

        // Recover destination from MapViewModel if not yet initialized
        if (_uiState.value.destinationPosition.latitude == 0.0) {
            val mapState = AppModule.provideMapViewModel().uiState.value
            if (mapState.destinationPosition != null) {
                startNavigation(
                    start = mapState.currentPosition,
                    destination = mapState.destinationPosition,
                    destName = mapState.destinationName,
                    initialPolyline = mapState.routePolyline,
                    initialDistanceKm = mapState.distanceKm,
                    initialDurationMins = mapState.durationMins,
                    routeSelectionMode = mapState.selectedRouteMode
                )
            }
        }

        if (locationRepository == null) {
            val repo = LocationRepository(context.applicationContext)
            locationRepository = repo
            repo.startLocationUpdates()

            viewModelScope.launch {
                repo.currentLocation.collect { coord ->
                    if (coord.latitude != 0.0 || coord.longitude != 0.0) {
                        onLocationUpdate(coord)
                    }
                }
            }

            viewModelScope.launch {
                repo.currentSpeedKmh.collect { speed ->
                    _uiState.value = _uiState.value.copy(currentSpeedKmh = speed)
                }
            }

            viewModelScope.launch {
                repo.currentBearing.collect { bearing ->
                    if (bearing != 0f) {
                        _uiState.value = _uiState.value.copy(currentBearing = bearing)
                    }
                }
            }
        } else {
            locationRepository?.startLocationUpdates()
        }
    }

    private fun extractTurnSteps(route: OsrmRoute, polyline: List<NavigationCoordinate>): List<TurnStep> {
        val rawSteps = route.legs?.flatMap { it.steps ?: emptyList() } ?: emptyList()
        var accumulatedMeters = 0.0

        return rawSteps.mapNotNull { step ->
            val loc = step.maneuver?.location
            var lat = if (loc != null && loc.size >= 2) loc[1] else 0.0
            var lng = if (loc != null && loc.size >= 2) loc[0] else 0.0

            accumulatedMeters += step.distance

            if ((lat == 0.0 || lng == 0.0) && polyline.isNotEmpty()) {
                val pt = findPolylinePointAtDistance(polyline, accumulatedMeters)
                lat = pt.latitude
                lng = pt.longitude
            }

            val road = step.name.orEmpty()
            val dist = step.distance.toInt()
            val mType = step.maneuver?.type.orEmpty()
            val mMod = step.maneuver?.modifier.orEmpty()
            val instruction = TurnInstructionFormatter.format(mType, mMod, road, dist)

            TurnStep(
                instruction = instruction,
                roadName = road.ifBlank { "Road" },
                distanceMeters = dist,
                maneuverType = mType,
                modifier = mMod,
                latitude = lat,
                longitude = lng
            )
        }
    }

    private fun findPolylinePointAtDistance(
        polyline: List<NavigationCoordinate>,
        targetMeters: Double
    ): NavigationCoordinate {
        if (polyline.isEmpty()) return NavigationCoordinate(0.0, 0.0)
        var distAcc = 0.0
        val results = FloatArray(1)
        for (i in 0 until polyline.size - 1) {
            Location.distanceBetween(
                polyline[i].latitude, polyline[i].longitude,
                polyline[i + 1].latitude, polyline[i + 1].longitude,
                results
            )
            val segmentMeters = results[0].toDouble()
            if (distAcc + segmentMeters >= targetMeters) {
                return polyline[i + 1]
            }
            distAcc += segmentMeters
        }
        return polyline.last()
    }

    private fun fetchOsrmTurnSteps(start: NavigationCoordinate, dest: NavigationCoordinate) {
        viewModelScope.launch {
            val coords = "${start.longitude},${start.latitude};${dest.longitude},${dest.latitude}"
            val mode = _uiState.value.routeSelectionMode
            Log.d("MotoNav", "Fetching turn-by-turn maneuvers (Mode: $mode) for: $coords")

            try {
                val response = OsrmRoutingApiWithAlts.instance.calculateRouteWithAlts(coords)
                if (response.isSuccessful && response.body()?.routes?.isNotEmpty() == true) {
                    val routes = response.body()!!.routes!!
                    val destName = _uiState.value.destinationName.ifBlank { "Destination" }

                    // Determine which route alternative to use
                    val comparisonResult = AppModule.scenicRouteRepository.calculateScenicRoute(start, dest, destName)
                    val activeScenicResult = comparisonResult.getOrNull()?.let { comp ->
                        if (mode == RouteSelection.SCENIC && comp.scenicRoute != null) comp.scenicRoute else comp.fastestRoute
                    }

                    val activeOsrmRoute = if (activeScenicResult != null && activeScenicResult.routeIndex < routes.size) {
                        routes[activeScenicResult.routeIndex]
                    } else {
                        routes.first()
                    }

                    // Parse polyline from GeoJSON
                    val rawCoords = activeOsrmRoute.geometry?.coordinates ?: emptyList()
                    val polyline = rawCoords.mapNotNull { pt ->
                        if (pt.size >= 2) NavigationCoordinate(pt[1], pt[0]) else null
                    }

                    val turnSteps = extractTurnSteps(activeOsrmRoute, polyline)

                    val distKm = activeScenicResult?.distanceKm ?: ((activeOsrmRoute.distance / 1000.0 * 10).toInt() / 10.0)
                    val durMins = activeScenicResult?.durationMins ?: Math.max(1, (activeOsrmRoute.duration / 60.0).toInt())
                    val eta = calculateEtaString(durMins)

                    val first = turnSteps.firstOrNull()
                    val second = turnSteps.getOrNull(1)
                    val distText = formatDistanceText(first?.distanceMeters ?: 0)

                    _uiState.value = _uiState.value.copy(
                        routePolyline = if (polyline.isNotEmpty()) polyline else _uiState.value.routePolyline,
                        steps = turnSteps,
                        currentStepIndex = 0,
                        nextInstruction = first?.instruction ?: "Proceed along highlighted road",
                        nextRoadName = first?.roadName ?: "",
                        distanceToNextTurnMeters = first?.distanceMeters ?: 0,
                        distanceToNextTurnText = distText,
                        secondaryInstruction = second?.instruction.orEmpty(),
                        currentManeuverType = first?.maneuverType ?: "straight",
                        currentManeuverModifier = first?.modifier ?: "straight",
                        remainingDistanceKm = distKm,
                        remainingMinutes = durMins,
                        etaString = eta,
                        isReRouting = false
                    )

                    first?.let {
                        speakGuidance(it.instruction)
                        hasAnnouncedCurrentStep = true
                    }
                }
            } catch (e: Exception) {
                Log.e("MotoNav", "Turn steps loading failed: ${e.message}")
            }
        }
    }

    private fun onLocationUpdate(coord: NavigationCoordinate) {
        val state = _uiState.value
        if (!state.isNavigating) return

        val dest = state.destinationPosition
        if (dest.latitude == 0.0 && dest.longitude == 0.0) {
            val mapState = AppModule.provideMapViewModel().uiState.value
            if (mapState.destinationPosition != null && mapState.destinationPosition.latitude != 0.0) {
                startNavigation(
                    start = coord,
                    destination = mapState.destinationPosition,
                    destName = mapState.destinationName,
                    initialPolyline = mapState.routePolyline,
                    initialDistanceKm = mapState.distanceKm,
                    initialDurationMins = mapState.durationMins
                )
            }
            return
        }

        val steps = state.steps
        val currentIdx = state.currentStepIndex

        // Real-Time Odometer: accumulate actual distance traveled between GPS fixes
        val last = lastTrackedCoord
        if (last != null && (last.latitude != 0.0 || last.longitude != 0.0)) {
            val deltaDist = FloatArray(1)
            Location.distanceBetween(last.latitude, last.longitude, coord.latitude, coord.longitude, deltaDist)
            val deltaMeters = deltaDist[0]
            if (deltaMeters in 2.0..800.0) {
                accumulatedTraveledMeters += deltaMeters
                lastTrackedCoord = coord
            }
        } else {
            lastTrackedCoord = coord
        }
        val traveledKm = Math.round((accumulatedTraveledMeters / 1000.0) * 10) / 10.0

        // Off-route detection: check if rider is > 65 meters away from active route polyline
        val polyline = state.routePolyline
        if (polyline.size > 2 && !state.isReRouting && accumulatedTraveledMeters > 50.0) {
            val distToLine = calculateMinDistanceToPolyline(coord, polyline)
            val now = System.currentTimeMillis()
            if (distToLine > 65.0 && now - lastRerouteTimestamp > 12000L) {
                lastRerouteTimestamp = now
                Log.d("MotoNav", "Off-route detected: $distToLine meters away from polyline. Triggering re-route...")
                triggerReroute(coord, dest, state.routeSelectionMode)
                return
            }
        }

        // Calculate distance to overall destination
        val destDist = FloatArray(1)
        Location.distanceBetween(coord.latitude, coord.longitude, dest.latitude, dest.longitude, destDist)
        val remDistanceMeters = destDist[0]

        // Check Arrival (< 35m from destination)
        if (remDistanceMeters < 35f) {
            _uiState.value = state.copy(
                currentPosition = coord,
                hasArrived = true,
                nextInstruction = "You have arrived at ${state.destinationName.ifBlank { "your destination" }}!",
                distanceToNextTurnText = "0 m",
                remainingDistanceKm = 0.0,
                remainingMinutes = 0,
                tripDistanceTraveledKm = if (traveledKm > 0.05) traveledKm else initialPlannedDistanceKm
            )
            speakGuidance("You have arrived at your destination")
            saveRideRecord()
            return
        }

        // Remaining trip distance & ETA
        val remKm = (remDistanceMeters / 1000.0 * 10).toInt() / 10.0
        val avgSpeedKmh = if (state.currentSpeedKmh > 10) state.currentSpeedKmh else 35
        val remMinutes = Math.max(1, ((remKm / avgSpeedKmh) * 60).toInt())
        val eta = calculateEtaString(remMinutes)

        // Progress along steps
        var updatedStepIndex = currentIdx
        var nextTurnDist = state.distanceToNextTurnMeters
        var nextTurnText = state.distanceToNextTurnText
        var nextInst = state.nextInstruction
        var nextRoad = state.nextRoadName
        var secondaryInst = state.secondaryInstruction
        var mType = state.currentManeuverType
        var mMod = state.currentManeuverModifier

        if (steps.isNotEmpty() && currentIdx < steps.size) {
            val step = steps[currentIdx]

            // If maneuver has coordinates, calculate distance from current position to maneuver point
            if (step.latitude != 0.0 && step.longitude != 0.0) {
                val stepDist = FloatArray(1)
                Location.distanceBetween(coord.latitude, coord.longitude, step.latitude, step.longitude, stepDist)
                val distM = stepDist[0].toInt()

                // If user is within 35 meters of this maneuver point, transition to next step
                if (distM < 35 && currentIdx + 1 < steps.size) {
                    updatedStepIndex = currentIdx + 1
                    val nextStep = steps[updatedStepIndex]
                    val secondNext = steps.getOrNull(updatedStepIndex + 1)

                    nextInst = nextStep.instruction
                    nextRoad = nextStep.roadName
                    nextTurnDist = nextStep.distanceMeters
                    nextTurnText = formatDistanceText(nextStep.distanceMeters)
                    secondaryInst = secondNext?.instruction.orEmpty()
                    mType = nextStep.maneuverType
                    mMod = nextStep.modifier
                    hasAnnouncedCurrentStep = false

                    speakGuidance(nextStep.instruction)
                } else {
                    nextTurnDist = distM
                    nextTurnText = formatDistanceText(distM)

                    // Prompt when approaching turn (e.g. 200m)
                    if (distM in 180..220 && !hasAnnouncedCurrentStep) {
                        speakGuidance("In 200 meters, ${step.instruction}")
                        hasAnnouncedCurrentStep = true
                    }
                }
            }
        }

        _uiState.value = state.copy(
            currentPosition = coord,
            remainingDistanceKm = remKm,
            remainingMinutes = remMinutes,
            tripDistanceTraveledKm = traveledKm,
            etaString = eta,
            currentStepIndex = updatedStepIndex,
            distanceToNextTurnMeters = nextTurnDist,
            distanceToNextTurnText = nextTurnText,
            nextInstruction = nextInst,
            nextRoadName = nextRoad,
            secondaryInstruction = secondaryInst,
            currentManeuverType = mType,
            currentManeuverModifier = mMod
        )
    }

    private fun formatDistanceText(meters: Int): String {
        return if (meters >= 1000) {
            "%.1f km".format(meters / 1000.0)
        } else {
            "$meters m"
        }
    }

    private fun calculateEtaString(minutesRemaining: Int): String {
        val now = System.currentTimeMillis()
        val arrivalTime = now + (minutesRemaining * 60 * 1000L)
        return SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(arrivalTime))
    }

    fun speakGuidance(text: String) {
        if (text != lastSpokenInstruction && !_uiState.value.isMuted) {
            lastSpokenInstruction = text
            voiceManager?.speak(text)
        }
    }

    fun toggleCameraLock() {
        _uiState.value = _uiState.value.copy(isCameraLocked = !_uiState.value.isCameraLocked)
    }

    fun setCameraLocked(locked: Boolean) {
        _uiState.value = _uiState.value.copy(isCameraLocked = locked)
    }

    fun toggleNorthUp() {
        _uiState.value = _uiState.value.copy(isNorthUp = !_uiState.value.isNorthUp)
    }

    fun toggleMute() {
        val newMute = !_uiState.value.isMuted
        _uiState.value = _uiState.value.copy(isMuted = newMute)
        voiceManager?.isMuted = newMute
    }

    fun stopNavigation(saveTrip: Boolean = true) {
        if (saveTrip) {
            saveRideRecord()
        }
        _uiState.value = _uiState.value.copy(isNavigating = false)
        locationRepository?.stopLocationUpdates()
        voiceManager?.stop()
    }

    fun saveRideRecord() {
        if (hasSavedCurrentRide) return
        val state = _uiState.value
        val destName = state.destinationName.ifBlank { "Destination" }
        val cleanTitle = "Ride to ${destName.split(",").first().trim()}"

        // Use real GPS odometer distance if traveled, otherwise if arrived use planned distance
        val finalDist = if (accumulatedTraveledMeters >= 50.0) {
            Math.round((accumulatedTraveledMeters / 1000.0) * 10) / 10.0
        } else if (state.hasArrived) {
            initialPlannedDistanceKm
        } else {
            val progress = initialPlannedDistanceKm - state.remainingDistanceKm
            if (progress > 0.05) Math.round(progress * 10) / 10.0 else 0.0
        }

        if (finalDist > 0.05) {
            hasSavedCurrentRide = true
            val durationMins = Math.max(1, ((System.currentTimeMillis() - tripStartTimeMillis) / 60000).toInt())
            val defaultBike = com.example.motonav.data.local.AppDatabase.bikes.value.firstOrNull { it.isDefault }
            val bikeModelStr = if (defaultBike != null) "${defaultBike.make} ${defaultBike.model}" else "Motorcycle"
            val fuelCost = Math.round((finalDist / 35.0 * 102.5) * 10) / 10.0

            viewModelScope.launch {
                try {
                    AppModule.ridesRepository.saveCompletedRide(
                        title = cleanTitle,
                        distanceKm = finalDist,
                        durationMinutes = durationMins,
                        fuelCostInr = fuelCost,
                        routeType = com.example.motonav.data.model.RouteType.STANDARD,
                        bikeModel = bikeModelStr
                    )
                } catch (_: Exception) {}
            }
        }
    }

    private fun calculateMinDistanceToPolyline(
        coord: NavigationCoordinate,
        polyline: List<NavigationCoordinate>
    ): Double {
        if (polyline.isEmpty()) return 0.0
        var minMeters = Double.MAX_VALUE
        val results = FloatArray(1)
        for (pt in polyline) {
            Location.distanceBetween(coord.latitude, coord.longitude, pt.latitude, pt.longitude, results)
            if (results[0] < minMeters) {
                minMeters = results[0].toDouble()
            }
        }
        return minMeters
    }

    private fun triggerReroute(
        currentGps: NavigationCoordinate,
        destination: NavigationCoordinate,
        mode: RouteSelection
    ) {
        _uiState.value = _uiState.value.copy(
            isReRouting = true,
            nextInstruction = "You're off route. Recalculating route..."
        )
        speakGuidance("You are off route. Recalculating route.")

        viewModelScope.launch {
            val destName = _uiState.value.destinationName.ifBlank { "Destination" }
            val result = AppModule.scenicRouteRepository.calculateScenicRoute(
                origin = currentGps,
                destination = destination,
                destinationName = destName
            )

            result.onSuccess { comparison ->
                val activeResult = if (mode == RouteSelection.SCENIC && comparison.scenicRoute != null) {
                    comparison.scenicRoute
                } else {
                    comparison.fastestRoute
                }

                _uiState.value = _uiState.value.copy(
                    routePolyline = activeResult.polyline,
                    remainingDistanceKm = activeResult.distanceKm,
                    remainingMinutes = activeResult.durationMins,
                    etaString = calculateEtaString(activeResult.durationMins),
                    isReRouting = false
                )

                fetchOsrmTurnSteps(currentGps, destination)
                speakGuidance("Route updated. Proceed on highlighted road.")
            }.onFailure { ex ->
                Log.e("MotoNav", "Re-route failed: ${ex.message}")
                _uiState.value = _uiState.value.copy(
                    isReRouting = false,
                    nextInstruction = "Re-route failed. Proceed toward destination."
                )
            }
        }
    }

    override fun onCleared() {
        stopNavigation()
        voiceManager?.shutdown()
    }
}
