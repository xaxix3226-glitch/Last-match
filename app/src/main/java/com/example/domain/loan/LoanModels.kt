package com.example.domain.loan

import com.example.data.model.Position

enum class LoanDurationType(val label: String, val months: Int) {
    SHORT_TERM_3_MONTHS("3 Months (Short-Term)", 3),
    SHORT_TERM_6_MONTHS("6 Months (Half-Season)", 6),
    FULL_SEASON("Full Season (12 Months)", 12),
    MULTI_SEASON_2_YEARS("Multi-Season (24 Months)", 24)
}

enum class PurchaseOptionType(val label: String) {
    NONE("No Purchase Clause"),
    OPTIONAL_PURCHASE("Option to Buy (Discretionary)"),
    MANDATORY_PURCHASE("Mandatory Purchase (Obligation)")
}

enum class LoanStatus(val label: String) {
    ACTIVE("Active Loan"),
    COMPLETED_RETURNED("Completed - Returned to Parent Club"),
    COMPLETED_PURCHASED("Completed - Permanently Signed"),
    RECALLED("Recalled Early by Parent Club"),
    CANCELLED("Agreement Cancelled")
}

data class LoanAgreement(
    val id: String,
    val playerId: String,
    val playerName: String,
    val playerPosition: Position,
    val playerAge: Int,
    val parentClubId: String,
    val parentClubName: String,
    val borrowingClubId: String,
    val borrowingClubName: String,
    val startDate: String,
    val endDate: String,
    val seasonYear: Int,
    val durationType: LoanDurationType = LoanDurationType.FULL_SEASON,
    val durationMonths: Int = 12,
    val upfrontFee: Long = 0L,
    val wageContributionPercent: Int = 100, // % paid by borrowing club (0-100)
    val canRecallEarly: Boolean = true,
    val canBeExtended: Boolean = true,
    val purchaseOptionType: PurchaseOptionType = PurchaseOptionType.NONE,
    val purchaseOptionPrice: Long = 0L,
    val status: LoanStatus = LoanStatus.ACTIVE,
    // Performance & development tracking while on loan
    val appearancesOnLoan: Int = 0,
    val startsOnLoan: Int = 0,
    val minutesOnLoan: Int = 0,
    val goalsOnLoan: Int = 0,
    val assistsOnLoan: Int = 0,
    val cleanSheetsOnLoan: Int = 0,
    val averageRatingOnLoan: Float = 7.0f,
    val initialCa: Int = 0,
    val currentCa: Int = 0,
    val pa: Int = 0,
    val developmentNotes: List<String> = emptyList()
) {
    val parentClubWagePercent: Int
        get() = (100 - wageContributionPercent).coerceIn(0, 100)

    val isActive: Boolean
        get() = status == LoanStatus.ACTIVE

    val hasBuyClause: Boolean
        get() = purchaseOptionType != PurchaseOptionType.NONE && purchaseOptionPrice > 0L

    val hasMandatoryBuy: Boolean
        get() = purchaseOptionType == PurchaseOptionType.MANDATORY_PURCHASE && purchaseOptionPrice > 0L

    val caGrowth: Int
        get() = (currentCa - initialCa).coerceAtLeast(0)
}

data class LoanOfferTerms(
    val durationType: LoanDurationType = LoanDurationType.FULL_SEASON,
    val upfrontFee: Long = 0L,
    val wageContributionPercent: Int = 100,
    val canRecallEarly: Boolean = true,
    val canBeExtended: Boolean = true,
    val purchaseOptionType: PurchaseOptionType = PurchaseOptionType.NONE,
    val purchaseOptionPrice: Long = 0L
)

data class LoanValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null
)

data class LoanExecutionResult(
    val success: Boolean,
    val errorMessage: String? = null,
    val agreement: LoanAgreement? = null
)
