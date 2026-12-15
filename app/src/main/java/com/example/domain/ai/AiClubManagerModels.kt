package com.example.domain.ai

import com.example.data.model.PositionCategory

enum class RecruitmentFocus(val label: String, val description: String) {
    STAR_PURCHASER("Galactico / Star Purchaser", "Aggressively pursues high CA elite players with major transfer fees."),
    BALANCED("Balanced Competitor", "Seeks proven starters and depth options aligned with division standards."),
    YOUTH_DEVELOPER("Youth Academy & Development", "Prioritizes internal youth and high-PA prospects over expensive stars."),
    BARGAIN_HUNTER("Bargain & Free Agent Hunter", "Focusses on free agents, expiring contracts, and affordable loans."),
    SURVIVAL_FOCUSED("Survival & Immediate Impact", "Needs immediate CA upgrades to battle relegation, prioritizing experienced veterans.")
}

enum class AiActionType(val label: String) {
    BUY_PLAYER("Permanent Transfer"),
    SIGN_FREE_AGENT("Free Agent Signing"),
    LOAN_IN("Loan Signing"),
    RENEW_CONTRACT("Contract Extension"),
    SELL_SURPLUS("Player Sale"),
    COMPETING_BID("Competing Transfer Offer")
}

data class AiClubPersonality(
    val recruitmentFocus: RecruitmentFocus,
    val youthPreference: Float, // 0.0 (buys replacements) to 1.0 (trusts youth)
    val financialDiscipline: Float, // 0.0 (spends big) to 1.0 (strict conservative saver)
    val targetCaMin: Int,
    val targetCaMax: Int,
    val maxBudgetPerPlayerRatio: Double // max fraction of transfer budget on a single deal
)

data class SquadNeed(
    val category: PositionCategory,
    val urgency: Int, // 1 (depth) to 5 (critical starter void)
    val desiredRole: String, // "Starter", "Rotation", "Prospect"
    val maxFeeBudget: Long,
    val maxWageBudget: Long,
    val reason: String
)

data class SquadAssessmentResult(
    val clubId: String,
    val clubName: String,
    val totalSquadSize: Int,
    val positionCounts: Map<PositionCategory, Int>,
    val identifiedNeeds: List<SquadNeed>,
    val surplusPlayerIds: List<String>,
    val expiringContractPlayers: List<String>, // player IDs needing contract renewal
    val internalYouthPromotedIds: List<String>,
    val averageCa: Float,
    val tacticalStyle: String
)

data class AiTransferDecision(
    val id: String,
    val matchday: Int,
    val date: String,
    val clubId: String,
    val clubName: String,
    val actionType: AiActionType,
    val targetPlayerId: String,
    val targetPlayerName: String,
    val financialTerms: String,
    val decisionReason: String
)
