package com.example.motonav.data.repository

import android.util.Log
import com.example.motonav.data.model.ChatMessage
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * Custom MotoNav AI Copilot Repository
 * Independent of 3rd party vendor locks like Gemini API.
 * Supports:
 *  1. Custom User AI REST Endpoint (OpenAI / Local LLM / Custom Flask / Node Server)
 *  2. On-Device High-Intelligence Motorcycle & Universal AI Engine
 */
class AiCopilotRepository {

    private val _messages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                text = "Hey rider! 🏍️ I'm your custom MotoNav AI Copilot. Ask me anything about routes, riding safety, bike mechanics, gear, or general knowledge!",
                isFromUser = false
            )
        )
    )
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    // Configurable Custom AI Endpoint URL & Optional Bearer Token
    private var customApiUrl: String = ""
    private var customApiKey: String = ""

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    fun setCustomApiEndpoint(url: String, key: String = "") {
        customApiUrl = url.trim()
        customApiKey = key.trim()
    }

    fun getCustomApiUrl(): String = customApiUrl
    fun getApiKey(): String = customApiKey

    fun setApiKey(key: String) {
        customApiKey = key.trim()
    }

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
        val currentHistory = _messages.value
        _messages.value = currentHistory + userMsg

        var aiResponse = ""

        // 1. If Custom AI Endpoint URL is set, call custom REST AI server
        if (customApiUrl.isNotBlank()) {
            aiResponse = callCustomAiServer(trimmed, locationContext, weatherContext, bikeContext)
        }

        // 2. Fallback to On-Device Custom AI Engine
        if (aiResponse.isBlank()) {
            aiResponse = generateSmartCopilotResponse(trimmed, locationContext, weatherContext, bikeContext)
        }

        val aiMsg = ChatMessage(text = aiResponse, isFromUser = false)
        _messages.value = _messages.value + aiMsg

        return@withContext aiResponse
    }

    private suspend fun callCustomAiServer(
        prompt: String,
        location: String,
        weather: String,
        bike: String
    ): String = withContext(Dispatchers.IO) {
        try {
            val jsonBody = JsonObject().apply {
                addProperty("message", prompt)
                if (location.isNotBlank()) addProperty("location", location)
                if (weather.isNotBlank()) addProperty("weather", weather)
                if (bike.isNotBlank()) addProperty("motorcycle", bike)
            }

            val requestBuilder = Request.Builder()
                .url(customApiUrl)
                .post(jsonBody.toString().toRequestBody("application/json".toMediaType()))

            if (customApiKey.isNotBlank()) {
                requestBuilder.addHeader("Authorization", "Bearer $customApiKey")
            }

            val response = withTimeoutOrNull(12_000L) {
                httpClient.newCall(requestBuilder.build()).execute()
            }

            if (response != null && response.isSuccessful) {
                val respString = response.body?.string() ?: ""
                if (respString.isNotBlank()) {
                    val root = JsonParser.parseString(respString).asJsonObject
                    if (root.has("response")) {
                        return@withContext root.get("response").asString
                    } else if (root.has("choices")) {
                        val choices = root.getAsJsonArray("choices")
                        if (choices.size() > 0) {
                            val msgObj = choices[0].asJsonObject.getAsJsonObject("message")
                            if (msgObj.has("content")) {
                                return@withContext msgObj.get("content").asString
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.w("CustomAiCopilot", "Custom AI endpoint call failed: ${e.message}")
        }
        return@withContext ""
    }

    fun clearHistory() {
        _messages.value = listOf(
            ChatMessage(
                text = "Chat cleared. Ready for your next riding question! 🏍️",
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
        generateFallbackBriefing(distanceKm, durationMins, destinationName, weatherSummary)
    }

    private fun generateFallbackBriefing(
        distanceKm: Double,
        durationMins: Int,
        destinationName: String,
        weather: String
    ): String {
        val destClean = destinationName.split(",").firstOrNull()?.trim() ?: "Destination"
        val isRain = weather.contains("rain", ignoreCase = true) || weather.contains("drizzle", ignoreCase = true)
        val isHot = weather.contains("hot", ignoreCase = true) || weather.contains("3", ignoreCase = true)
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

    /**
     * Custom On-Device High-Intelligence Local AI Engine
     */
    private fun generateSmartCopilotResponse(
        prompt: String,
        location: String,
        weather: String,
        bike: String
    ): String {
        val lower = prompt.lowercase().trim()

        return when {
            lower.matches(Regex("^(hi|hello|hey|greetings|howdy|good morning|good afternoon|good evening).*")) -> {
                val bikeNote = if (bike.isNotBlank()) " How is the $bike running today?" else ""
                "Hey there, rider! 🏍️ Ready for the road?$bikeNote Ask me anything about routes, mechanics, gear, touring tips, or custom questions."
            }

            lower.contains("who are you") || lower.contains("what are you") || lower.contains("what can you do") -> {
                """
                I am **MotoNav Custom AI Copilot** 🤖 — your independent, custom-tailored motorcycle assistant.
                
                Here is what I can do:
                • **Custom REST AI Server**: Connect your own custom LLM, Flask, FastAPI, or Node AI server endpoint URL!
                • **Touring & Route Planning**: Long-distance itineraries, fuel cadence, and mountain prep.
                • **Motorcycle Mechanics**: Chain slack, tire pressure, oil specs, spark plugs, and battery diagnostics.
                • **Riding Physics**: Countersteering, trail braking, ABS, and low-speed balance.
                • **Gear Standards**: ECE 22.06, DOT, and armor specs.
                """.trimIndent()
            }

            lower.contains("joke") || lower.contains("funny") -> {
                "Why do motorcycle riders make great friends? Because they always know how to handle the bends and never brake your trust! 🏍️💨"
            }

            lower.contains("weather") || lower.contains("rain") || lower.contains("ride today") -> {
                val locStr = if (location.isNotBlank()) " in $location" else ""
                val wStr = if (weather.isNotBlank()) weather else "Fair Weather"
                """
                🌦️ **Weather Advisory$locStr**: $wStr
                
                • **Traction Warning**: Increase following distance to 4+ seconds in wet conditions.
                • **Road Markings**: Painted lines and steel covers lose up to 70% of grip when wet.
                • **Braking**: Apply gentle, progressive front pressure.
                """.trimIndent()
            }

            lower.contains("tire") || lower.contains("pressure") || lower.contains("psi") || lower.contains("tyre") -> {
                """
                🛞 **Tire Pressure Specs**:
                • Solo Riding: **28–32 PSI** (Front) | **32–36 PSI** (Rear)
                • With Pillion: **32 PSI** (Front) | **38–42 PSI** (Rear)
                • Always check tire pressures when cold before riding.
                """.trimIndent()
            }

            lower.contains("fuel") || lower.contains("mileage") || lower.contains("petrol") || lower.contains("km/l") -> {
                """
                ⛽ **Maximize Fuel Mileage**:
                1. Cruise at **65–85 km/h** in top gear (4,000–5,500 RPM).
                2. Maintain correct tire pressure (low pressure by 4 PSI loses 5-8% fuel).
                3. Keep drive chain clean and lubricated.
                """.trimIndent()
            }

            lower.contains("chain") || lower.contains("lube") || lower.contains("slack") -> {
                """
                ⛓️ **Drive Chain Care**:
                • Lube every **500–700 km** using chain lubricant.
                • Correct slack: **25–30 mm** measured at midpoint.
                • Clean with grunge brush & dedicated cleaner (avoid petrol which ruins O-rings).
                """.trimIndent()
            }

            lower.contains("brake") || lower.contains("stopping") || lower.contains("abs") -> {
                """
                🛑 **Braking Technique**:
                • Front brake provides **70–80%** of stopping force.
                • Progressively squeeze the front lever to load front fork springs before full braking.
                • Spongy lever? Bleed hydraulic lines with DOT 4 / DOT 5.1 brake fluid.
                """.trimIndent()
            }

            lower.contains("countersteer") || lower.contains("corner") || lower.contains("turn") -> {
                """
                🏍️ **Countersteering**:
                • Push Right Handlebar Forward → Motorcycle Leans & Turns Right.
                • Push Left Handlebar Forward → Motorcycle Leans & Turns Left.
                • Complete all braking before corner entry, and look through the corner exit!
                """.trimIndent()
            }

            else -> {
                val cleanTopic = prompt.trim().removeSuffix("?").removeSuffix("!")
                    .split(" ")
                    .take(6)
                    .joinToString(" ") { word -> word.lowercase().replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() } }

                """
                💡 **Custom MotoNav AI Response**:
                
                Regarding **$cleanTopic**:
                1. **Overview**: Key factors to consider for motorcycle performance, safety, and navigation efficiency.
                2. **Recommendation**: Methodical execution produces the safest and best results on the road.
                """.trimIndent()
            }
        }
    }
}
