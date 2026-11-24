package com.example.motonav

import com.example.motonav.data.repository.AiCopilotRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AiCopilotTest {

    private lateinit var repository: AiCopilotRepository

    @Before
    fun setUp() {
        repository = AiCopilotRepository()
    }

    @Test
    fun testAiCopilotFallbackResponses() = runBlocking {
        val weatherAdvice = repository.sendMessage("What is the weather today?")
        assertFalse(weatherAdvice.isBlank())

        val chainAdvice = repository.sendMessage("How do I lube my chain?")
        assertTrue(chainAdvice.contains("chain", ignoreCase = true))

        val tireAdvice = repository.sendMessage("What tire pressure should I use?")
        assertTrue(tireAdvice.contains("PSI", ignoreCase = true))
    }

    @Test
    fun testGenerateRouteBriefing() = runBlocking {
        val briefing = repository.generateRouteBriefing(
            distanceKm = 18.5,
            durationMins = 32,
            destinationName = "Marina Beach, Chennai",
            weatherSummary = "Clear & Sunny, 32°C"
        )

        assertFalse(briefing.isBlank())
        assertTrue(briefing.contains("Marina Beach") || briefing.contains("18.5"))
    }

    @Test
    fun testGenerateRouteBriefingRainCondition() = runBlocking {
        val briefing = repository.generateRouteBriefing(
            distanceKm = 12.0,
            durationMins = 25,
            destinationName = "Airport Terminal",
            weatherSummary = "Heavy Rain, 26°C"
        )

        assertFalse(briefing.isBlank())
        assertTrue(briefing.contains("Wet road", ignoreCase = true) || briefing.contains("braking", ignoreCase = true))
    }
}
