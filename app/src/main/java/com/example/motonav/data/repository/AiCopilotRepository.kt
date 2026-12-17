package com.example.motonav.data.repository

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.motonav.ai.ConversationContextResolver
import com.example.motonav.ai.LocalLlmInferenceManager
import com.example.motonav.ai.LocalLlmStatus
import com.example.motonav.ai.OfflineMlChatbotEngine
import com.example.motonav.data.model.ChatMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * MotoNav 100% On-Device AI Copilot Repository
 *
 * Uses:
 *  1. MediaPipe LlmInference (local quantized instruction-tuned .task model) with token streaming
 *  2. ConversationContextResolver for multi-turn memory & follow-up pronoun resolution
 *  3. OfflineMlChatbotEngine for deterministic MotoNav Fuel/Garage/Scenic RAG & low-RAM fallback
 *
 * Zero Gemini API, zero OpenAI API, zero cloud AI dependencies.
 */
class AiCopilotRepository {

    private val _messages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                text = "Hey rider! 🏍️ I'm your local MotoNav AI Copilot. Ask me about MotoNav features, motorcycle specs & mileage, fuel costs, riding safety, or general knowledge.",
                isFromUser = false
            )
        )
    )
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val offlineMlEngine = OfflineMlChatbotEngine()
    private val contextResolver = ConversationContextResolver()
    private var localLlmManager: LocalLlmInferenceManager? = null

    private val _llmStatus = MutableStateFlow<LocalLlmStatus>(LocalLlmStatus.NotDownloaded)
    val llmStatus: StateFlow<LocalLlmStatus> = _llmStatus.asStateFlow()

    fun initLocalLlm(context: Context): LocalLlmInferenceManager {
        val mgr = localLlmManager ?: LocalLlmInferenceManager(context.applicationContext).also {
            localLlmManager = it
        }
        _llmStatus.value = mgr.status.value
        return mgr
    }

    fun refreshLlmStatus() {
        localLlmManager?.let {
            it.refreshStatus()
            _llmStatus.value = it.status.value
        }
    }

    suspend fun importLocalModel(uri: Uri): Result<Unit> {
        val mgr = localLlmManager
            ?: return Result.failure(IllegalStateException("Local LLM manager not initialized."))
        val res = mgr.importModelFromUri(uri)
        _llmStatus.value = mgr.status.value
        return res
    }

    suspend fun sendMessage(
        userPrompt: String,
        locationContext: String = "",
        weatherContext: String = "",
        bikeContext: String = ""
    ): String = withContext(Dispatchers.IO) {
        val trimmed = userPrompt.trim()
        if (trimmed.isBlank()) return@withContext ""

        val userMsg = ChatMessage(text = trimmed, isFromUser = true)
        val historyBeforeTurn = _messages.value
        _messages.value = historyBeforeTurn + userMsg

        // Resolve follow-ups ("its", "it", "that") from conversation history
        val resolvedPrompt = contextResolver.resolveFollowUp(trimmed)

        // Check deterministic MotoNav / Math / Bike-Spec / Knowledge Engine first
        val mlResult = offlineMlEngine.processQuery(
            prompt = resolvedPrompt,
            locationContext = locationContext,
            weatherContext = weatherContext,
            bikeContext = bikeContext
        )
        Log.d("MotoNavLocalAi", "Resolved='$resolvedPrompt' intent=${mlResult.predictedIntent}")

        val isExactDeterministic = mlResult.predictedIntent == OfflineMlChatbotEngine.Intent.FUEL_CALCULATION ||
            mlResult.responseText.startsWith("📏") ||
            mlResult.responseText.startsWith("🧮")

        val streamingId = UUID.randomUUID().toString()
        var finalReply: String? = null

        // 1. Use local MediaPipe LLM Inference for open-ended & conversational generation if model is ready
        val mgr = localLlmManager
        if (!isExactDeterministic && mgr != null && mgr.isModelPresent()) {
            val llmPrompt = contextResolver.buildLlmPrompt(
                resolvedPrompt = resolvedPrompt,
                history = historyBeforeTurn,
                bikeContext = bikeContext,
                weatherContext = weatherContext,
                locationContext = locationContext
            )
            // Insert placeholder message for progressive streaming
            _messages.value = _messages.value + ChatMessage(id = streamingId, text = "", isFromUser = false)
            finalReply = mgr.generateStreaming(llmPrompt) { partial ->
                _messages.value = _messages.value.map { msg ->
                    if (msg.id == streamingId) msg.copy(text = partial) else msg
                }
            }
            _llmStatus.value = mgr.status.value
            if (finalReply.isNullOrBlank()) {
                _messages.value = _messages.value.filterNot { it.id == streamingId }
            }
        }

        // 2. Graceful fallback to OfflineMlChatbotEngine (with progressive display) if LLM isn't loaded/supported
        if (finalReply.isNullOrBlank()) {
            finalReply = mlResult.responseText
            val words = finalReply.split(" ")
            _messages.value = _messages.value + ChatMessage(id = streamingId, text = "", isFromUser = false)
            if (words.size > 6) {
                val acc = StringBuilder()
                words.forEachIndexed { idx, w ->
                    if (idx > 0) acc.append(" ")
                    acc.append(w)
                    if (idx % 4 == 0 || idx == words.lastIndex) {
                        _messages.value = _messages.value.map { msg ->
                            if (msg.id == streamingId) msg.copy(text = acc.toString()) else msg
                        }
                        delay(18)
                    }
                }
            } else {
                _messages.value = _messages.value.map { msg ->
                    if (msg.id == streamingId) msg.copy(text = finalReply) else msg
                }
            }
        }

        return@withContext finalReply
    }

    fun clearHistory() {
        contextResolver.clear()
        _messages.value = listOf(
            ChatMessage(
                text = "Chat cleared. Ready for your next question! 🏍️",
                isFromUser = false
            )
        )
    }

    fun releaseLlm() {
        localLlmManager?.release()
        refreshLlmStatus()
    }

    suspend fun generateRouteBriefing(
        distanceKm: Double,
        durationMins: Int,
        destinationName: String,
        weatherSummary: String
    ): String = withContext(Dispatchers.IO) {
        if (distanceKm <= 0) return@withContext ""
        val destClean = destinationName.split(",").firstOrNull()?.trim() ?: "Destination"
        val isRain = weatherSummary.contains("rain", ignoreCase = true) || weatherSummary.contains("drizzle", ignoreCase = true)
        val isLong = distanceKm > 25.0

        buildString {
            append("🏍️ Ride to $destClean (${"%.1f".format(distanceKm)} km, $durationMins min): ")
            when {
                isRain -> append("Wet road warning: Double following distance to 4+ seconds and use progressive braking.")
                isLong -> append("Extended stretch ahead: Check tire pressure and stay hydrated before rolling out.")
                else -> append("Road conditions optimal. Scan intersections and maintain smooth throttle roll-on.")
            }
        }
    }
}
