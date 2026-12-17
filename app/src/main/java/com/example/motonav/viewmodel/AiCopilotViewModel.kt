package com.example.motonav.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motonav.ai.LocalLlmStatus
import com.example.motonav.data.local.DataStoreManager
import com.example.motonav.data.model.ChatMessage
import com.example.motonav.data.model.QuickPrompt
import com.example.motonav.data.repository.AiCopilotRepository
import com.example.motonav.data.repository.WeatherRepository
import com.example.motonav.di.AppModule
import com.example.motonav.navigation.VoiceNavigationManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AiCopilotUiState(
    val messages: List<ChatMessage> = emptyList(),
    val inputText: String = "",
    val isLoading: Boolean = false,
    val isVoiceEnabled: Boolean = true,
    val routeBriefing: String = "",
    val isLoadingBriefing: Boolean = false,
    val llmStatus: LocalLlmStatus = LocalLlmStatus.NotDownloaded,
    val quickPrompts: List<QuickPrompt> = listOf(
        QuickPrompt("🌦️", "Weather Safety", "Is it safe to ride in today's weather?"),
        QuickPrompt("🛞", "Tire Pressure", "What should my motorcycle tire pressure be?"),
        QuickPrompt("🛠️", "Overheating", "Why is my motorcycle engine overheating?"),
        QuickPrompt("🏍️", "Countersteering", "Explain how countersteering works in detail"),
        QuickPrompt("⛽", "Fuel Tips", "How to maximize fuel mileage on highway?"),
        QuickPrompt("🎒", "Tour Packing", "What should I pack for a long mountain motorcycle trip?"),
        QuickPrompt("📋", "Pre-Ride Check", "Give me a complete pre-ride safety checklist"),
        QuickPrompt("🛑", "Wet Braking", "Best technique for braking in wet conditions?"),
        QuickPrompt("🔧", "Chain Care", "How often should I clean and lube my bike chain?"),
        QuickPrompt("😂", "Tell a Joke", "Tell me a funny motorcycle joke")
    )
)

class AiCopilotViewModel(
    private val repository: AiCopilotRepository = AppModule.aiCopilotRepository,
    private val weatherRepository: WeatherRepository = AppModule.weatherRepository,
    private val dataStoreManager: DataStoreManager? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiCopilotUiState())
    val uiState: StateFlow<AiCopilotUiState> = _uiState.asStateFlow()

    private var voiceManager: VoiceNavigationManager? = null

    init {
        viewModelScope.launch {
            repository.messages.collect { msgList ->
                _uiState.value = _uiState.value.copy(messages = msgList)
            }
        }
        viewModelScope.launch {
            repository.llmStatus.collect { status ->
                _uiState.value = _uiState.value.copy(llmStatus = status)
            }
        }
    }

    fun initLocalLlm(context: Context) {
        repository.initLocalLlm(context.applicationContext)
    }

    fun importLocalLlmModel(uri: Uri) {
        viewModelScope.launch {
            repository.importLocalModel(uri)
        }
    }

    fun initVoice(context: Context) {
        if (voiceManager == null) {
            voiceManager = VoiceNavigationManager(context.applicationContext)
        }
    }

    fun onInputTextChanged(newText: String) {
        _uiState.value = _uiState.value.copy(inputText = newText)
    }

    fun toggleVoice() {
        val current = _uiState.value.isVoiceEnabled
        _uiState.value = _uiState.value.copy(isVoiceEnabled = !current)
        if (current) {
            voiceManager?.stop()
        }
    }

    fun sendMessage(customPrompt: String? = null) {
        val promptToSend = customPrompt ?: _uiState.value.inputText
        if (promptToSend.isBlank() || _uiState.value.isLoading) return

        _uiState.value = _uiState.value.copy(inputText = "", isLoading = true)

        viewModelScope.launch {
            val weatherData = weatherRepository.currentLocationWeather.value
            val weatherContext = if (weatherData.isLive) {
                "${weatherData.condition}, ${weatherData.currentTempC.toInt()}°C (Feels like ${weatherData.feelsLikeTempC.toInt()}°C), Wind ${weatherData.windSpeedKmh.toInt()} km/h, Rain ${weatherData.rainProbabilityPercent}%"
            } else ""

            val locationContext = weatherData.locationName.ifBlank { "" }

            val bikeList = try { AppModule.profileRepository.bikes.value } catch (_: Exception) { emptyList() }
            val activeBike = bikeList.find { it.isDefault } ?: bikeList.firstOrNull()
            val bikeContext = activeBike?.let {
                "${it.make} ${it.model} (${it.mileageKmpl} km/L, ${it.fuelTankCapacityLitres} L tank)"
            } ?: ""

            val responseText = repository.sendMessage(
                userPrompt = promptToSend,
                locationContext = locationContext,
                weatherContext = weatherContext,
                bikeContext = bikeContext
            )

            _uiState.value = _uiState.value.copy(isLoading = false)

            if (_uiState.value.isVoiceEnabled && responseText.isNotBlank()) {
                // Strip emoji characters for cleaner speech output
                val cleanSpeech = responseText.replace(Regex("[^\\p{L}\\p{N}\\p{P}\\p{Z}]"), "")
                voiceManager?.speak(cleanSpeech.take(280))
            }
        }
    }

    fun clearChat() {
        voiceManager?.stop()
        repository.clearHistory()
    }

    fun generateRouteBriefing(distanceKm: Double, durationMins: Int, destinationName: String) {
        if (distanceKm <= 0 || _uiState.value.isLoadingBriefing) return

        _uiState.value = _uiState.value.copy(isLoadingBriefing = true)

        viewModelScope.launch {
            val weatherData = weatherRepository.currentLocationWeather.value
            val weatherSummary = if (weatherData.isLive) {
                "${weatherData.condition}, ${weatherData.currentTempC.toInt()}°C, Wind ${weatherData.windSpeedKmh.toInt()} km/h, Rain ${weatherData.rainProbabilityPercent}%"
            } else ""

            val briefing = repository.generateRouteBriefing(
                distanceKm = distanceKm,
                durationMins = durationMins,
                destinationName = destinationName,
                weatherSummary = weatherSummary
            )

            _uiState.value = _uiState.value.copy(
                routeBriefing = briefing,
                isLoadingBriefing = false
            )
        }
    }

    fun speakBriefing(briefingText: String? = null) {
        val text = briefingText ?: _uiState.value.routeBriefing
        if (text.isNotBlank()) {
            val cleanSpeech = text.replace(Regex("[^\\p{L}\\p{N}\\p{P}\\p{Z}]"), "")
            voiceManager?.speak(cleanSpeech)
        }
    }

    fun stopVoice() {
        voiceManager?.stop()
    }

    override fun onCleared() {
        super.onCleared()
        voiceManager?.shutdown()
        repository.releaseLlm()
    }
}
