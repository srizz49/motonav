package com.example.motonav

import com.example.motonav.ai.ConversationContextResolver
import com.example.motonav.ai.OfflineMlChatbotEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class OfflineMlChatbotTest {

    private lateinit var engine: OfflineMlChatbotEngine
    private lateinit var resolver: ConversationContextResolver

    @Before
    fun setUp() {
        engine = OfflineMlChatbotEngine()
        resolver = ConversationContextResolver()
    }

    @Test
    fun testTirePressureIntentClassification() {
        val result = engine.processQuery("What is the cold tire pressure for my bike?")
        assertEquals(OfflineMlChatbotEngine.Intent.BIKE_MECHANICS_TIRES, result.predictedIntent)
        assertTrue(result.responseText.contains("Tire Pressure"))
    }

    @Test
    fun testDriveChainIntentClassification() {
        val result = engine.processQuery("How much chain slack should I have?")
        assertEquals(OfflineMlChatbotEngine.Intent.BIKE_MECHANICS_CHAIN, result.predictedIntent)
        assertTrue(result.responseText.contains("25–30 mm"))
    }

    @Test
    fun testCountersteeringIntentClassification() {
        val result = engine.processQuery("Explain countersteering and cornering")
        assertEquals(OfflineMlChatbotEngine.Intent.RIDING_SAFETY_COUNTERSTEER, result.predictedIntent)
        assertTrue(result.responseText.contains("right"))
    }

    @Test
    fun testEntityExtractionDistance() {
        val result = engine.processQuery("Planning a 150 km tour to Pune")
        assertNotNull(result.extractedEntities.distanceKm)
        assertEquals(150.0, result.extractedEntities.distanceKm!!, 0.1)
    }

    @Test
    fun testAllTenBenchmarkQuestions() {
        val r1 = engine.processQuery("What is Moto Nav?").responseText
        assertTrue(r1.contains("MotoNav") && r1.contains("Scenic Route AI"))

        val r2 = engine.processQuery("Explain scenic route AI.").responseText
        assertTrue(r2.contains("Scenic Route AI") && r2.contains("OSRM"))

        val r3 = engine.processQuery("How is scenic score calculated?").responseText
        assertTrue(r3.contains("30%") && r3.contains("25%") && r3.contains("20%"))

        val r4 = engine.processQuery("What is the difference between the fastest and scenic routes?").responseText
        assertTrue(r4.contains("Fastest Route") && r4.contains("Scenic Route AI"))

        val r5 = engine.processQuery("What is the mileage of Yamaha R15 V3?").responseText
        assertTrue(r5.contains("Yamaha R15 V3") && r5.contains("40–48 km/L"))

        val r6 = engine.processQuery("Calculate fuel cost for a 100 km trip.").responseText
        assertTrue(r6.contains("100.0 km") && r6.contains("litres"))

        val r7 = engine.processQuery("What is artificial intelligence?").responseText
        assertTrue(r7.contains("Artificial Intelligence"))

        val r8 = engine.processQuery("Explain machine learning in simple words.").responseText
        assertTrue(r8.contains("Machine Learning"))

        val r9 = engine.processQuery("Who developed Android?").responseText
        assertTrue(r9.contains("Andy Rubin") && r9.contains("Google"))

        val r10 = engine.processQuery("What is the capital of Japan?").responseText
        assertTrue(r10.contains("Tokyo"))
    }

    @Test
    fun testFollowUpPronounResolution() {
        val q1 = resolver.resolveFollowUp("What is the Yamaha R15?")
        val a1 = engine.processQuery(q1).responseText
        assertTrue(a1.contains("Yamaha R15"))

        val q2 = resolver.resolveFollowUp("What is its mileage?")
        assertTrue(q2.contains("Yamaha R15"))
        val a2 = engine.processQuery(q2).responseText
        assertTrue(a2.contains("40–50 km/L"))
    }

    @Test
    fun testSpellingMistakesAndHonestUnknown() {
        val typo = engine.processQuery("yamaha r15 milage")
        assertTrue(typo.responseText.contains("40–50 km/L"))

        val unknown = engine.processQuery("Tell me about quantum chromodynamics?")
        assertEquals(OfflineMlChatbotEngine.Intent.UNKNOWN, unknown.predictedIntent)
        assertTrue(unknown.responseText.contains("don't have verified information"))
        assertFalse(unknown.responseText.contains("Tire Pressure"))
    }
}
