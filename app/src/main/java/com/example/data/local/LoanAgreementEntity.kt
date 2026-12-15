package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.Position
import com.example.domain.loan.LoanAgreement
import com.example.domain.loan.LoanDurationType
import com.example.domain.loan.LoanStatus
import com.example.domain.loan.PurchaseOptionType

@Entity(tableName = "loan_agreements")
data class LoanAgreementEntity(
    @PrimaryKey val id: String,
    val playerId: String,
    val playerName: String,
    val playerPosition: String,
    val playerAge: Int,
    val parentClubId: String,
    val parentClubName: String,
    val borrowingClubId: String,
    val borrowingClubName: String,
    val startDate: String,
    val endDate: String,
    val seasonYear: Int,
    val durationMonths: Int,
    val upfrontFee: Long,
    val wageContributionPercent: Int,
    val canRecallEarly: Boolean,
    val canBeExtended: Boolean,
    val purchaseOptionType: String,
    val purchaseOptionPrice: Long,
    val status: String,
    val appearancesOnLoan: Int,
    val startsOnLoan: Int,
    val minutesOnLoan: Int,
    val goalsOnLoan: Int,
    val assistsOnLoan: Int,
    val cleanSheetsOnLoan: Int,
    val averageRatingOnLoan: Float,
    val initialCa: Int,
    val currentCa: Int,
    val pa: Int,
    val developmentNotes: String // Delimited by |||
) {
    fun toDomain(): LoanAgreement {
        return LoanAgreement(
            id = id,
            playerId = playerId,
            playerName = playerName,
            playerPosition = try { Position.valueOf(playerPosition) } catch (_: Exception) { Position.CM },
            playerAge = playerAge,
            parentClubId = parentClubId,
            parentClubName = parentClubName,
            borrowingClubId = borrowingClubId,
            borrowingClubName = borrowingClubName,
            startDate = startDate,
            endDate = endDate,
            seasonYear = seasonYear,
            durationType = when (durationMonths) {
                3 -> LoanDurationType.SHORT_TERM_3_MONTHS
                6 -> LoanDurationType.SHORT_TERM_6_MONTHS
                24 -> LoanDurationType.MULTI_SEASON_2_YEARS
                else -> LoanDurationType.FULL_SEASON
            },
            durationMonths = durationMonths,
            upfrontFee = upfrontFee,
            wageContributionPercent = wageContributionPercent,
            canRecallEarly = canRecallEarly,
            canBeExtended = canBeExtended,
            purchaseOptionType = try { PurchaseOptionType.valueOf(purchaseOptionType) } catch (_: Exception) { PurchaseOptionType.NONE },
            purchaseOptionPrice = purchaseOptionPrice,
            status = try { LoanStatus.valueOf(status) } catch (_: Exception) { LoanStatus.ACTIVE },
            appearancesOnLoan = appearancesOnLoan,
            startsOnLoan = startsOnLoan,
            minutesOnLoan = minutesOnLoan,
            goalsOnLoan = goalsOnLoan,
            assistsOnLoan = assistsOnLoan,
            cleanSheetsOnLoan = cleanSheetsOnLoan,
            averageRatingOnLoan = averageRatingOnLoan,
            initialCa = initialCa,
            currentCa = currentCa,
            pa = pa,
            developmentNotes = if (developmentNotes.isNotBlank()) developmentNotes.split("|||") else emptyList()
        )
    }

    companion object {
        fun fromDomain(domain: LoanAgreement): LoanAgreementEntity {
            return LoanAgreementEntity(
                id = domain.id,
                playerId = domain.playerId,
                playerName = domain.playerName,
                playerPosition = domain.playerPosition.name,
                playerAge = domain.playerAge,
                parentClubId = domain.parentClubId,
                parentClubName = domain.parentClubName,
                borrowingClubId = domain.borrowingClubId,
                borrowingClubName = domain.borrowingClubName,
                startDate = domain.startDate,
                endDate = domain.endDate,
                seasonYear = domain.seasonYear,
                durationMonths = domain.durationMonths,
                upfrontFee = domain.upfrontFee,
                wageContributionPercent = domain.wageContributionPercent,
                canRecallEarly = domain.canRecallEarly,
                canBeExtended = domain.canBeExtended,
                purchaseOptionType = domain.purchaseOptionType.name,
                purchaseOptionPrice = domain.purchaseOptionPrice,
                status = domain.status.name,
                appearancesOnLoan = domain.appearancesOnLoan,
                startsOnLoan = domain.startsOnLoan,
                minutesOnLoan = domain.minutesOnLoan,
                goalsOnLoan = domain.goalsOnLoan,
                assistsOnLoan = domain.assistsOnLoan,
                cleanSheetsOnLoan = domain.cleanSheetsOnLoan,
                averageRatingOnLoan = domain.averageRatingOnLoan,
                initialCa = domain.initialCa,
                currentCa = domain.currentCa,
                pa = domain.pa,
                developmentNotes = domain.developmentNotes.joinToString("|||")
            )
        }
    }
}
