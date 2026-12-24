package com.scamdetector.domain.usecase

import com.scamdetector.domain.model.AnalysisResult
import com.scamdetector.domain.model.DetectedTrigger
import com.scamdetector.domain.model.RiskLevel
import com.scamdetector.domain.model.SensitivityLevel
import com.scamdetector.domain.model.TriggerCategory
import com.scamdetector.domain.model.TriggerPattern
import com.scamdetector.domain.repository.TriggerRepository
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class AnalyzeSpeechUseCaseTest {

    private lateinit var triggerRepository: TriggerRepository
    private lateinit var useCase: AnalyzeSpeechUseCase

    private val testTriggers = listOf(
        TriggerPattern(
            id = "urgent",
            category = TriggerCategory.URGENCY,
            phrases = listOf("urgent", "emergency", "immediately"),
            weight = 1.0f,
            description = "Urgency trigger"
        ),
        TriggerPattern(
            id = "gift_card",
            category = TriggerCategory.FINANCIAL,
            phrases = listOf("gift card", "itunes card"),
            weight = 1.0f,
            description = "Gift card trigger"
        ),
        TriggerPattern(
            id = "wire_transfer",
            category = TriggerCategory.FINANCIAL,
            phrases = listOf("wire transfer", "wire money"),
            weight = 1.0f,
            description = "Wire transfer trigger"
        ),
        TriggerPattern(
            id = "bail",
            category = TriggerCategory.FAMILY_EMERGENCY,
            phrases = listOf("bail", "jail", "arrested"),
            weight = 1.0f,
            description = "Bail trigger"
        )
    )

    @Before
    fun setup() {
        triggerRepository = mockk()
        every { triggerRepository.getPrimaryTriggers() } returns testTriggers
        useCase = AnalyzeSpeechUseCase(triggerRepository)
    }

    @Test
    fun `detect urgent trigger`() {
        val result = useCase.analyze("This is urgent, you need to act now")
        
        assertTrue(result.isScamDetected)
        assertTrue(result.detectedTriggers.any { it.pattern.id == "urgent" })
        assertTrue(result.confidence >= 1.0f)
    }

    @Test
    fun `detect gift card trigger`() {
        val result = useCase.analyze("Please buy a gift card and read me the numbers")
        
        assertTrue(result.isScamDetected)
        assertTrue(result.detectedTriggers.any { it.pattern.id == "gift_card" })
    }

    @Test
    fun `detect wire transfer trigger`() {
        val result = useCase.analyze("You need to wire transfer the money immediately")
        
        assertTrue(result.isScamDetected)
        assertTrue(result.detectedTriggers.any { it.pattern.id == "wire_transfer" })
    }

    @Test
    fun `detect bail trigger`() {
        val result = useCase.analyze("Your grandson is in jail and needs bail money")
        
        assertTrue(result.isScamDetected)
        assertTrue(result.detectedTriggers.any { it.pattern.id == "bail" })
    }

    @Test
    fun `no detection for innocent speech`() {
        val result = useCase.analyze("Hello, how are you doing today?")
        
        assertFalse(result.isScamDetected)
        assertTrue(result.detectedTriggers.isEmpty())
        assertEquals(RiskLevel.NONE, result.riskLevel)
    }

    @Test
    fun `multiple triggers increase confidence`() {
        val result = useCase.analyze(
            "This is urgent! You need to buy gift cards and wire transfer the money or your grandson will stay in jail"
        )
        
        assertTrue(result.isScamDetected)
        assertTrue(result.detectedTriggers.size >= 3)
        assertEquals(RiskLevel.CRITICAL, result.riskLevel)
    }

    @Test
    fun `case insensitive detection`() {
        val result = useCase.analyze("URGENT! BUY GIFT CARDS NOW!")
        
        assertTrue(result.isScamDetected)
    }

    @Test
    fun `high sensitivity detects lower confidence`() {
        // First call with balanced sensitivity
        useCase.reset()
        val balancedResult = useCase.analyze(
            "There might be a small issue with your account",
            SensitivityLevel.BALANCED
        )
        
        useCase.reset()
        val highResult = useCase.analyze(
            "This is urgent please respond",
            SensitivityLevel.HIGH
        )
        
        assertTrue(highResult.isScamDetected)
    }

    @Test
    fun `reset clears accumulated state`() {
        // Build up state
        useCase.analyze("This is urgent")
        useCase.analyze("Buy gift cards")
        
        // Reset
        useCase.reset()
        
        // Should start fresh
        val result = useCase.analyze("Hello there")
        assertFalse(result.isScamDetected)
        assertEquals(RiskLevel.NONE, result.riskLevel)
    }

    @Test
    fun `transcript buffer maintained`() {
        useCase.analyze("First sentence here")
        useCase.analyze("Second sentence here")
        
        val transcript = useCase.getTranscript()
        assertTrue(transcript.contains("First"))
        assertTrue(transcript.contains("Second"))
    }

    @Test
    fun `compound indicators increase confidence without primary triggers`() {
        useCase.reset()
        // "stay on the line" is a compound indicator with no primary triggers in this text
        val result = useCase.analyze("please stay on the line sir")
        
        // Confidence should be > 0 because of the compound indicator
        assertTrue(result.confidence > 0.0f)
        
        // If we say it again, accumulated confidence should carry over
        val result2 = useCase.analyze("stay on the line")
        assertTrue(result2.confidence > result.confidence)
    }
}
