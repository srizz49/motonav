package com.example.motonav.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motonav.ai.PredictiveFuelAiModel
import com.example.motonav.data.model.Bike
import com.example.motonav.data.model.FuelEstimate
import com.example.motonav.data.repository.FuelRepository
import com.example.motonav.data.repository.FuelStation
import com.example.motonav.data.repository.RouteRepository
import com.example.motonav.data.repository.WeatherRepository
import com.example.motonav.di.AppModule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class FuelUiState(
    val distanceInput: String = "120.0",
    val mileageInput: String = "35.0",
    val priceInput: String = "102.50",
    val selectedBike: Bike? = null,
    val availableBikes: List<Bike> = emptyList(),
    val estimate: FuelEstimate? = null,
    val smartRange: PredictiveFuelAiModel.SmartAiRangePrediction? = null,
    val fuelTankPercent: Float = 75f,
    val cruiseSpeedKmh: Float = 75f,
    val elevationGainMeters: Float = 150f,
    val liveHeadwindKmh: Float = 15f,
    val aiEfficiencyRating: String = "Optimal Cruise",
    val fastestRouteCostInr: Double = 351.4,
    val isManualPrice: Boolean = true,
    val errorMessage: String? = null,
    val nearbyStations: List<FuelStation> = emptyList(),
    val isLoading: Boolean = false
)

class FuelViewModel(
    private val fuelRepository: FuelRepository,
    private val routeRepository: RouteRepository = AppModule.routeRepository,
    private val weatherRepository: WeatherRepository = AppModule.weatherRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FuelUiState(nearbyStations = fuelRepository.fuelStations.value))
    val uiState: StateFlow<FuelUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            routeRepository.currentRoute.collect { route ->
                if (route != null && route.distanceKm > 0) {
                    _uiState.value = _uiState.value.copy(
                        distanceInput = String.format(java.util.Locale.US, "%.1f", route.distanceKm)
                    )
                    calculateFuel()
                }
            }
        }
        viewModelScope.launch {
            fuelRepository.bikes.collect { bikesList ->
                val defaultB = bikesList.find { it.isDefault } ?: bikesList.firstOrNull()
                _uiState.value = _uiState.value.copy(
                    availableBikes = bikesList,
                    selectedBike = defaultB,
                    mileageInput = defaultB?.mileageKmpl?.toString() ?: "35.0"
                )
                calculateFuel()
            }
        }
        viewModelScope.launch {
            fuelRepository.fuelStations.collect { stations ->
                _uiState.value = _uiState.value.copy(nearbyStations = stations)
            }
        }
        viewModelScope.launch {
            fuelRepository.petrolPrice.collect { price ->
                if (_uiState.value.isManualPrice) {
                    _uiState.value = _uiState.value.copy(
                        priceInput = String.format(java.util.Locale.US, "%.2f", price)
                    )
                    calculateFuel()
                }
            }
        }
        viewModelScope.launch {
            weatherRepository.currentLocationWeather.collect { w ->
                if (w.isLive) {
                    _uiState.value = _uiState.value.copy(liveHeadwindKmh = w.windSpeedKmh.toFloat())
                    calculateFuel()
                }
            }
        }
    }

    fun refreshStations() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            fuelRepository.refreshFuelData()
            _uiState.value = _uiState.value.copy(isLoading = false)
        }
    }

    fun onFuelTankPercentChanged(value: Float) {
        _uiState.value = _uiState.value.copy(fuelTankPercent = value.coerceIn(5f, 100f))
        calculateFuel()
    }

    fun onCruiseSpeedChanged(value: Float) {
        _uiState.value = _uiState.value.copy(cruiseSpeedKmh = value.coerceIn(30f, 140f))
        calculateFuel()
    }

    fun onElevationGainChanged(value: Float) {
        _uiState.value = _uiState.value.copy(elevationGainMeters = value.coerceIn(0f, 2500f))
        calculateFuel()
    }

    fun onDistanceChanged(value: String) {
        _uiState.value = _uiState.value.copy(distanceInput = value)
        calculateFuel()
    }

    fun onMileageChanged(value: String) {
        _uiState.value = _uiState.value.copy(mileageInput = value)
        calculateFuel()
    }

    fun onPriceChanged(value: String) {
        _uiState.value = _uiState.value.copy(priceInput = value, isManualPrice = true)
        calculateFuel()
    }

    fun selectBike(bike: Bike) {
        _uiState.value = _uiState.value.copy(
            selectedBike = bike,
            mileageInput = bike.mileageKmpl.toString()
        )
        calculateFuel()
    }

    fun calculateFuel() {
        val dist = _uiState.value.distanceInput.toDoubleOrNull()
        val mlg = _uiState.value.mileageInput.toDoubleOrNull()
        val prc = _uiState.value.priceInput.toDoubleOrNull()

        if (dist == null || dist < 0) {
            _uiState.value = _uiState.value.copy(errorMessage = "Distance must be a positive number")
            return
        }
        if (mlg == null || mlg <= 0) {
            _uiState.value = _uiState.value.copy(errorMessage = "Mileage must be greater than zero")
            return
        }
        if (prc == null || prc < 0) {
            _uiState.value = _uiState.value.copy(errorMessage = "Price must be a positive number")
            return
        }

        val currentBike = _uiState.value.selectedBike
        val tankCapacity = currentBike?.fuelTankCapacityLitres ?: 15.0
        val engineCc = currentBike?.engineCc ?: 350
        val windKmh = _uiState.value.liveHeadwindKmh.toDouble()
        val cruiseSpeed = _uiState.value.cruiseSpeedKmh.toDouble()
        val elevation = _uiState.value.elevationGainMeters.toDouble()
        val tankFraction = (_uiState.value.fuelTankPercent / 100.0).coerceIn(0.05, 1.0)

        val smartPrediction = PredictiveFuelAiModel.predictSmartRange(
            tripDistanceKm = dist,
            baseMileageKmpl = mlg,
            tankCapacityLitres = tankCapacity,
            fuelLevelFraction = tankFraction,
            engineCc = engineCc,
            petrolPriceInr = prc,
            headwindKmh = windKmh,
            avgSpeedKmh = cruiseSpeed,
            elevationGainMeters = elevation
        )

        val aiLegacyPrediction = PredictiveFuelAiModel.predictFuelUsage(
            distanceKm = dist,
            baseMileageKmpl = mlg,
            petrolPriceInr = prc,
            elevationGainMeters = elevation,
            avgSpeedKmh = cruiseSpeed
        )

        val bikeName = currentBike?.let { "${it.make} ${it.model}" } ?: "Selected Motorcycle"
        val est = fuelRepository.calculateFuelEstimate(
            distanceKm = dist,
            mileageKmpl = mlg,
            pricePerLitreInr = prc,
            bikeModel = bikeName,
            isManualPrice = _uiState.value.isManualPrice
        )

        _uiState.value = _uiState.value.copy(
            estimate = est,
            smartRange = smartPrediction,
            aiEfficiencyRating = smartPrediction.aiEfficiencyRating,
            fastestRouteCostInr = smartPrediction.estimatedCostInr,
            errorMessage = null
        )
    }
}
