package com.scamdetector.data.repository

import com.scamdetector.domain.model.TriggerCategory
import com.scamdetector.domain.model.TriggerPattern
import com.scamdetector.domain.repository.TriggerRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TriggerRepositoryImpl @Inject constructor() : TriggerRepository {
    
    private val customTriggers = MutableStateFlow<List<TriggerPattern>>(emptyList())
    
    // Built-in trigger patterns based on user requirements
    private val builtInTriggers = listOf(
        // PRIMARY TRIGGERS (User specified - highest weight)
        TriggerPattern(
            id = "urgent",
            category = TriggerCategory.URGENCY,
            phrases = listOf(
                "urgent", "urgently", "emergency", "immediate", "immediately",
                "right now", "right away", "as soon as possible", "asap",
                "time sensitive", "act fast", "hurry"
            ),
            weight = 1.0f,
            description = "Urgency pressure tactics"
        ),
        TriggerPattern(
            id = "wire_transfer",
            category = TriggerCategory.FINANCIAL,
            phrases = listOf(
                "wire transfer", "wire money", "bank transfer", "send wire",
                "transfer funds", "wire the money", "bank wire"
            ),
            weight = 1.0f,
            description = "Wire transfer requests"
        ),
        TriggerPattern(
            id = "gift_card",
            category = TriggerCategory.FINANCIAL,
            phrases = listOf(
                "gift card", "gift cards", "itunes card", "google play card",
                "amazon card", "steam card", "prepaid card", "visa gift card",
                "buy cards", "purchase gift card", "gift card payment"
            ),
            weight = 1.0f,
            description = "Gift card payment requests"
        ),
        TriggerPattern(
            id = "bail",
            category = TriggerCategory.FAMILY_EMERGENCY,
            phrases = listOf(
                "bail", "bail money", "jail", "arrested", "police custody",
                "get out of jail", "post bail", "in custody", "behind bars"
            ),
            weight = 1.0f,
            description = "Bail/arrest scam indicators"
        ),
        
        // SECONDARY TRIGGERS (Common scam indicators)
        TriggerPattern(
            id = "money_transfer",
            category = TriggerCategory.FINANCIAL,
            phrases = listOf(
                "western union", "moneygram", "send money", "transfer money",
                "zelle", "venmo", "cashapp", "cash app", "paypal", "money order"
            ),
            weight = 0.6f,
            description = "Money transfer services"
        ),
        TriggerPattern(
            id = "cryptocurrency",
            category = TriggerCategory.FINANCIAL,
            phrases = listOf(
                "bitcoin", "cryptocurrency", "crypto wallet", "btc", "ethereum",
                "crypto payment", "bitcoin atm", "crypto transfer"
            ),
            weight = 0.6f,
            description = "Cryptocurrency payment requests"
        ),
        TriggerPattern(
            id = "government_impersonation",
            category = TriggerCategory.IMPERSONATION,
            phrases = listOf(
                "irs", "internal revenue", "social security", "social security administration",
                "medicare", "federal agent", "government agency", "treasury department",
                "homeland security", "fbi", "dea"
            ),
            weight = 0.7f,
            description = "Government impersonation"
        ),
        TriggerPattern(
            id = "threat",
            category = TriggerCategory.THREAT,
            phrases = listOf(
                "arrest warrant", "warrant for your arrest", "suspended",
                "legal action", "lawsuit", "sue you", "going to jail",
                "police coming", "federal charges", "criminal charges"
            ),
            weight = 0.8f,
            description = "Threatening language"
        ),
        TriggerPattern(
            id = "verification",
            category = TriggerCategory.IMPERSONATION,
            phrases = listOf(
                "verify your account", "confirm your identity", "social security number",
                "ssn", "verify your ssn", "confirm your account", "account verification",
                "identity verification"
            ),
            weight = 0.5f,
            description = "Identity verification requests"
        ),
        TriggerPattern(
            id = "family_emergency",
            category = TriggerCategory.FAMILY_EMERGENCY,
            phrases = listOf(
                "grandchild", "grandson", "granddaughter", "your son", "your daughter",
                "family member", "in trouble", "needs help", "accident", "hospital"
            ),
            weight = 0.7f,
            description = "Family emergency scam"
        ),
        TriggerPattern(
            id = "prize_scam",
            category = TriggerCategory.PRIZE_SCAM,
            phrases = listOf(
                "you won", "you've won", "lottery", "sweepstakes", "prize money",
                "claim your prize", "winner", "congratulations you won",
                "lottery winner", "grand prize"
            ),
            weight = 0.6f,
            description = "Prize/lottery scam"
        ),
        TriggerPattern(
            id = "tech_support",
            category = TriggerCategory.IMPERSONATION,
            phrases = listOf(
                "tech support", "microsoft support", "apple support", "computer virus",
                "your computer", "remote access", "teamviewer", "anydesk",
                "virus detected", "malware detected"
            ),
            weight = 0.6f,
            description = "Tech support scam"
        ),
        TriggerPattern(
            id = "secrecy",
            category = TriggerCategory.URGENCY,
            phrases = listOf(
                "don't tell anyone", "keep this secret", "between us",
                "don't hang up", "stay on the line", "confidential matter"
            ),
            weight = 0.5f,
            description = "Secrecy pressure"
        )
    )
    
    override fun getAllTriggers(): Flow<List<TriggerPattern>> {
        return customTriggers.map { custom ->
            builtInTriggers + custom
        }
    }
    
    override fun getPrimaryTriggers(): List<TriggerPattern> {
        return builtInTriggers + customTriggers.value
    }
    
    override suspend fun addCustomTrigger(pattern: TriggerPattern) {
        customTriggers.value = customTriggers.value + pattern
    }
    
    override suspend fun removeCustomTrigger(patternId: String) {
        customTriggers.value = customTriggers.value.filter { it.id != patternId }
    }
}
