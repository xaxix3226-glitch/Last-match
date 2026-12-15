package com.example.domain.loan

import com.example.data.model.DevelopmentSnapshot
import com.example.data.model.GameState
import com.example.data.model.Player
import com.example.data.model.PositionCategory
import com.example.world.model.WorldDatabase
import kotlin.math.roundToInt
import kotlin.random.Random

object LoanDevelopmentEngine {

    data class LoanDevelopmentCycleResult(
        val updatedGameState: GameState,
        val updatedAgreements: List<LoanAgreement>,
        val progressReports: List<String>
    )

    /**
     * Evaluates and updates development for all players currently on loan.
     * Incorporates playing time, facilities, coaching, match rating, age curve,
     * and strictly respects the Potential Ability (PA) ceiling.
     */
    fun processLoanDevelopment(
        gameState: GameState,
        worldDatabase: WorldDatabase,
        seed: Long? = null
    ): LoanDevelopmentCycleResult {
        val rng = if (seed != null) Random(seed + gameState.currentMatchday) else Random(System.currentTimeMillis())
        var state = gameState
        val updatedAgreements = mutableListOf<LoanAgreement>()
        val reports = mutableListOf<String>()

        val activeLoans = state.activeLoans.filter { it.isActive }
        if (activeLoans.isEmpty()) {
            return LoanDevelopmentCycleResult(state, state.activeLoans, emptyList())
        }

        val updatedClubs = state.clubs.map { club ->
            var squad = club.squad

            // Process any loaned-in player at this club
            squad = squad.map { player ->
                val agreement = activeLoans.firstOrNull { it.playerId == player.id && it.borrowingClubId == club.id }
                if (agreement == null) {
                    player
                } else {
                    val worldClub = worldDatabase.clubs[club.id]
                    val facilities = worldClub?.facilities?.trainingFacilities ?: 14
                    val youthAcademy = worldClub?.facilities?.youthAcademy ?: 14
                    val coachingQuality = (facilities + youthAcademy) / 2

                    // Determine match participation for this cycle
                    val playedMatch = rng.nextDouble() < 0.85 // 85% chance of appearing if fit
                    val matchMinutes = if (playedMatch) rng.nextInt(60, 91) else rng.nextInt(10, 30)
                    val isStarter = matchMinutes >= 65
                    val matchScore = (6.0f + rng.nextFloat() * 2.2f).coerceIn(5.5f, 9.5f)

                    // Goal / Assist chance based on position
                    val scored = when (player.position.category) {
                        PositionCategory.FORWARD -> if (rng.nextDouble() < 0.38) 1 else 0
                        PositionCategory.MIDFIELDER -> if (rng.nextDouble() < 0.18) 1 else 0
                        PositionCategory.DEFENDER -> if (rng.nextDouble() < 0.05) 1 else 0
                        PositionCategory.GOALKEEPER -> 0
                    }
                    val assisted = when (player.position.category) {
                        PositionCategory.MIDFIELDER -> if (rng.nextDouble() < 0.28) 1 else 0
                        PositionCategory.FORWARD -> if (rng.nextDouble() < 0.20) 1 else 0
                        PositionCategory.DEFENDER -> if (rng.nextDouble() < 0.08) 1 else 0
                        PositionCategory.GOALKEEPER -> 0
                    }
                    val cleanSheet = if (player.position.category == PositionCategory.GOALKEEPER || player.position.category == PositionCategory.DEFENDER) {
                        if (rng.nextDouble() < 0.35) 1 else 0
                    } else 0

                    // Calculate development delta
                    val currentCa = player.ca
                    val maxPa = player.pa
                    val headroom = (maxPa - currentCa).coerceAtLeast(0)

                    val ageFactor = when {
                        player.age <= 18 -> 0.45f
                        player.age <= 21 -> 0.35f
                        player.age <= 23 -> 0.20f
                        player.age <= 26 -> 0.08f
                        else -> 0.0f
                    }

                    val facilityBonus = ((coachingQuality - 10) / 10f) * 0.15f
                    val performanceBonus = ((matchScore - 6.5f) / 3f) * 0.15f
                    val playingTimeBonus = if (isStarter) 0.25f else 0.10f

                    val totalGrowthPoints = (ageFactor + facilityBonus + performanceBonus + playingTimeBonus)
                        .coerceAtLeast(0.0f)

                    // Periodic CA gain check (gradual, not guaranteed on every matchday)
                    val willGrow = headroom > 0 && (rng.nextDouble() < (totalGrowthPoints * 0.35).coerceIn(0.05, 0.50))
                    val caDelta = if (willGrow) 1 else 0
                    val newCa = (currentCa + caDelta).coerceAtMost(maxPa)

                    val updatedHistory = if (caDelta > 0) {
                        player.developmentHistory + DevelopmentSnapshot(
                            matchday = state.currentMatchday,
                            seasonYear = state.seasonYear,
                            currentAbility = newCa,
                            delta = caDelta,
                            reason = "Loan development at ${club.name} (Starts: ${agreement.startsOnLoan + 1}, Min: $matchMinutes)"
                        )
                    } else {
                        player.developmentHistory
                    }

                    // Update player attributes slightly if CA increased
                    val updatedPlayer = if (caDelta > 0) {
                        player.copy(
                            currentAbility = newCa,
                            passing = (player.passing + (if (rng.nextBoolean()) 1 else 0)).coerceAtMost(99),
                            defending = (player.defending + (if (rng.nextBoolean()) 1 else 0)).coerceAtMost(99),
                            shooting = (player.shooting + (if (rng.nextBoolean()) 1 else 0)).coerceAtMost(99),
                            stamina = (player.stamina + (if (rng.nextBoolean()) 1 else 0)).coerceAtMost(99),
                            pace = (player.pace + (if (rng.nextBoolean()) 1 else 0)).coerceAtMost(99),
                            formRating = (player.formRating * 0.8f + matchScore * 0.2f),
                            developmentHistory = updatedHistory
                        )
                    } else {
                        player.copy(
                            formRating = (player.formRating * 0.85f + matchScore * 0.15f)
                        )
                    }

                    // Update LoanAgreement stats
                    val newApps = agreement.appearancesOnLoan + (if (playedMatch) 1 else 0)
                    val newStarts = agreement.startsOnLoan + (if (isStarter) 1 else 0)
                    val newMinutes = agreement.minutesOnLoan + matchMinutes
                    val newGoals = agreement.goalsOnLoan + scored
                    val newAssists = agreement.assistsOnLoan + assisted
                    val newCleanSheets = agreement.cleanSheetsOnLoan + cleanSheet
                    val newAvgRating = if (newApps > 0) {
                        ((agreement.averageRatingOnLoan * (newApps - 1)) + matchScore) / newApps
                    } else agreement.averageRatingOnLoan

                    val devNote = if (caDelta > 0) {
                        "${state.calendarDate}: CA improved from $currentCa to $newCa (+1) during loan spell."
                    } else null

                    val updatedNotes = if (devNote != null) agreement.developmentNotes + devNote else agreement.developmentNotes

                    val updatedAgreement = agreement.copy(
                        appearancesOnLoan = newApps,
                        startsOnLoan = newStarts,
                        minutesOnLoan = newMinutes,
                        goalsOnLoan = newGoals,
                        assistsOnLoan = newAssists,
                        cleanSheetsOnLoan = newCleanSheets,
                        averageRatingOnLoan = newAvgRating,
                        currentCa = newCa,
                        developmentNotes = updatedNotes
                    )
                    updatedAgreements.add(updatedAgreement)

                    if (caDelta > 0) {
                        reports.add("${player.name} progressed to CA $newCa while on loan at ${club.name}.")
                    }

                    updatedPlayer
                }
            }

            club.copy(squad = squad)
        }

        // Merge updated agreements with remaining active loans
        val finalAgreements = state.activeLoans.map { existing ->
            updatedAgreements.firstOrNull { it.id == existing.id } ?: existing
        }

        return LoanDevelopmentCycleResult(
            updatedGameState = state.copy(clubs = updatedClubs, activeLoans = finalAgreements),
            updatedAgreements = finalAgreements,
            progressReports = reports
        )
    }
}
