package com.example.data.model

enum class PromiseType(val displayName: String) {
    MORE_PLAYING_TIME("More Playing Time"),
    NEW_CONTRACT("New & Improved Contract"),
    FIGHT_FOR_TITLE("Challenge for the Title"),
    AVOID_RELEGATION("Avoid Relegation"),
    ACCEPT_TRANSFER_OFFER("Accept Acceptable Transfer Bid"),
    SPECIFIC_SQUAD_ROLE("Guaranteed Squad Role"),
    POSITION_CHANGE("Preferred Playing Position"),
    FUTURE_CAPTAINCY("Future Vice/Captaincy"),
    DEVELOPMENT_SUPPORT("Specialist Development Support")
}

enum class PromiseStatus(val displayName: String) {
    ACTIVE("Active"),
    FULFILLED("Fulfilled"),
    BROKEN("Broken"),
    RENEGOTIATED("Renegotiated")
}

data class PlayerPromise(
    val id: String,
    val playerId: String,
    val playerName: String,
    val type: PromiseType,
    val description: String,
    val createdMatchday: Int,
    val deadlineMatchday: Int,
    val targetCount: Int = 0,     // e.g. starts needed
    val currentCount: Int = 0,    // e.g. starts achieved so far
    val status: PromiseStatus = PromiseStatus.ACTIVE
)

data class ManagerResponseOption(
    val id: String,
    val text: String,
    val outcomeDescription: String,
    val immediateMoraleDelta: Int,
    val createdPromise: PlayerPromise? = null,
    val trustDelta: Int = 0,
    val relationshipDelta: Int = 0
)

data class PlayerRequest(
    val id: String,
    val playerId: String,
    val playerName: String,
    val playerPosition: String,
    val playerOverall: Int,
    val subject: String,
    val message: String,
    val urgencyLevel: Int = 1, // 1: Mild, 2: Moderate, 3: High
    val availableResponses: List<ManagerResponseOption> = emptyList()
)

data class PlayerHappiness(
    val playerId: String,
    val playingTimeScore: Int = 75,  // 0 - 100
    val wageScore: Int = 75,         // 0 - 100
    val ambitionScore: Int = 75,     // 0 - 100
    val relationshipScore: Int = 75, // 0 - 100
    val overallMorale: Int = 75,     // 0 - 100
    val moraleLabel: String = "Good",
    val primaryConcern: String? = null
)

data class DressingRoomAtmosphere(
    val harmonyScore: Int = 75,       // 0 - 100
    val teamConfidence: Int = 75,     // 0 - 100
    val atmosphereLabel: String = "United & Focused",
    val teamLeaders: List<String> = emptyList(),
    val influentialPlayers: List<String> = emptyList(),
    val leaderInfluenceBonus: Int = 0
)

/**
 * Tracks the deep bilateral relationship, trust, and psychological standing
 * between an individual player and the manager.
 */
data class PlayerRelationship(
    val playerId: String,
    val trustScore: Int = 75,           // 0 - 100: Faith in manager's promises and words
    val relationshipLevel: Int = 75,    // 0 - 100: Professional rapport & closeness
    val morale: Int = 75,               // 0 - 100: Personal happiness & energy
    val confidence: Int = 75,           // 0 - 100: Self-belief and form optimism
    val loyalty: Int = 70,              // 0 - 100: Resistance to poaching and transfer bids
    val contractSatisfaction: Int = 75, // 0 - 100: Satisfaction with current deal
    val transferRequestActive: Boolean = false, // Explicit transfer listing requested by player
    val brokenPromisesCount: Int = 0,
    val fulfilledPromisesCount: Int = 0,
    val lastInteractionMatchday: Int = 0,
    val sentimentSummary: String = "Content with managerial direction"
) {
    val relationshipLabel: String
        get() = when {
            relationshipLevel >= 85 -> "Devoted & Highly Supportive"
            relationshipLevel >= 70 -> "Positive & Trusting"
            relationshipLevel >= 55 -> "Professional & Respectful"
            relationshipLevel >= 40 -> "Distant & Skeptical"
            else -> "Strained & Hostile"
        }

    val trustLabel: String
        get() = when {
            trustScore >= 80 -> "Unshakable Trust"
            trustScore >= 65 -> "Solid Trust"
            trustScore >= 50 -> "Guarded"
            trustScore >= 35 -> "Low Trust"
            else -> "Zero Faith in Manager"
        }
}

enum class InteractionCategory(val title: String, val icon: String) {
    PLAYING_TIME("Playing Time & Role", "⏱️"),
    PRAISE_CRITICISM("Praise & Criticism", "⭐"),
    FORM_CONFIDENCE("Form & Confidence", "📈"),
    TRAINING_DEVELOPMENT("Training & Development", "🏋️"),
    INJURY_REHAB("Injury & Rehabilitation", "🩺"),
    CONTRACT_TRANSFERS("Contracts & Transfers", "📝"),
    DISCIPLINE_CONDUCT("Discipline & Conduct", "⚠️"),
    TACTICS_POSITION("Tactics & Positions", "📋"),
    CAPTAINCY_LEADERSHIP("Leadership & Captaincy", "👑"),
    RETIREMENT_CAREER("Retirement & Future", "👔")
}

enum class DialogueTone {
    ENCOURAGING,
    FIRM,
    DEMANDING,
    SYMPATHETIC,
    PROMISSORY,
    DISMISSIVE
}

data class InteractionDialogueOption(
    val id: String,
    val text: String,
    val tone: DialogueTone,
    val baseResponse: String,
    val trustDelta: Int,
    val moraleDelta: Int,
    val relationshipDelta: Int,
    val confidenceDelta: Int = 0,
    val newPromise: PlayerPromise? = null,
    val triggersTransferRequest: Boolean = false,
    val resolvesTransferRequest: Boolean = false,
    val dressingRoomImpactDelta: Int = 0
)

data class InteractionTopic(
    val id: String,
    val category: InteractionCategory,
    val title: String,
    val managerPrompt: String,
    val options: List<InteractionDialogueOption>
)

data class PlayerInteractionRecord(
    val id: String,
    val playerId: String,
    val playerName: String,
    val matchday: Int,
    val seasonYear: Int,
    val topicTitle: String,
    val managerChoiceText: String,
    val playerResponseText: String,
    val outcomeSummary: String,
    val relationshipDelta: Int,
    val moraleDelta: Int
)
