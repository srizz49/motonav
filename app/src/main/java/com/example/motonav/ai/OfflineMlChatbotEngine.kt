package com.example.motonav.ai

import java.util.Locale

/**
 * MotoNav On-Device Knowledge, Bike-Spec, Math & Fallback Engine.
 *
 * Used alongside LocalLlmInferenceManager (MediaPipe LlmInference) when:
 *  - Performing deterministic fuel/math/unit calculations with the user's real Garage bike
 *  - Answering MotoNav-specific feature questions accurately
 *  - Running on devices where the .task LLM model is not yet imported or RAM is < 3 GB
 *
 * Never invents facts and never returns unrelated motorcycle tips for unrelated questions.
 */
class OfflineMlChatbotEngine {

    enum class Intent {
        GREETING,
        IDENTITY,
        MOTONAV_ABOUT,
        MOTONAV_SCENIC_EXPLAIN,
        MOTONAV_SCENIC_SCORING,
        MOTONAV_FASTEST_VS_SCENIC,
        MOTONAV_NAVIGATION_MAP,
        MOTONAV_GARAGE,
        BIKE_SPEC_MILEAGE,
        BIKE_MECHANICS_TIRES,
        BIKE_MECHANICS_CHAIN,
        BIKE_MECHANICS_OIL,
        BIKE_MECHANICS_BRAKES,
        BIKE_MECHANICS_BATTERY,
        BIKE_MECHANICS_CLUTCH,
        BIKE_MECHANICS_SPARK_PLUG,
        BIKE_MECHANICS_OVERHEAT,
        RIDING_SAFETY_COUNTERSTEER,
        RIDING_SAFETY_TRAIL_BRAKE,
        RIDING_SAFETY_LOW_SPEED,
        RIDING_SAFETY_WET_ROADS,
        RIDER_GEAR_STANDARDS,
        TOURING_PACKING,
        WEATHER_ADVISORY,
        FUEL_CALCULATION,
        FUEL_EFFICIENCY,
        GENERAL_KNOWLEDGE,
        JOKE,
        UNKNOWN
    }

    data class ExtractedEntities(
        val bikeModel: String? = null,
        val locationName: String? = null,
        val weatherCondition: String? = null,
        val distanceKm: Double? = null
    )

    data class MlPredictionResult(
        val predictedIntent: Intent,
        val confidenceScore: Double,
        val responseText: String,
        val extractedEntities: ExtractedEntities
    )

    private data class BikeSpec(
        val displayName: String,
        val summary: String,
        val mileageKmpl: String,
        val engineCc: String
    )

    private val bikeSpecs = listOf(
        BikeSpec("Yamaha R15 V3", "The **Yamaha YZF-R15 V3** is a 155cc liquid-cooled sport motorcycle featuring Variable Valve Actuation (VVA) and an assist & slipper clutch.", "40–48 km/L (up to ~50 km/L on highway)", "155cc"),
        BikeSpec("Yamaha R15 V4", "The **Yamaha YZF-R15 V4** is a 155cc sport motorcycle with USD front forks, traction control, and quickshifter (M/select variants).", "40–48 km/L", "155cc"),
        BikeSpec("Yamaha R15", "The **Yamaha R15** is a popular 155cc sporty motorcycle known for agile handling and VVA efficiency.", "40–50 km/L depending on riding conditions and version", "155cc"),
        BikeSpec("Yamaha MT-15", "The **Yamaha MT-15** is a naked streetfighter sharing the R15's 155cc VVA liquid-cooled engine.", "42–48 km/L", "155cc"),
        BikeSpec("Royal Enfield Himalayan 450", "The **Royal Enfield Himalayan 450** is a 452cc liquid-cooled adventure tourer built for highways and mountain trails.", "28–32 km/L", "452cc"),
        BikeSpec("Royal Enfield Classic 350", "The **Royal Enfield Classic 350** is a 349cc J-series cruiser motorcycle tuned for relaxed torque.", "32–38 km/L", "349cc"),
        BikeSpec("KTM 390 Adventure", "The **KTM 390 Adventure** is a 373cc/399cc dual-sport adventure tourer with long-travel suspension.", "26–30 km/L", "373cc–399cc"),
        BikeSpec("KTM Duke 200", "The **KTM 200 Duke** is a lightweight 199.5cc naked street motorcycle.", "32–36 km/L", "199.5cc"),
        BikeSpec("Bajaj Dominar 400", "The **Bajaj Dominar 400** is a 373cc sports tourer designed for highway cruising.", "25–30 km/L", "373cc")
    )

    private val intentTrainingCorpus = mapOf(
        Intent.GREETING to listOf("hi", "hello", "hey", "greetings", "good morning", "good afternoon", "good evening"),
        Intent.IDENTITY to listOf("who are you", "what are you", "what can you do", "your name"),
        Intent.BIKE_MECHANICS_TIRES to listOf("tire", "tyre", "pressure", "psi", "tread", "puncture"),
        Intent.BIKE_MECHANICS_CHAIN to listOf("chain", "slack", "sprocket", "lubricate", "lube"),
        Intent.BIKE_MECHANICS_OIL to listOf("engine oil", "viscosity", "10w40", "15w50", "jaso"),
        Intent.BIKE_MECHANICS_BRAKES to listOf("brake", "abs", "spongy", "rotor", "bleed"),
        Intent.BIKE_MECHANICS_BATTERY to listOf("battery", "stator", "voltage", "crank"),
        Intent.BIKE_MECHANICS_CLUTCH to listOf("clutch", "gearbox", "shifting", "slipping"),
        Intent.BIKE_MECHANICS_SPARK_PLUG to listOf("spark plug", "misfire", "ignition"),
        Intent.BIKE_MECHANICS_OVERHEAT to listOf("overheat", "overheating", "radiator", "coolant"),
        Intent.RIDING_SAFETY_COUNTERSTEER to listOf("countersteer", "countersteering", "cornering", "apex"),
        Intent.RIDING_SAFETY_TRAIL_BRAKE to listOf("trail brake", "trail braking"),
        Intent.RIDING_SAFETY_LOW_SPEED to listOf("u-turn", "low speed", "friction zone"),
        Intent.RIDING_SAFETY_WET_ROADS to listOf("wet road", "hydroplane", "monsoon", "slippery"),
        Intent.RIDER_GEAR_STANDARDS to listOf("helmet", "ece 22.06", "armor", "jacket", "gloves", "boots"),
        Intent.TOURING_PACKING to listOf("touring", "luggage", "saddlebags", "packing", "checklist"),
        Intent.WEATHER_ADVISORY to listOf("weather", "temperature", "forecast", "wind speed"),
        Intent.FUEL_EFFICIENCY to listOf("maximize mileage", "save fuel", "fuel efficiency", "fuel tips"),
        Intent.JOKE to listOf("joke", "funny", "laugh")
    )

    private val stopWords = setOf(
        "is", "in", "on", "at", "to", "of", "for", "the", "and", "or", "an", "it",
        "my", "me", "we", "you", "do", "can", "how", "what", "why", "who", "where",
        "when", "this", "that", "with", "from", "are", "was", "were", "does", "did",
        "will", "would", "should", "could", "have", "has", "had", "be", "been", "tell",
        "about", "give", "please", "explain", "define", "difference", "between"
    )

    fun processQuery(
        prompt: String,
        locationContext: String = "",
        weatherContext: String = "",
        bikeContext: String = ""
    ): MlPredictionResult {
        val cleanPrompt = normalizeSpelling(prompt.trim())
        val tokens = tokenize(cleanPrompt)
        val entities = extractEntities(cleanPrompt, locationContext, weatherContext, bikeContext)

        val (predictedIntent, confidence) = classifyIntent(cleanPrompt, tokens)
        val response = generateResponse(predictedIntent, cleanPrompt, entities, bikeContext, weatherContext)

        return MlPredictionResult(
            predictedIntent = predictedIntent,
            confidenceScore = confidence,
            responseText = response,
            extractedEntities = entities
        )
    }

    private fun normalizeSpelling(input: String): String {
        return input
            .replace(Regex("\\bmilage\\b", RegexOption.IGNORE_CASE), "mileage")
            .replace(Regex("\\bmilege\\b", RegexOption.IGNORE_CASE), "mileage")
            .replace(Regex("\\bcaluclate\\b", RegexOption.IGNORE_CASE), "calculate")
            .replace(Regex("\\bcalcualte\\b", RegexOption.IGNORE_CASE), "calculate")
            .replace(Regex("\\bscenic\\s+rout\\b", RegexOption.IGNORE_CASE), "scenic route")
            .replace(Regex("\\bsenic\\b", RegexOption.IGNORE_CASE), "scenic")
            .replace(Regex("\\bmoto\\s*nav\\b", RegexOption.IGNORE_CASE), "motonav")
    }

    private fun tokenize(text: String): List<String> {
        val raw = text.lowercase(Locale.getDefault())
            .replace(Regex("[^a-z0-9\\s-]"), " ")
            .split("\\s+".toRegex())
            .filter { it.isNotBlank() }
        if (raw.size <= 3 && raw.any { it == "hi" || it == "hey" || it == "hello" }) {
            return raw
        }
        return raw.filter { it.length >= 3 && it !in stopWords }
    }

    private fun classifyIntent(cleanPrompt: String, tokens: List<String>): Pair<Intent, Double> {
        val lower = cleanPrompt.lowercase(Locale.getDefault())

        // Exact MotoNav & Benchmark Domain Classification first
        when {
            lower.contains("scenic score") || (lower.contains("scenic") && lower.contains("calculat")) ->
                return Intent.MOTONAV_SCENIC_SCORING to 0.96
            lower.contains("fastest") && lower.contains("scenic") ->
                return Intent.MOTONAV_FASTEST_VS_SCENIC to 0.96
            lower.contains("scenic route") || (lower.contains("scenic") && lower.contains("ai")) ->
                return Intent.MOTONAV_SCENIC_EXPLAIN to 0.95
            (lower.contains("what is motonav") || lower.contains("about motonav") || lower == "motonav") ->
                return Intent.MOTONAV_ABOUT to 0.95
            (lower.contains("openstreetmap") || lower.contains("gps navigation") || lower.contains("live map")) ->
                return Intent.MOTONAV_NAVIGATION_MAP to 0.92
            (lower.contains("bike garage") || lower.contains("add bike") || lower.contains("garage")) ->
                return Intent.MOTONAV_GARAGE to 0.92
            (lower.contains("fuel") || lower.contains("petrol") || lower.contains("cost")) &&
                (Regex("\\d").containsMatchIn(lower) || lower.contains("calculate") || lower.contains("trip")) ->
                return Intent.FUEL_CALCULATION to 0.94
            findBikeSpec(lower) != null ->
                return Intent.BIKE_SPEC_MILEAGE to 0.94
            matchGeneralKnowledge(lower) != null ->
                return Intent.GENERAL_KNOWLEDGE to 0.92
        }

        if (tokens.isEmpty()) return Pair(Intent.UNKNOWN, 0.0)

        var bestIntent = Intent.UNKNOWN
        var maxScore = 0.0

        for ((intent, keywords) in intentTrainingCorpus) {
            if (intent == Intent.GREETING && tokens.size > 4) continue
            var matchCount = 0
            for (token in tokens) {
                val matched = keywords.any { kw ->
                    val kwWords = kw.split(" ")
                    token == kw ||
                        kwWords.any { w -> w == token || (token.length >= 4 && w.startsWith(token)) || (w.length >= 4 && token.startsWith(w)) }
                }
                if (matched) matchCount++
            }
            if (matchCount == 0) continue
            val score = matchCount.toDouble() / (tokens.size.toDouble() + 0.1)
            if (score > maxScore) {
                maxScore = score
                bestIntent = intent
            }
        }

        if (maxScore == 0.0) return Pair(Intent.UNKNOWN, 0.0)
        val normalizedConfidence = (maxScore * 1.5).coerceIn(0.2, 0.98)
        return Pair(bestIntent, normalizedConfidence)
    }

    private fun findBikeSpec(lower: String): BikeSpec? {
        return bikeSpecs.firstOrNull { lower.contains(it.displayName.lowercase(Locale.getDefault())) }
            ?: when {
                lower.contains("r15 v3") -> bikeSpecs[0]
                lower.contains("r15 v4") -> bikeSpecs[1]
                lower.contains("r15") -> bikeSpecs[2]
                lower.contains("mt-15") || lower.contains("mt15") -> bikeSpecs[3]
                lower.contains("himalayan 450") -> bikeSpecs[4]
                lower.contains("classic 350") -> bikeSpecs[5]
                lower.contains("390 adventure") -> bikeSpecs[6]
                lower.contains("duke 200") -> bikeSpecs[7]
                lower.contains("dominar 400") -> bikeSpecs[8]
                else -> null
            }
    }

    private fun matchGeneralKnowledge(lower: String): String? {
        return when {
            lower.contains("artificial intelligence") || lower == "what is ai" || lower == "ai" ->
                "🤖 **Artificial Intelligence (AI)** is the field of computer science focused on building systems capable of performing tasks that typically require human intelligence—such as understanding language, recognizing patterns, reasoning, and making decisions."
            lower.contains("machine learning") ->
                "🧠 **Machine Learning in Simple Words**: Instead of programming every rule manually, you feed a computer lots of examples so it learns patterns on its own and can make predictions or decisions on new data."
            lower.contains("developed android") || lower.contains("created android") || lower.contains("who made android") ->
                "📱 **Android** was originally founded in 2003 by **Andy Rubin, Rich Miner, Nick Sears, and Chris White** (Android Inc.), and was acquired and developed into the modern mobile OS by **Google** in 2005."
            lower.contains("capital of japan") ->
                "🇯🇵 The capital of Japan is **Tokyo**."
            lower.contains("capital of india") ->
                "🇮🇳 The capital of India is **New Delhi**."
            lower.contains("capital of france") ->
                "🇫🇷 The capital of France is **Paris**."
            lower.contains("capital of uk") || lower.contains("capital of england") ->
                "🇬🇧 The capital of the United Kingdom is **London**."
            lower.contains("capital of usa") || lower.contains("capital of united states") ->
                "🇺🇸 The capital of the United States is **Washington, D.C.**."
            lower.contains("speed of light") ->
                "⚡ **Speed of Light**: Approximately **299,792,458 m/s** (~300,000 km/s) in a vacuum."
            lower.contains("gravity") ->
                "🌍 **Earth's Gravity (g)**: Approximately **9.81 m/s²** at sea level."
            else -> null
        }
    }

    private fun extractEntities(
        prompt: String,
        locationContext: String,
        weatherContext: String,
        bikeContext: String
    ): ExtractedEntities {
        val lower = prompt.lowercase(Locale.getDefault())
        val distMatch = Regex("(\\d+(?:\\.\\d+)?)\\s*(km|kms|kilometer|kilometres)").find(lower)
        val distKm = distMatch?.groupValues?.get(1)?.toDoubleOrNull()

        return ExtractedEntities(
            bikeModel = bikeContext.ifBlank { findBikeSpec(lower)?.displayName },
            locationName = locationContext.ifBlank { null },
            weatherCondition = weatherContext.ifBlank { null },
            distanceKm = distKm
        )
    }

    private fun generateResponse(
        intent: Intent,
        rawPrompt: String,
        entities: ExtractedEntities,
        bikeContext: String,
        weatherContext: String
    ): String {
        val lower = rawPrompt.lowercase(Locale.getDefault())
        val bikeStr = entities.bikeModel?.let { " for **$it**" } ?: ""

        // Always evaluate math or unit conversions first
        evaluateOfflineMathOrConversion(rawPrompt)?.let { return it }

        return when (intent) {
            Intent.GREETING ->
                "Hey rider! 🏍️ How can I help you today? Ask me about MotoNav features, bike specs & mileage, fuel costs, riding tips, or general knowledge."

            Intent.IDENTITY ->
                "🤖 I'm **MotoNav AI Copilot**, your on-device assistant. I work locally with MediaPipe LLM Inference (when model is loaded), MotoNav's Garage/Fuel/Scenic AI context, and offline knowledge—with zero cloud or Gemini APIs."

            Intent.MOTONAV_ABOUT ->
                "🏍️ **MotoNav** is a smart motorcycle navigation and trip-planning app featuring **live OpenStreetMap GPS navigation**, **Scenic Route AI**, **Fuel System AI** (range & trip cost predictions), **Bike Garage** management with Cloud Firestore sync, live weather alerts, and an on-device **AI Copilot**."

            Intent.MOTONAV_SCENIC_EXPLAIN ->
                "🗺️ **Scenic Route AI** analyzes real OpenStreetMap (OSRM) route alternatives to find the most enjoyable motorcycle ride rather than just the shortest highway. It evaluates curves, natural surroundings, urban density, landscape diversity, and road type—showing you a transparent score breakdown before you ride."

            Intent.MOTONAV_SCENIC_SCORING ->
                "📊 **How Scenic Score (0–100) Is Calculated:**\n• **Curve & Twistiness Density (30%)** — meaningful bends (>5° bearing change) per km\n• **Greenery & Natural Surroundings (25%)** — OSM forests, meadows, water & peaks\n• **Low Urban Density (20%)** — avoids congested city/residential grids\n• **Landscape & Terrain Diversity (15%)** — variety of natural environments & terrain change\n• **Motorcycle Road Suitability (10%)** — favors open winding roads over monotonous expressways"

            Intent.MOTONAV_FASTEST_VS_SCENIC ->
                "⚡ **Fastest vs Scenic Route:**\n• **Fastest Route** prioritizes minimum transit time and straight highways/expressways.\n• **Scenic Route AI** prioritizes twistier roads, lower urban congestion, and greener natural surroundings—even if it adds a small, acceptable detour."

            Intent.MOTONAV_NAVIGATION_MAP ->
                "🧭 **GPS Navigation & OpenStreetMap:** MotoNav uses **osmdroid** OpenStreetMap raster tiles, **Nominatim** destination search, **OSRM** turn-by-turn routing, and dual **FusedLocationProvider + native GPS** updates for live speed, bearing, and voice-guided navigation."

            Intent.MOTONAV_GARAGE ->
                "🔧 **Bike Garage:** Add and manage your motorcycles (make, model, year, CC, mileage, tank size, and default bike) synced per user via **Cloud Firestore**. Your default bike automatically powers Fuel System AI and Copilot fuel estimates."

            Intent.FUEL_CALCULATION -> {
                val dist = entities.distanceKm ?: 100.0
                val mlgMatch = Regex("\\((\\d+(?:\\.\\d+)?)\\s*km/L").find(bikeContext)
                val mileage = mlgMatch?.groupValues?.get(1)?.toDoubleOrNull() ?: 35.0
                val petrolPrice = 104.50
                val litres = dist / mileage
                val cost = litres * petrolPrice
                val bikeNote = if (bikeContext.isNotBlank()) "your saved **$bikeContext**" else "a baseline **35 km/L** motorcycle"
                "⛽ **Fuel Cost Estimate for ${"%.1f".format(Locale.US, dist)} km:**\nUsing $bikeNote at **₹${"%.2f".format(Locale.US, petrolPrice)}/L**:\n• Fuel needed: **${"%.2f".format(Locale.US, litres)} litres**\n• Estimated cost: **₹${cost.toInt()}**"
            }

            Intent.BIKE_SPEC_MILEAGE -> {
                val spec = findBikeSpec(lower)
                if (spec != null) {
                    if (lower.contains("mileage") || lower.contains("fuel") || lower.contains("km/l") || lower.contains("kmpl")) {
                        "🏍️ **${spec.displayName} Mileage:** Typically **${spec.mileageKmpl}** (${spec.engineCc} engine)."
                    } else {
                        "🏍️ ${spec.summary}\n• **Engine:** ${spec.engineCc}\n• **Typical Mileage:** ${spec.mileageKmpl}"
                    }
                } else {
                    "Please specify the motorcycle make and model (e.g., Yamaha R15 V3, Himalayan 450) so I can give its exact mileage."
                }
            }

            Intent.GENERAL_KNOWLEDGE -> matchGeneralKnowledge(lower) ?: buildHonestUnknown(rawPrompt)

            Intent.BIKE_MECHANICS_TIRES -> "🛞 **Tire Pressure$bikeStr:** Cold pressures are typically **28–32 PSI (Front)** and **32–36 PSI (Rear)** solo (or **38–42 PSI** rear with pillion). Check your swingarm sticker for exact bike specs."
            Intent.BIKE_MECHANICS_CHAIN -> "⛓️ **Chain Maintenance:** Clean and lube every **500–700 km** (or after rain) and maintain **25–30 mm** slack at mid-span."
            Intent.BIKE_MECHANICS_OIL -> "🛢️ **Engine Oil:** Use **JASO MA / MA2** rated motorcycle oil (commonly 10W-40 or 15W-50 per your manual) for wet-clutch protection."
            Intent.BIKE_MECHANICS_BRAKES -> "🛑 **Brakes:** Front brake provides ~70–80% stopping power. Bleed spongy lines with fresh **DOT 4** fluid and inspect pad thickness."
            Intent.BIKE_MECHANICS_BATTERY -> "🔋 **Battery:** Resting 12V battery should read **12.6V–12.8V**; charging at ~3,000–4,000 RPM should read **13.8V–14.5V**."
            Intent.BIKE_MECHANICS_CLUTCH -> "⚙️ **Clutch:** Keep **2–3 mm** lever free play; high revs without acceleration indicate slipping plates."
            Intent.BIKE_MECHANICS_SPARK_PLUG -> "⚡ **Spark Plug:** Tan/light grey = healthy; sooty black = rich/dirty air filter; white = lean/overheating."
            Intent.BIKE_MECHANICS_OVERHEAT -> "🌡️ **Overheating:** Let the engine cool before opening the cap, inspect coolant level, clean radiator fins, and verify the fan triggers (~98–105°C)."
            Intent.RIDING_SAFETY_COUNTERSTEER -> "🏍️ **Countersteering:** Above 15 km/h, push the **right** bar forward to lean/turn **right**, and push the **left** bar forward to lean/turn **left**."
            Intent.RIDING_SAFETY_TRAIL_BRAKE -> "🏁 **Trail Braking:** Ease off progressive front brake pressure as you add lean angle toward the apex."
            Intent.RIDING_SAFETY_LOW_SPEED -> "🔄 **Low-Speed Control:** Hold steady revs, modulate speed with the clutch friction zone, and lightly drag the rear brake."
            Intent.RIDING_SAFETY_WET_ROADS -> "🌧️ **Wet Roads:** Double following distance to 4+ seconds, avoid painted lines and metal covers, and use smooth inputs."
            Intent.RIDER_GEAR_STANDARDS -> "🛡️ **Rider Gear:** Look for **ECE 22.06** / Snell helmets and **CE Level 2** armor in jackets, gloves, and boots."
            Intent.TOURING_PACKING -> "🎒 **Touring Kit:** Tubeless puncture kit, mini inflator, chain lube, hex/spanner tools, rain liner, and hydration."
            Intent.WEATHER_ADVISORY -> if (weatherContext.isNotBlank()) "🌦️ **Live Weather:** $weatherContext. Plan gear and following distance accordingly." else "🌦️ Check MotoNav's **Weather** screen for live temperature, wind speed, and 10-day forecasts."
            Intent.FUEL_EFFICIENCY -> "⛽ **Fuel Tips:** Cruise smoothly at 65–85 km/h in top gear, maintain proper tire pressure, and keep your chain lubricated."
            Intent.JOKE -> "Why do motorcycle riders make great friends? Because they know how to handle life's bends and never brake your trust! 🏍️💨"

            Intent.UNKNOWN -> buildHonestUnknown(rawPrompt)
        }
    }

    private fun buildHonestUnknown(rawPrompt: String): String {
        return "I don't have verified information on **\"${rawPrompt.trim()}\"** in my offline knowledge base yet. " +
            "To answer any open-ended general question locally without cloud APIs, import a quantized MediaPipe `.task` LLM (e.g., **Llama-3.2-1B-Instruct int4**) using the **Load Local LLM** option at the top of this screen."
    }

    private fun evaluateOfflineMathOrConversion(prompt: String): String? {
        val lower = prompt.lowercase(Locale.getDefault()).trim()
        val convRegex = Regex("""(\d+(?:\.\d+)?)\s*(km|miles?|mi|km/l|kmpl|mpg|kg|lbs?|c|celsius|f|fahrenheit|psi|bar)\s*(?:to|in|into)\s*(km|miles?|mi|km/l|kmpl|mpg|kg|lbs?|c|celsius|f|fahrenheit|psi|bar)""")
        convRegex.find(lower)?.let { m ->
            val v = m.groupValues[1].toDoubleOrNull() ?: return@let
            val from = m.groupValues[2]
            val to = m.groupValues[3]
            val res = when {
                from.startsWith("km") && to.startsWith("mi") -> v * 0.621371
                from.startsWith("mi") && to.startsWith("km") -> v * 1.60934
                (from == "km/l" || from == "kmpl") && to == "mpg" -> v * 2.35215
                from == "mpg" && (to == "km/l" || to == "kmpl") -> v / 2.35215
                from == "kg" && to.startsWith("lb") -> v * 2.20462
                from.startsWith("lb") && to == "kg" -> v * 0.453592
                (from == "c" || from == "celsius") && (to == "f" || to == "fahrenheit") -> v * 9.0 / 5.0 + 32.0
                (from == "f" || from == "fahrenheit") && (to == "c" || to == "celsius") -> (v - 32.0) * 5.0 / 9.0
                from == "psi" && to == "bar" -> v * 0.0689476
                from == "bar" && to == "psi" -> v * 14.5038
                else -> null
            }
            if (res != null) {
                return "📏 **Unit Conversion:** $v $from = **${String.format(Locale.US, "%.3f", res)} $to**"
            }
        }

        val pctRegex = Regex("""(\d+(?:\.\d+)?)\s*%\s*of\s*(\d+(?:\.\d+)?)""")
        pctRegex.find(lower)?.let { m ->
            val pct = m.groupValues[1].toDoubleOrNull()
            val base = m.groupValues[2].toDoubleOrNull()
            if (pct != null && base != null) {
                return "🧮 **$pct% of $base** = **${String.format(Locale.US, "%.2f", (pct / 100.0) * base)}**"
            }
        }

        val arithRegex = Regex("""(\d+(?:\.\d+)?)\s*([+\-*/])\s*(\d+(?:\.\d+)?)""")
        arithRegex.find(lower)?.let { m ->
            val a = m.groupValues[1].toDoubleOrNull()
            val op = m.groupValues[2]
            val b = m.groupValues[3].toDoubleOrNull()
            if (a != null && b != null) {
                val ans = when (op) {
                    "+" -> a + b
                    "-" -> a - b
                    "*" -> a * b
                    "/" -> if (b != 0.0) a / b else null
                    else -> null
                }
                if (ans != null) {
                    return "🧮 **Calculation:** $a $op $b = **${String.format(Locale.US, "%.4f", ans).trimEnd('0').trimEnd('.')}**"
                }
            }
        }
        return null
    }
}
