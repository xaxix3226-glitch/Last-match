package com.example.domain.transfer

import com.example.data.model.Position

enum class TransferType(val label: String) {
    PERMANENT("Permanent Transfer"),
    FREE_AGENT("Free Agent Signing"),
    LOAN("Loan Deal"),
    CONTRACT_RENEWAL("Contract Renewal")
}

enum class DealStage(val label: String) {
    OFFER_SUBMITTED("Bid Submitted - Awaiting Club"),
    OFFER_ACCEPTED("Bid Accepted - Negotiate Terms"),
    OFFER_REJECTED("Bid Rejected"),
    OFFER_COUNTERED("Club Counter-Offer Received"),
    TERMS_OFFERED("Terms Offered - Awaiting Player"),
    TERMS_ACCEPTED("Terms Agreed - Ready to Finalize"),
    TERMS_REJECTED("Terms Rejected"),
    TERMS_COUNTERED("Player Counter-Offer Received"),
    COMPLETED("Transfer Completed"),
    CANCELLED("Deal Cancelled")
}

enum class OfferDecision {
    ACCEPT,
    REJECT,
    COUNTEROFFER
}

data class ClubOfferTerms(
    val upfrontFee: Long,
    val instalmentsFee: Long = 0L,
    val instalmentMonths: Int = 0, // 0, 12, or 24 months
    val performanceBonus: Long = 0L,
    val performanceCondition: String = "",
    val sellOnClausePercent: Int = 0, // 0, 10, 15, 20, 25%
    val loanDurationMonths: Int = 12,
    val loanWageContributionPercent: Int = 100,
    val loanOptionalPurchaseFee: Long? = null,
    val loanIsMandatoryPurchase: Boolean = false,
    val loanCanRecallEarly: Boolean = true,
    val loanCanBeExtended: Boolean = true
) {
    val totalFinancialValue: Long
        get() = upfrontFee + instalmentsFee + performanceBonus
}

data class PersonalTerms(
    val weeklyWage: Long,
    val contractLengthYears: Int = 3,
    val signingBonus: Long = 0L,
    val appearanceBonus: Long = 0L,
    val goalCleanSheetBonus: Long = 0L,
    val squadRole: String = "First Team Regular" // Key Player, First Team Regular, Squad Rotation, Future Prospect
)

data class TransferNegotiation(
    val id: String,
    val playerId: String,
    val playerName: String,
    val playerAge: Int,
    val playerPosition: Position,
    val fromClubId: String,
    val fromClubName: String,
    val toClubId: String,
    val toClubName: String,
    val type: TransferType,
    val stage: DealStage,
    val clubOffer: ClubOfferTerms,
    val clubCounterOffer: ClubOfferTerms? = null,
    val personalTerms: PersonalTerms? = null,
    val playerCounterTerms: PersonalTerms? = null,
    val statusMessage: String,
    val dateInitiated: String,
    val dateResolved: String? = null
) {
    val isPendingAction: Boolean
        get() = stage in listOf(
            DealStage.OFFER_SUBMITTED,
            DealStage.OFFER_ACCEPTED,
            DealStage.OFFER_COUNTERED,
            DealStage.TERMS_OFFERED,
            DealStage.TERMS_ACCEPTED,
            DealStage.TERMS_COUNTERED
        )

    val isFinished: Boolean
        get() = stage == DealStage.COMPLETED || stage == DealStage.CANCELLED || stage == DealStage.OFFER_REJECTED || stage == DealStage.TERMS_REJECTED
}

data class TransferHistoryRecord(
    val id: String,
    val playerId: String,
    val playerName: String,
    val fromClubId: String,
    val fromClubName: String,
    val toClubId: String,
    val toClubName: String,
    val fee: Long,
    val type: TransferType,
    val date: String,
    val seasonYear: Int,
    val details: String
)

data class ClubOfferEvaluationResult(
    val decision: OfferDecision,
    val reason: String,
    val counterOffer: ClubOfferTerms? = null
)

data class PersonalTermsEvaluationResult(
    val decision: OfferDecision,
    val reason: String,
    val counterTerms: PersonalTerms? = null
)
