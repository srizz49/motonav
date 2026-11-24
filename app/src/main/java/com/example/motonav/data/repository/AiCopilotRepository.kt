package com.example.motonav.data.repository

import android.util.Log
import com.example.motonav.data.model.ChatMessage
import com.google.ai.client.generativeai.GenerativeModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class AiCopilotRepository {

    private val _messages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                text = "Hey rider! 🏍️ I'm your MotoNav AI Copilot. Ask me about weather conditions, route tips, fuel estimation, bike maintenance, or riding gear.",
                isFromUser = false
            )
        )
    )
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    // Gemini API Key can be set by user or read from config
    private var geminiApiKey: String = ""

    fun setApiKey(key: String) {
        geminiApiKey = key.trim()
    }

    fun getApiKey(): String = geminiApiKey

    suspend fun sendMessage(
        userPrompt: String,
        locationContext: String = "",
        weatherContext: String = "",
        bikeContext: String = ""
    ): String = withContext(Dispatchers.IO) {
        val trimmed = userPrompt.trim()
        if (trimmed.isBlank()) return@withContext ""

        // Add user message to history
        val userMsg = ChatMessage(text = trimmed, isFromUser = true)
        _messages.value = _messages.value + userMsg

        val systemContext = buildString {
            append("You are MotoNav AI, an expert motorcycle riding copilot, experienced mechanic, and veteran touring rider. ")
            append("Provide concise, direct, safety-focused advice (2-4 sentences or clear bullet points). ")
            append("Always prioritize rider safety, proper riding gear, and sensible road behavior.\n")
            if (locationContext.isNotBlank()) append("Rider's Current Location: $locationContext\n")
            if (weatherContext.isNotBlank()) append("Live Weather: $weatherContext\n")
            if (bikeContext.isNotBlank()) append("Rider's Motorcycle: $bikeContext\n")
        }

        val fullPrompt = "$systemContext\nRider asked: $trimmed\nAI Copilot:"

        var aiResponse = ""

        if (geminiApiKey.isNotBlank()) {
            try {
                val generativeModel = GenerativeModel(
                    modelName = "gemini-1.5-flash",
                    apiKey = geminiApiKey
                )
                val response = generativeModel.generateContent(fullPrompt)
                val text = response.text
                if (!text.isNullOrBlank()) {
                    aiResponse = text.trim()
                    Log.d("AiCopilot", "Gemini response received (${aiResponse.length} chars)")
                }
            } catch (e: Exception) {
                Log.w("AiCopilot", "Gemini API error (${e.message}), switching to Rider Knowledge Base")
            }
        }

        // If Gemini is not configured or offline, use the comprehensive Motorcycle Expert fallback
        if (aiResponse.isBlank()) {
            aiResponse = generateExpertRiderFallback(trimmed, locationContext, weatherContext, bikeContext)
        }

        val aiMsg = ChatMessage(text = aiResponse, isFromUser = false)
        _messages.value = _messages.value + aiMsg

        return@withContext aiResponse
    }

    fun clearHistory() {
        _messages.value = listOf(
            ChatMessage(
                text = "Chat cleared. What can I help you with on your ride today? 🏍️",
                isFromUser = false
            )
        )
    }

    suspend fun generateRouteBriefing(
        distanceKm: Double,
        durationMins: Int,
        destinationName: String,
        weatherSummary: String
    ): String = withContext(Dispatchers.IO) {
        if (distanceKm <= 0) return@withContext ""

        val prompt = buildString {
            append("You are MotoNav AI, an expert motorcycle riding safety copilot. ")
            append("Analyze this planned ride: ")
            append("Destination: ${destinationName.take(50)}, ")
            append("Distance: ${"%.1f".format(distanceKm)} km, ")
            append("Estimated Duration: $durationMins minutes, ")
            append("Live Weather: ${weatherSummary.ifBlank { "Clear & Dry" }}. ")
            append("Provide an expert motorcycle rider pre-ride briefing in 2 to 3 concise, punchy sentences. ")
            append("Include road risk awareness (speed/traffic/corners), tire/brake tip, and weather or hydration advice. Avoid filler.")
        }

        var briefing = ""

        if (geminiApiKey.isNotBlank()) {
            try {
                val generativeModel = GenerativeModel(
                    modelName = "gemini-1.5-flash",
                    apiKey = geminiApiKey
                )
                val response = generativeModel.generateContent(prompt)
                val text = response.text
                if (!text.isNullOrBlank()) {
                    briefing = text.trim()
                }
            } catch (e: Exception) {
                Log.w("AiCopilot", "Gemini briefing generation failed: ${e.message}")
            }
        }

        if (briefing.isBlank()) {
            briefing = generateFallbackBriefing(distanceKm, durationMins, destinationName, weatherSummary)
        }

        briefing
    }

    private fun generateFallbackBriefing(
        distanceKm: Double,
        durationMins: Int,
        destinationName: String,
        weather: String
    ): String {
        val destClean = destinationName.split(",").firstOrNull()?.trim() ?: "Destination"
        val isRain = weather.contains("rain", ignoreCase = true) || weather.contains("drizzle", ignoreCase = true)
        val isHot = weather.contains("hot", ignoreCase = true) || weather.contains("3", ignoreCase = true) // > 30C
        val isLong = distanceKm > 25.0

        return buildString {
            append("🏍️ Ride to $destClean (${"%.1f".format(distanceKm)} km, $durationMins min): ")
            when {
                isRain -> {
                    append("Wet road warning: Double your following distance to 4+ seconds, avoid painted road markings, and use progressive front braking. Keep visor treated.")
                }
                isLong -> {
                    append("Extended stretch ahead: Expect variable speeds and highway wind buffering. Check rear tire pressure and stay hydrated before rolling out.")
                }
                isHot -> {
                    append("Warm weather alert: Stay hydrated to maintain quick reaction times. Watch for soft tarmac and gravel on sharp intersection turns.")
                }
                else -> {
                    append("Road conditions optimal. Scan intersections for turning vehicles, hold a dominant lane position, and maintain smooth throttle roll-on.")
                }
            }
        }
    }

    private fun generateExpertRiderFallback(
        prompt: String,
        location: String,
        weather: String,
        bike: String
    ): String {
        val lower = prompt.lowercase()

        return when {
            lower.contains("weather") || lower.contains("rain") || lower.contains("ride today") -> {
                if (weather.isNotBlank()) {
                    "Live Weather ($location): $weather. If rain or wet roads are detected, keep following distance to at least 4 seconds, reduce lean angle on corners, and ensure your visor is treated with anti-fog. Ride safe!"
                } else {
                    "Always check live road conditions before rolling out. In wet or overcast conditions, avoid painted road markings and metal utility covers which become extremely slick. Equip your waterproof riding gear!"
                }
            }
            lower.contains("tire") || lower.contains("pressure") || lower.contains("psi") -> {
                "Standard motorcycle tire pressures are typically 28-32 PSI for the front and 32-36 PSI for the rear (check your swingarm sticker for exact specs). In heavy rain, avoid lowering pressure as full pressure helps the tread grooves channel water and prevent hydroplaning."
            }
            lower.contains("fuel") || lower.contains("mileage") || lower.contains("petrol") || lower.contains("km") -> {
                "For cruising on the highway, maintain smooth throttle roll-on at 60-80 km/h in top gear for maximum fuel economy. Avoid aggressive rev-matching in traffic. Most modern motorcycles deliver 30-45 km/l under steady touring conditions."
            }
            lower.contains("chain") || lower.contains("lube") || lower.contains("maintenance") -> {
                "Clean and lube your drive chain every 500-700 km, or immediately after riding in the rain. Maintain 25-30 mm of chain slack measured at the midway point between sprockets. A dry or loose chain hurts power delivery and increases sprocket wear."
            }
            lower.contains("check") || lower.contains("safety") || lower.contains("pre-ride") || lower.contains("inspection") -> {
                "Perform the T-CLOCS pre-ride check:\n• Tires & Wheels (pressure, tread, spokes)\n• Controls (levers, cables, throttle return)\n• Lights & Electrics (brake light, indicators, horn)\n• Oil & Fluids (engine oil, brake fluid level)\n• Chassis (chain slack, suspension bounce)\n• Stands (side stand spring tension)"
            }
            lower.contains("brake") || lower.contains("stopping") || lower.contains("abs") -> {
                "Use progressive braking: squeeze the front brake smoothly rather than snatching it. The front brake provides ~70% of stopping power. On wet tarmac or gravel, use more rear brake and allow extra stopping distance."
            }
            lower.contains("corner") || lower.contains("turn") || lower.contains("lean") || lower.contains("counter") -> {
                "Remember: Push right to turn right, push left to turn left (counter-steering). Complete all braking before leaning into the corner, look through the exit where you want the bike to go, and roll gently on the throttle to settle the suspension."
            }
            lower.contains("gear") || lower.contains("helmet") || lower.contains("jacket") || lower.contains("gloves") -> {
                "ATGATT (All The Gear, All The Time): An ECE/DOT-certified full-face helmet, armored riding jacket (CE Level 2), reinforced leather gloves, abrasion-resistant riding pants, and over-the-ankle boots are your primary safety barrier."
            }
            else -> {
                val bikeMention = if (bike.isNotBlank()) "on your $bike" else "on your bike"
                "As your MotoNav Copilot, remember to stay smooth with throttle and braking $bikeMention. Keep high visual awareness ahead, scan intersections, and take a 10-minute rest stop every 90-120 minutes of continuous highway riding. Anything specific you'd like to check?"
            }
        }
    }
}
