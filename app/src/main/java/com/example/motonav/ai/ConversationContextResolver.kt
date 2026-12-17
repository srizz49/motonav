package com.example.motonav.ai

import com.example.motonav.data.model.ChatMessage
import java.util.Locale

/**
 * Maintains multi-turn conversation memory, resolves follow-up pronouns ("its", "that", "it"),
 * and formats structured prompts for both the on-device LLM and the local fallback engine.
 */
class ConversationContextResolver {

    var activeSubject: String? = null
        private set

    fun clear() {
        activeSubject = null
    }

    /**
     * Updates active subject when user mentions a motorcycle, feature, or noun topic,
     * and resolves follow-up pronouns ("its", "it", "that") against activeSubject.
     */
    fun resolveFollowUp(userPrompt: String): String {
        val clean = userPrompt.trim()
        val lower = clean.lowercase(Locale.getDefault())

        // Detect explicit new subject to track for future follow-ups
        extractSubject(clean)?.let { detected ->
            activeSubject = detected
            return clean
        }

        val subject = activeSubject ?: return clean
        val hasPronoun = Regex("\\b(its|it|that|this bike|this model|the same)\\b").containsMatchIn(lower)
        if (!hasPronoun) return clean

        return when {
            lower.contains("its ") ->
                clean.replace(Regex("\\bits\\b", RegexOption.IGNORE_CASE), "$subject's")
            lower.contains(" it ") || lower.endsWith(" it") || lower.endsWith(" it?") ->
                clean.replace(Regex("\\bit\\b", RegexOption.IGNORE_CASE), subject)
            lower.contains("that") ->
                clean.replace(Regex("\\bthat\\b", RegexOption.IGNORE_CASE), subject)
            else -> "$clean (regarding $subject)"
        }
    }

    private fun extractSubject(prompt: String): String? {
        val lower = prompt.lowercase(Locale.getDefault())
        val knownSubjects = listOf(
            "Yamaha R15 V4" to "yamaha r15 v4",
            "Yamaha R15 V3" to "yamaha r15 v3",
            "Yamaha R15" to "yamaha r15",
            "Yamaha MT-15" to "mt-15",
            "Royal Enfield Himalayan 450" to "himalayan 450",
            "Royal Enfield Himalayan" to "himalayan",
            "Royal Enfield Classic 350" to "classic 350",
            "KTM 390 Adventure" to "390 adventure",
            "KTM Duke 390" to "duke 390",
            "KTM Duke 200" to "duke 200",
            "Bajaj Dominar 400" to "dominar 400",
            "Scenic Route AI" to "scenic route ai",
            "Fuel System AI" to "fuel system",
            "Bike Garage" to "garage",
            "MotoNav" to "motonav",
            "Artificial Intelligence" to "artificial intelligence",
            "Machine Learning" to "machine learning",
            "Android" to "android",
            "OpenStreetMap" to "openstreetmap"
        )
        for ((display, key) in knownSubjects) {
            if (lower.contains(key)) return display
        }

        // Generic "What is <Subject>?" / "Who developed <Subject>?" extraction
        val m = Regex("^(?:what is|who is|explain|tell me about)\\s+(?:the\\s+|a\\s+|an\\s+)?([a-z0-9\\s-]{3,35})[?!.]?$", RegexOption.IGNORE_CASE)
            .find(prompt.trim())
        return m?.groupValues?.get(1)?.trim()
    }

    /**
     * Formats multi-turn prompt for MediaPipe on-device instruction-tuned LLM.
     */
    fun buildLlmPrompt(
        resolvedPrompt: String,
        history: List<ChatMessage>,
        bikeContext: String,
        weatherContext: String,
        locationContext: String
    ): String {
        return buildString {
            append("<|begin_of_text|><|start_header_id|>system<|end_header_id|>\n")
            append("You are MotoNav AI Copilot, a helpful, accurate on-device assistant. ")
            append("Answer ONLY what the user asks, concisely and accurately. Never invent facts. ")
            append("You understand MotoNav features (GPS Navigation, OpenStreetMap, Scenic Route AI, Fuel System AI, Bike Garage) as well as general knowledge, science, coding, and motorcycles.\n")
            if (bikeContext.isNotBlank()) append("User's Active Bike: $bikeContext\n")
            if (weatherContext.isNotBlank()) append("Live Weather: $weatherContext\n")
            if (locationContext.isNotBlank()) append("Current Location: $locationContext\n")
            append("<|eot_id|>")

            for (msg in history.takeLast(6)) {
                val role = if (msg.isFromUser) "user" else "assistant"
                append("<|start_header_id|>$role<|end_header_id|>\n${msg.text}<|eot_id|>")
            }

            append("<|start_header_id|>user<|end_header_id|>\n$resolvedPrompt<|eot_id|>")
            append("<|start_header_id|>assistant<|end_header_id|>\n")
        }
    }
}
