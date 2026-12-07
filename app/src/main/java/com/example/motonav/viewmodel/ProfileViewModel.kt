package com.example.motonav.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motonav.data.model.Bike
import com.example.motonav.data.model.User
import com.example.motonav.data.repository.ProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

data class BikeFormUiState(
    val editingBikeId: String? = null,
    val makeInput: String = "",
    val modelInput: String = "",
    val yearInput: String = "",
    val engineCcInput: String = "",
    val mileageInput: String = "",
    val tankCapacityInput: String = "",
    val registrationInput: String = "",
    val imageUriInput: String = "",
    val isDefault: Boolean = false,
    val isLoading: Boolean = false,
    val saveSuccess: Boolean = false,
    val errorMessage: String? = null
)

class ProfileViewModel(
    private val profileRepository: ProfileRepository
) : ViewModel() {

    val user: StateFlow<User> = profileRepository.user
    val bikes: StateFlow<List<Bike>> = profileRepository.bikes
    val isLoadingBikes: StateFlow<Boolean> = profileRepository.isLoadingBikes

    private val _bikeFormState = MutableStateFlow(BikeFormUiState())
    val bikeFormState: StateFlow<BikeFormUiState> = _bikeFormState.asStateFlow()

    private val _garageMessage = MutableStateFlow<String?>(null)
    val garageMessage: StateFlow<String?> = _garageMessage.asStateFlow()

    private val _garageError = MutableStateFlow<String?>(null)
    val garageError: StateFlow<String?> = _garageError.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            profileRepository.refreshProfile()
            profileRepository.refreshBikes()
        }
    }

    fun clearGarageFeedback() {
        _garageMessage.value = null
        _garageError.value = null
    }

    fun prepareAddBike() {
        _bikeFormState.value = BikeFormUiState(
            isDefault = bikes.value.isEmpty()
        )
    }

    fun prepareEditBike(bike: Bike) {
        _bikeFormState.value = BikeFormUiState(
            editingBikeId = bike.id,
            makeInput = bike.make,
            modelInput = bike.model,
            yearInput = bike.year?.toString() ?: "",
            engineCcInput = bike.engineCc.toString(),
            mileageInput = bike.mileageKmpl.toString(),
            tankCapacityInput = bike.fuelTankCapacityLitres.toString(),
            registrationInput = bike.registrationNumber,
            imageUriInput = bike.imageUri,
            isDefault = bike.isDefault,
            isLoading = false,
            saveSuccess = false,
            errorMessage = null
        )
    }

    fun onMakeChanged(make: String) {
        _bikeFormState.value = _bikeFormState.value.copy(makeInput = make, errorMessage = null)
    }

    fun onModelChanged(model: String) {
        _bikeFormState.value = _bikeFormState.value.copy(modelInput = model, errorMessage = null)
    }

    fun onYearChanged(year: String) {
        _bikeFormState.value = _bikeFormState.value.copy(yearInput = year.filter { it.isDigit() }.take(4), errorMessage = null)
    }

    fun onEngineCcChanged(cc: String) {
        _bikeFormState.value = _bikeFormState.value.copy(engineCcInput = cc.filter { it.isDigit() }.take(4), errorMessage = null)
    }

    fun onMileageChanged(mileage: String) {
        _bikeFormState.value = _bikeFormState.value.copy(mileageInput = mileage, errorMessage = null)
    }

    fun onTankCapacityChanged(cap: String) {
        _bikeFormState.value = _bikeFormState.value.copy(tankCapacityInput = cap, errorMessage = null)
    }

    fun onRegistrationChanged(reg: String) {
        _bikeFormState.value = _bikeFormState.value.copy(registrationInput = reg.uppercase(), errorMessage = null)
    }

    fun onImageUriChanged(uri: String) {
        _bikeFormState.value = _bikeFormState.value.copy(imageUriInput = uri, errorMessage = null)
    }

    fun onDefaultToggled(isDef: Boolean) {
        _bikeFormState.value = _bikeFormState.value.copy(isDefault = isDef)
    }

    fun saveBike() {
        val s = _bikeFormState.value
        if (s.isLoading) return // Prevent rapid double-tap

        val make = s.makeInput.trim()
        val model = s.modelInput.trim()
        val year = s.yearInput.trim().toIntOrNull()
        val engineCc = s.engineCcInput.trim().toIntOrNull()
        val mileage = s.mileageInput.trim().toDoubleOrNull()
        val tank = s.tankCapacityInput.trim().toDoubleOrNull()

        val validationError = when {
            make.isBlank() -> "Bike brand is required."
            model.isBlank() -> "Bike model is required."
            year == null || year < 1950 || year > 2030 -> "Enter a valid model year (1950–2030)."
            engineCc == null || engineCc < 50 || engineCc > 3000 -> "Enter a valid engine capacity (50–3000 cc)."
            mileage == null || mileage <= 0.0 || mileage > 200.0 -> "Enter a valid mileage (greater than 0 km/L)."
            tank == null || tank <= 0.0 || tank > 100.0 -> "Enter a valid fuel tank capacity (greater than 0 L)."
            else -> null
        }

        if (validationError != null) {
            _bikeFormState.value = s.copy(errorMessage = validationError)
            return
        }

        val isEdit = s.editingBikeId != null
        val bikeId = s.editingBikeId ?: "bike_${UUID.randomUUID()}"

        val bikeToSave = Bike(
            id = bikeId,
            make = make,
            model = model,
            year = year,
            mileageKmpl = mileage!!,
            fuelTankCapacityLitres = tank!!,
            engineCc = engineCc!!,
            isDefault = s.isDefault,
            userId = user.value.id,
            registrationNumber = s.registrationInput.trim(),
            imageUri = s.imageUriInput.trim()
        )

        _bikeFormState.value = s.copy(isLoading = true, errorMessage = null, saveSuccess = false)
        viewModelScope.launch {
            val result = profileRepository.addOrUpdateBike(bikeToSave)
            result.onSuccess {
                _garageMessage.value = if (isEdit) "Bike updated successfully." else "Bike added successfully."
                _garageError.value = null
                _bikeFormState.value = _bikeFormState.value.copy(
                    isLoading = false,
                    saveSuccess = true,
                    errorMessage = null
                )
            }.onFailure {
                _bikeFormState.value = _bikeFormState.value.copy(
                    isLoading = false,
                    saveSuccess = false,
                    errorMessage = "Unable to save bike. Please try again."
                )
            }
        }
    }

    fun resetSaveSuccess() {
        _bikeFormState.value = _bikeFormState.value.copy(saveSuccess = false)
    }

    fun deleteBike(bikeId: String) {
        viewModelScope.launch {
            val result = profileRepository.deleteBike(bikeId)
            result.onSuccess {
                _garageMessage.value = "Bike removed from garage."
                _garageError.value = null
            }.onFailure {
                _garageError.value = "Unable to delete bike. Please try again."
            }
        }
    }

    fun setDefaultBike(bikeId: String) {
        viewModelScope.launch {
            profileRepository.setDefaultBike(bikeId)
            _garageMessage.value = "Primary bike updated for Fuel AI & Navigation."
        }
    }

    fun updateBio(bio: String) {
        viewModelScope.launch {
            profileRepository.updateUserBio(bio)
        }
    }
}
