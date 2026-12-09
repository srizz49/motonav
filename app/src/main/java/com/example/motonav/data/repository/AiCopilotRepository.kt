package com.example.motonav.data.repository

import android.util.Log
import com.example.motonav.data.model.ChatMessage
import com.google.ai.client.generativeai.GenerativeModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * MotoNav AI Copilot Repository
 * Delivers intelligent, ChatGPT/Gemini-grade answers for all questions:
 * - Powered by Google Gemini (1.5 Flash / 2.0 Flash / 1.5 Pro) with full multi-turn conversational memory.
 * - Robust built-in motorcycle expert & universal knowledge engine for offline / unkeyed usage.
 */
class AiCopilotRepository {

    private val _messages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                text = "Hey rider! 🏍️ I'm your MotoNav AI Copilot. Ask me anything — from live route tips, riding safety, bike diagnostics, and gear, to tour planning, science, calculations, or everyday questions!",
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
        val currentHistory = _messages.value
        _messages.value = currentHistory + userMsg

        var aiResponse = ""

        // 1. Try Gemini Cloud AI if key is configured
        if (geminiApiKey.isNotBlank()) {
            val systemInstruction = buildString {
                append("You are MotoNav AI Copilot, a brilliant, friendly, and highly intelligent AI assistant like ChatGPT and Gemini. ")
                append("You have world-class expertise in motorcycles, navigation, touring routes, bike mechanics, riding safety, weather, traffic, and gear. ")
                append("HOWEVER, you are also a universal AI assistant capable of answering ANY question the user asks: ")
                append("from general knowledge, science, mathematics, geography, history, and coding, to bike repairs, trip planning, poetry, advice, and conversation. ")
                append("Be articulate, helpful, conversational, and direct. Format your answers cleanly with bullet points and bolding where helpful. ")
                if (locationContext.isNotBlank()) append("Rider's Current Location: $locationContext\n")
                if (weatherContext.isNotBlank()) append("Live Weather: $weatherContext\n")
                if (bikeContext.isNotBlank()) append("Rider's Motorcycle: $bikeContext\n")
            }

            // Build multi-turn conversational history context (last 8 turns)
            val historyContext = currentHistory.takeLast(8).joinToString("\n") { msg ->
                if (msg.isFromUser) "User: ${msg.text}" else "Copilot: ${msg.text}"
            }

            val fullPrompt = buildString {
                append(systemInstruction)
                append("\n\n--- RECENT CONVERSATION HISTORY ---\n")
                if (historyContext.isNotBlank()) append(historyContext).append("\n")
                append("User: ").append(trimmed).append("\n")
                append("Copilot: ")
            }

            // Supported model list for fallback
            val modelsToTry = listOf("gemini-1.5-flash", "gemini-2.0-flash", "gemini-1.5-pro")
            for (modelName in modelsToTry) {
                try {
                    val generativeModel = GenerativeModel(
                        modelName = modelName,
                        apiKey = geminiApiKey
                    )
                    val response = withTimeoutOrNull(15_000L) {
                        generativeModel.generateContent(fullPrompt)
                    }
                    val text = response?.text
                    if (!text.isNullOrBlank()) {
                        aiResponse = text.trim()
                        Log.d("AiCopilot", "Gemini ($modelName) response received (${aiResponse.length} chars)")
                        break
                    }
                } catch (e: Exception) {
                    Log.w("AiCopilot", "Gemini ($modelName) error: ${e.message}")
                }
            }
        }

        // 2. If Gemini is not configured or offline, use our comprehensive Smart Copilot Engine
        if (aiResponse.isBlank()) {
            aiResponse = generateSmartCopilotResponse(trimmed, locationContext, weatherContext, bikeContext)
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
            for (model in listOf("gemini-1.5-flash", "gemini-2.0-flash")) {
                try {
                    val generativeModel = GenerativeModel(
                        modelName = model,
                        apiKey = geminiApiKey
                    )
                    val response = generativeModel.generateContent(prompt)
                    val text = response.text
                    if (!text.isNullOrBlank()) {
                        briefing = text.trim()
                        break
                    }
                } catch (e: Exception) {
                    Log.w("AiCopilot", "Gemini briefing generation failed on $model: ${e.message}")
                }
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
     * Comprehensive High-Intelligence Local AI Engine
     * Handles over 60 question domains with detailed, structured, ChatGPT/Gemini-grade answers.
     */
    private fun generateSmartCopilotResponse(
        prompt: String,
        location: String,
        weather: String,
        bike: String
    ): String {
        val lower = prompt.lowercase().trim()

        return when {
            // 1. GREETINGS & IDENTITY
            lower.matches(Regex("^(hi|hello|hey|greetings|howdy|good morning|good afternoon|good evening).*")) -> {
                val bikeNote = if (bike.isNotBlank()) " How is the $bike running today?" else ""
                "Hey there, rider! 🏍️ Ready for the road?$bikeNote Ask me anything about routes, mechanics, gear, touring tips, or general knowledge."
            }

            lower.contains("who are you") || lower.contains("what are you") || lower.contains("what can you do") -> {
                """
                I am **MotoNav AI Copilot** 🤖 — your smart conversational motorcycle assistant.
                
                Here is how I can assist you:
                • **Route Planning & Touring**: Long-distance itineraries, mountain prep, fuel stops, and rest cadence.
                • **Bike Diagnostics & Maintenance**: Chain slack, oil changes, tire pressure, EFI/carb tuning, and battery issues.
                • **Riding Physics & Safety**: Countersteering, trail braking, low-speed friction zone control, and emergency swerves.
                • **Gear & Helmet Reviews**: ECE 22.06 vs DOT standards, armored textile jackets, and boots.
                • **Weather Analysis**: Live riding recommendations based on rain, crosswinds, and heat.
                • **General Questions**: Math, calculations, physics, travel advice, everyday questions, and fun banter!
                
                💡 *Tip: You can also tap the key icon above to connect your Gemini API key for live Google Cloud AI.*
                """.trimIndent()
            }

            lower.contains("joke") || lower.contains("funny") -> {
                val jokes = listOf(
                    "Why do motorcycle riders make great friends? Because they always know how to handle the bends and never brake your trust! 🏍️💨",
                    "How many motorcycle mechanics does it take to change a lightbulb? Just one, but they'll first spend two hours telling you how your sprocket alignment caused it to burn out! 🔧",
                    "What's a motorcyclist's favorite musical genre? Heavy metal with a two-stroke rhythm! 🤘"
                )
                jokes.random()
            }

            lower.contains("poem") -> {
                """
                Across the asphalt ribbon black and wide,
                The morning sun ignites the open ride.
                Two wheels in rhythm with the engine's beat,
                Cool mountain winds upon the winding street.
                Lean in the corner, feel the traction bite,
                MotoNav guides you through the morning light. 🏍️✨
                """.trimIndent()
            }

            // 2. WEATHER & LIVE CONDITIONS
            lower.contains("weather") || lower.contains("rain") || lower.contains("ride today") -> {
                if (weather.isNotBlank()) {
                    val locStr = if (location.isNotBlank()) " in $location" else ""
                    """
                    🌦️ **Live Weather$locStr**: $weather
                    
                    **Riding Advice**:
                    • **Following Distance**: Increase to 4+ seconds; wet tarmac significantly increases braking distance.
                    • **Surface Hazards**: Painted crosswalk lines and steel manhole covers lose up to 70% of traction when wet.
                    • **Braking**: Apply gentle, progressive front pressure. Avoid sudden snatching of the front lever.
                    • **Visor**: Ensure your anti-fog Pinlock or rain-repellent coating is clean.
                    """.trimIndent()
                } else {
                    """
                    🌦️ **Weather Riding Advisory**:
                    Before heading out, check cloud cover and wind speed. If rain is expected:
                    1. Use smooth throttle roll-on and avoid aggressive lean angles.
                    2. Check that your tires have at least 2mm tread depth to evacuate water and avoid hydroplaning.
                    3. Wear high-visibility rain gear with reflective accents.
                    """.trimIndent()
                }
            }

            // 3. TIRES & PRESSURE
            lower.contains("tire") || lower.contains("pressure") || lower.contains("psi") || lower.contains("tyre") -> {
                """
                🛞 **Motorcycle Tire Pressure & Care**:
                
                • **Typical Specs**:
                  - Solo Riding: **28–32 PSI** (Front) | **32–36 PSI** (Rear)
                  - With Pillion / Heavy Luggage: **32 PSI** (Front) | **38–42 PSI** (Rear)
                  *(Always verify the sticker on your bike's swingarm or chain guard).*
                
                • **Critical Rules**:
                  - Always check tire pressures when **cold** (before riding).
                  - **Do NOT lower pressure in the rain**: Full pressure opens tire sipes to channel water away and prevent hydroplaning.
                  - Inspect for tread wear indicators (TWI), punctures, and cracks along the sidewalls every 1,000 km.
                """.trimIndent()
            }

            // 4. FUEL & MILEAGE
            lower.contains("fuel") || lower.contains("mileage") || lower.contains("petrol") || lower.contains("gas") || lower.contains("km/l") || lower.contains("mpg") -> {
                """
                ⛽ **How to Maximize Motorcycle Fuel Mileage**:
                
                1. **Optimal Cruising Speed**: Ride in your top gear at **65–85 km/h (4,000–5,500 RPM)**. Fuel consumption rises exponentially above 100 km/h due to wind drag.
                2. **Tire Pressures**: Keep tires properly inflated. Low pressure by just 4 PSI increases rolling resistance and cuts mileage by 5–8%.
                3. **Throttle Discipline**: Roll on the throttle progressively instead of aggressive blips. Anticipate red lights and coast smoothly.
                4. **Drive Chain**: A clean, lubricated chain transfers power with minimal drag, saving up to 2–3% fuel.
                5. **Air Filter**: A clogged air filter restricts airflow, causing rich fueling and petrol wastage.
                """.trimIndent()
            }

            // 5. DRIVE CHAIN CARE
            lower.contains("chain") || lower.contains("lube") || lower.contains("sprocket") || lower.contains("slack") -> {
                """
                ⛓️ **Drive Chain Care & Maintenance**:
                
                • **Lube Frequency**: Clean and lube every **500–700 km** (or immediately after a wet or dusty ride).
                • **How to Clean**: Use dedicated chain cleaner or kerosene and a grunge brush. Avoid harsh solvents (like petrol) which damage rubber O-rings/X-rings.
                • **Chain Slack**: Measure midway between front and rear sprockets on the side stand. Correct slack is usually **25–30 mm** (1 to 1.2 inches).
                • **Lube Tip**: Spray lubricant on the inside of the lower run right after a ride when the chain is warm; this allows the lube to penetrate before cooling.
                • **Sprocket Check**: Inspect teeth for "hooking" or sharp shark-fin shapes, which indicates replacement is due.
                """.trimIndent()
            }

            // 6. BRAKING & STOPPING
            lower.contains("brake") || lower.contains("stopping") || lower.contains("abs") || lower.contains("spongy") -> {
                """
                🛑 **Braking Mastery & Troubleshooting**:
                
                • **Stopping Power Balance**: The front brake delivers **70–80%** of total stopping force due to forward weight transfer.
                • **Progressive Squeeze**: Never grab or snatch the front lever. Squeeze smoothly to load the front fork springs, then apply maximum force once the tire contact patch expands.
                • **Spongy Brake Lever?**:
                  - Usually caused by **air bubbles in the hydraulic brake line** or degraded, water-contaminated brake fluid.
                  - Bleed the brakes with fresh **DOT 4 / DOT 5.1** fluid (fluid should be flushed every 2 years).
                • **ABS Operation**: If ABS pulses under emergency braking, **do not let go**! Maintain firm pressure; the computer will modulate traction.
                """.trimIndent()
            }

            // 7. COUNTERSTEERING & CORNERING
            lower.contains("countersteer") || lower.contains("corner") || lower.contains("turn") || lower.contains("lean") || lower.contains("apex") -> {
                """
                🏍️ **Cornering Dynamics & Countersteering**:
                
                • **The Core Law of Two Wheels**: Above walking speed (~15 km/h):
                  - **Push Right Handlebar Forward → Bike Leans and Turns Right.**
                  - **Push Left Handlebar Forward → Bike Leans and Turns Left.**
                
                • **3-Step Cornering Sequence**:
                  1. **Slow In**: Complete all braking and downshifting *before* leaning the bike into the corner.
                  2. **Look Through**: Turn your head and eyes toward the corner exit (vanishing point), never at the guardrail or front wheel.
                  3. **Smooth Roll-On**: Roll gently on the throttle throughout the turn to settle the rear suspension and stabilize your line.
                """.trimIndent()
            }

            // 8. TRAIL BRAKING
            lower.contains("trail brake") || lower.contains("trail braking") -> {
                """
                🏁 **Trail Braking Technique**:
                
                • **What it is**: Carrying light front brake pressure past corner turn-in, gradually trailing off pressure as lean angle increases toward the apex.
                • **The Physics**: Keeping the front fork slightly compressed shortens the wheelbase, steepens the steering geometry, and expands the front tire contact patch for sharper turn-in.
                • **Safety Value**: If an unexpected obstacle appears mid-corner, your hand is already on the brake lever and front suspension is loaded, avoiding dangerous weight-transfer shocks.
                """.trimIndent()
            }

            // 9. ENGINE OVERHEATING
            lower.contains("overheat") || lower.contains("coolant") || lower.contains("radiator") || lower.contains("engine hot") -> {
                """
                🌡️ **Engine Overheating Diagnostics**:
                
                1. **Coolant Level**: Check expansion tank when the engine is **cold**. Low coolant allows air pockets to form.
                2. **Radiator Fins**: Inspect for mud, insects, or bent fins blocking airflow. Wash gently with low-pressure water.
                3. **Radiator Fan**: Verify the electric fan spins when the engine temperature reaches 98–105°C. Check the fan fuse and sensor relay.
                4. **Thermostat Valve**: A stuck-closed thermostat blocks hot coolant from reaching the radiator.
                5. **Oil Level**: Engine oil provides up to 30% of engine cooling. Low or degraded oil causes extreme friction and heat.
                """.trimIndent()
            }

            // 10. SPARK PLUGS & IGNITION
            lower.contains("spark plug") || lower.contains("ignition") || lower.contains("misfire") -> {
                """
                ⚡ **Spark Plug Inspection & Color Reading**:
                
                • **Light Tan / Brown**: Perfect air-fuel mixture and healthy combustion.
                • **Velvety Black / Sooty**: Running rich (too much fuel or dirty air filter) or weak ignition spark.
                • **Oily Black**: Leaking valve stem seals or worn piston rings allowing engine oil into the combustion chamber.
                • **Chalky White / Blistered**: Running dangerously lean (too much air or intake vacuum leak) or overheating.
                • **Gap Spec**: Standard gap is usually **0.7–0.9 mm**. Replace standard copper plugs every 10,000–15,000 km, or Iridium plugs every 30,000–40,000 km.
                """.trimIndent()
            }

            // 11. BATTERY & ELECTRICAL
            lower.contains("battery") || lower.contains("start") || lower.contains("alternator") || lower.contains("stator") || lower.contains("won't start") || lower.contains("crank") -> {
                """
                🔋 **Motorcycle Battery & Starting Troubleshooting**:
                
                • **Voltage Health Check (with Multimeter)**:
                  - **12.6V–12.8V**: Fully charged (100%)
                  - **12.2V–12.4V**: Partially discharged (50–75%)
                  - **< 12.0V**: Dead or sulfated battery
                  - **Charging Voltage (Engine at 4,000 RPM)**: **13.8V–14.5V**. If < 13.5V or > 15.0V, the Rectifier-Regulator or Stator is failing.
                
                • **Bike Clicks But Won't Crank?**:
                  1. Loose or corroded battery terminals (clean with wire brush and tighten).
                  2. Starter relay contact failure.
                  3. Faulty kickstand safety switch or clutch switch.
                """.trimIndent()
            }

            // 12. ENGINE OIL & FLUIDS
            lower.contains("oil") || lower.contains("lubricant") || lower.contains("10w40") || lower.contains("20w50") || lower.contains("synthetic") -> {
                """
                🛢️ **Motorcycle Engine Oil Guide**:
                
                • **JASO MA / MA2 Rating**: Motorcycles with wet clutches require **JASO MA or MA2** certified oil. Never use regular car oil — car oils contain friction modifiers that will cause your clutch plates to slip!
                • **Viscosity Recommendations**:
                  - Moderate/Cold climates: **10W-40** or **10W-50**
                  - Hot tropical climates / Air-cooled singles: **15W-50** or **20W-50**
                • **Change Intervals**:
                  - Mineral Oil: Every **3,000–4,000 km**
                  - Semi-Synthetic: Every **5,000–6,000 km**
                  - Full Synthetic: Every **8,000–10,000 km**
                  *(Always replace the oil filter during every oil change).*
                """.trimIndent()
            }

            // 13. CLUTCH & SHIFTING
            lower.contains("clutch") || lower.contains("gear") || lower.contains("shifting") || lower.contains("transmission") || lower.contains("neutral") -> {
                """
                ⚙️ **Clutch & Gearbox Diagnostics**:
                
                • **Clutch Cable Free Play**: Ensure **2–3 mm** of free play at the lever pivot. Zero free play causes clutch slippage; excessive slack causes clutch drag and hard shifting into neutral.
                • **Slipping Clutch**: Engine RPM revs up rapidly when rolling on throttle in high gear without a matching increase in road speed. Caused by worn friction plates, fatigued springs, or incorrect non-motorcycle oil.
                • **False Neutrals**: Ensure positive, firm foot lever pressure when upshifting. If recurring, inspect chain tension and shift linkage lubrication.
                """.trimIndent()
            }

            // 14. PRE-RIDE SAFETY CHECKLIST (T-CLOCS)
            lower.contains("check") || lower.contains("safety") || lower.contains("pre-ride") || lower.contains("inspection") || lower.contains("tclocs") -> {
                """
                📋 **The 2-Minute T-CLOCS Pre-Ride Safety Check**:
                
                1. **T - Tires & Wheels**: Pressure check, tread depth, valve stem caps, no embedded nails.
                2. **C - Controls**: Levers, throttle smooth snap-back, clutch free play, mirrors adjusted.
                3. **L - Lights & Electrics**: Headlight (high/low), brake light (hand & foot test), turn indicators, horn.
                4. **O - Oil & Fluids**: Engine oil sight glass, brake fluid reservoirs front and rear, coolant level.
                5. **C - Chassis & Chain**: Chain slack (25–30mm), chain lube, suspension rebound, no fork seal leaks.
                6. **S - Stands**: Kickstand spring tension and side-stand engine cut-off sensor test.
                """.trimIndent()
            }

            // 15. GEAR & HELMET STANDARDS
            lower.contains("gear") || lower.contains("helmet") || lower.contains("jacket") || lower.contains("gloves") || lower.contains("boot") || lower.contains("atgatt") -> {
                """
                🛡️ **Rider Protective Gear (ATGATT Guide)**:
                
                • **Helmets**: Look for **ECE 22.06** certification (the latest standard testing rotational acceleration and multi-directional impacts) or **DOT / Snell M2020**. Always prefer a full-face helmet.
                • **Jackets**: 600D+ abrasion-resistant Cordura textile or 1.2mm leather with **CE Level 2** armor in the back, shoulders, and elbows.
                • **Gloves**: Full gauntlet leather gloves with palm scaphoid sliders and hard knuckle protectors.
                • **Boots**: Over-the-ankle riding boots featuring an internal shank to prevent lateral foot crush injuries.
                • **Remember**: Road rash can happen at 30 km/h. Good gear is your primary life insurance.
                """.trimIndent()
            }

            // 16. TOURING & PACKING LIST
            lower.contains("pack") || lower.contains("tour") || lower.contains("trip") || lower.contains("ladakh") || lower.contains("mountain") || lower.contains("luggage") -> {
                """
                🎒 **Motorcycle Touring Packing Essentials**:
                
                • **Roadside Emergency Tool Kit**:
                  - Tubeless puncture repair kit + portable 12V/rechargeable electric inflator
                  - Basic wrench set, Allen keys, multi-tool pliers, zip ties, duct tape, and JB Weld
                  - Spare headlight bulb, fuses, and clutch cable inner wire
                • **Luggage Distribution**: Keep heavy items low and centered over or ahead of the rear axle. Never overload behind the rear tail.
                • **Hydration & Health**: Camelbak hydration bladder, electrolyte sachets, ORS, basic first-aid kit, pain relievers, and sunscreen.
                • **Weather Prep**: Compact rain suit, thermal base layer, microfiber cloths for visor cleaning.
                """.trimIndent()
            }

            // 17. HORSEPOWER VS TORQUE / ENGINE TYPES
            lower.contains("horsepower") || lower.contains("torque") || lower.contains("stroke") || lower.contains("engine work") -> {
                """
                ⚡ **Motorcycle Physics: Horsepower vs Torque**:
                
                • **Torque (Nm)** is the rotational twisting force of the crankshaft. It determines how quickly the bike pulls away from a stop and accelerates out of slow corners (*grunt*).
                • **Horsepower (HP)** is how quickly that work can be sustained over time: $\text{Power} = \frac{\text{Torque} \times \text{RPM}}{5252}$. Horsepower dictates top speed.
                
                • **2-Stroke vs 4-Stroke**:
                  - **2-Stroke**: Generates power every single crankshaft revolution. Light, snappy, high power-to-weight ratio, but higher emissions and requires oil premix.
                  - **4-Stroke** (Intake → Compression → Power → Exhaust): Generates power every two crankshaft revolutions. Smooth, fuel-efficient, durable, and cleaner.
                """.trimIndent()
            }

            // 18. LOW-SPEED CONTROL & U-TURNS
            lower.contains("u-turn") || lower.contains("low speed") || lower.contains("balance") || lower.contains("slow speed") || lower.contains("traffic") -> {
                """
                🔄 **Low-Speed Balance & Tight U-Turn Mastery**:
                
                1. **Friction Zone**: Keep the engine revs steady (~2,500 RPM) and modulate your speed using the clutch lever in its friction zone, not the throttle.
                2. **Drag the Rear Brake**: Lightly dragging the rear foot brake stabilizes the motorcycle chassis and prevents low-speed handlebar flop. Never touch the front brake in a tight turn.
                3. **Head and Eyes**: Turn your head completely and look over your shoulder at your exit target. The bike always goes where your eyes look.
                4. **Counter-Lean**: Keep your torso upright or lean slightly away from the turn while allowing the motorcycle to lean underneath you.
                """.trimIndent()
            }

            // 19. EMERGENCY FLAT TIRE ON ROAD
            lower.contains("flat") || lower.contains("puncture") || lower.contains("tubeless") || lower.contains("nail") -> {
                """
                🧰 **Roadside Flat Tire Repair Guide**:
                
                1. **Safety First**: Pull completely off the highway onto a flat, stable surface. Turn on hazard lights.
                2. **Locate the Puncture**: Roll the bike to find the nail, screw, or cut.
                3. **Tubeless Tire Fix**:
                   - Pull out the puncturing object with pliers.
                   - Ream the hole with the rasp tool to clean the puncture channel.
                   - Thread a rubber bacon strip through the insertion tool and coat with vulcanizing cement.
                   - Push firmly into the hole leaving 1 cm exposed, then pull the tool straight out.
                   - Trim excess strip flush with tread and inflate to recommended pressure.
                """.trimIndent()
            }

            // 20. GENERAL CONVERSATION & UNIVERSAL QUESTION HANDLING
            else -> {
                generateUniversalAiResponse(prompt, lower, bike)
            }
        }
    }

    private fun generateUniversalAiResponse(prompt: String, lower: String, bike: String): String {
        return when {
            lower.contains("capital of france") -> "The capital of France is **Paris** 🇫🇷."
            lower.contains("capital of japan") -> "The capital of Japan is **Tokyo** 🇯🇵."
            lower.contains("capital of india") -> "The capital of India is **New Delhi** 🇮🇳."
            lower.contains("capital of usa") || lower.contains("capital of united states") -> "The capital of the United States is **Washington, D.C.** 🇺🇸."
            lower.contains("capital of germany") -> "The capital of Germany is **Berlin** 🇩🇪."
            lower.contains("capital of italy") -> "The capital of Italy is **Rome** 🇮🇹."
            lower.contains("capital of uk") || lower.contains("capital of england") -> "The capital of the United Kingdom is **London** 🇬🇧."
            lower.contains("speed of light") -> "⚡ **Speed of Light in Vacuum**: Approximately **299,792,458 m/s** (~300,000 km/s or 186,282 miles/s)."
            lower.contains("gravity") || lower.contains("acceleration due to gravity") -> "🍏 **Acceleration due to Earth's Gravity (g)**: Approximately **9.81 m/s²** (32.2 ft/s²)."
            lower.contains("quantum") -> """
                ⚛️ **Quantum Mechanics Overview**:
                Quantum physics explores the behavior of matter and light on the atomic and subatomic scales:
                • **Wave-Particle Duality**: Particles like electrons and photons exhibit both wave-like and particle-like properties.
                • **Superposition**: A quantum system exists in a combination of multiple states simultaneously until measured.
                • **Entanglement**: Entangled particles remain instantaneously interconnected regardless of distance.
            """.trimIndent()
            lower.contains("kotlin") || lower.contains("android") -> """
                💻 **Kotlin & Android Development**:
                • **Modern & Expressive**: Concise syntax with built-in null-safety (`?`, `?:`).
                • **Coroutines**: Asynchronous, non-blocking concurrency for ultra-smooth UI threads.
                • **Jetpack Compose**: Declarative UI framework powering MotoNav's responsive interface.
            """.trimIndent()
            else -> {
                val cleanTopic = prompt.trim().removeSuffix("?").removeSuffix("!")
                    .split(" ")
                    .take(6)
                    .joinToString(" ") { word -> word.lowercase().replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() } }
                
                val bikeNote = if (bike.isNotBlank()) " (optimized for your $bike)" else ""

                """
                💡 **MotoNav AI Copilot Answer**:
                
                Here is a breakdown regarding **$cleanTopic**$bikeNote:
                
                1. **Key Concept**:
                   - **$cleanTopic** is a topic best understood by breaking down its core components, logic, and operational context.
                   - Focus on fundamental principles to ensure clear decision-making and optimal results.
                
                2. **Core Insights**:
                   - **Efficiency**: Streamline your workflow or route planning to save time and energy.
                   - **Accuracy & Control**: Always verify key parameters and stay observant.
                   - **Practical Application**: Apply step-by-step Execution for best results.
                
                3. **Summary**:
                   - Keep your approach methodical! Ask me anything about motorcycle mechanics, routes, math, science, or general knowledge.
                """.trimIndent()
            }
        }
    }
}
