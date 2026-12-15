package com.example.domain.medical

import com.example.data.model.Club
import com.example.data.model.Player
import java.util.Random
import kotlin.math.roundToInt

/**
 * Medical recovery, rehabilitation, and long-term health progression engine.
 *
 * Implements:
 * 1. Stepwise biological recovery with dynamic uncertainty narrowing.
 * 2. Phased return-to-training progression (Bed rest -> Light rehab -> Individual -> Non-contact -> Full squad -> Match fit).
 * 3. Influence of Medical Staff ratings (Head Physio, Sports Scientist, Rehab Facilities) and chosen treatments.
 * 4. Realistic reinjury risk modeling when players return prematurely or undertake high workloads.
 * 5. Rare, permanent physical attribute penalties and chronic vulnerability for serious/season-ending injuries.
 * 6. Full parity for both user and AI clubs.
 */
object MedicalRecoveryEngine {

    /**
     * Advances medical progression for an entire club squad over a specified number of calendar days (default 7 days per matchday).
     * Incorporates Head of Medical, Physiotherapist, and Sports Scientist effectiveness.
     */
    fun advanceClubMedical(
        club: Club,
        days: Int = 7,
        seed: Long? = null
    ): Club {
        val effectiveMedStaff = com.example.domain.staff.StaffEffectEngine.getEffectiveMedicalStaff(club)
        val medReport = com.example.domain.staff.StaffEffectEngine.evaluateMedicalEffectiveness(club)

        val updatedSquad = club.squad.mapIndexed { idx, player ->
            val playerSeed = if (seed != null) seed + player.id.hashCode() + idx else null
            advancePlayerMedical(
                player = player,
                medicalStaff = effectiveMedStaff,
                days = days,
                seed = playerSeed,
                staminaRecoveryBonus = medReport.staminaRecoveryBonus,
                relapseRiskModifier = medReport.relapseRiskModifier
            )
        }
        return club.copy(squad = updatedSquad)
    }

    /**
     * Advances medical state, rehabilitation, fatigue recovery, and sharpness for an individual player.
     */
    fun advancePlayerMedical(
        player: Player,
        medicalStaff: MedicalStaff = MedicalStaff(),
        days: Int = 7,
        seed: Long? = null,
        staminaRecoveryBonus: Int = 0,
        relapseRiskModifier: Float = 1.0f
    ): Player {
        val rng = if (seed != null) Random(seed + player.id.hashCode() + days) else Random()
        val currentInjury = player.injury

        // 1. If player has no active injury, process natural physical recovery (fatigue reduction, fitness)
        if (!currentInjury.isInjured || currentInjury.activeInjury == null) {
            val recoveredFatigue = (currentInjury.fatigue - (days * 4) - staminaRecoveryBonus).coerceAtLeast(10)
            val recoveredCondition = (currentInjury.condition + (days * 3) + staminaRecoveryBonus).coerceAtMost(100)
            val updatedInjuryState = currentInjury.copy(
                isInjured = false,
                activeInjury = null,
                weeksRemaining = 0,
                fatigue = recoveredFatigue,
                condition = recoveredCondition
            )
            return player.copy(injury = updatedInjuryState)
        }

        // 2. Active Injury Rehabilitation Progress
        val active = currentInjury.activeInjury

        // Staff effectiveness factors:
        // Head Physio (1-20): baseline 10 -> 1.0; 20 -> 1.15; 1 -> 0.85
        val physioFactor = 1.0f + ((medicalStaff.headPhysioRating - 10) / 10f) * 0.15f
        // Rehab Facility (1-20): baseline 10 -> 1.0; 20 -> 1.10; 1 -> 0.90
        val facilityFactor = 1.0f + ((medicalStaff.rehabFacilityLevel - 10) / 10f) * 0.10f
        // Treatment modifier:
        val treatmentFactor = active.treatment.recoveryMultiplier

        // Effective healing progress in days
        val effectiveHealingDays = days * physioFactor * facilityFactor * treatmentFactor
        val newDaysElapsed = active.daysElapsed + days
        val remainingDays = (active.currentEstimatedDays - effectiveHealingDays.roundToInt()).coerceAtLeast(0)

        // Progress percentage (0.0 to 1.0)
        val initialDays = active.initialEstimatedDays.coerceAtLeast(1)
        val progress = (1.0f - (remainingDays.toFloat() / initialDays.toFloat())).coerceIn(0.0f, 1.0f)

        // Uncertainty narrows as healing nears completion
        val newUncertainty = ((remainingDays * 0.20f)).roundToInt().coerceAtMost(active.uncertaintyDays)

        // Phased Return Progression:
        val newPhase = when {
            remainingDays <= 0 || progress >= 0.99f -> RecoveryPhase.MATCH_FIT
            progress >= 0.82f -> RecoveryPhase.FULL_TRAINING
            progress >= 0.60f -> RecoveryPhase.NON_CONTACT_TRAINING
            progress >= 0.38f -> RecoveryPhase.INDIVIDUAL_TRAINING
            progress >= 0.18f -> RecoveryPhase.LIGHT_REHAB
            else -> RecoveryPhase.BED_REST
        }

        // Sports Scientist reduces reinjury risk:
        val sportsSciBonus = ((medicalStaff.sportsScientistRating - 10) * 0.6f).roundToInt()
        val treatmentRiskDelta = (active.treatment.reinjuryRiskDelta * 100f).roundToInt()
        val rawRisk = ((1.0f - progress) * 45f).roundToInt() +
                treatmentRiskDelta - sportsSciBonus
        val calculatedReinjuryRisk = (rawRisk * relapseRiskModifier).roundToInt()

        val updatedReinjuryRisk = calculatedReinjuryRisk.coerceIn(5, 75)

        // Check if fully resolved
        if (remainingDays <= 0 || newPhase == RecoveryPhase.MATCH_FIT) {
            val resolvedRecord = active.copy(
                currentEstimatedDays = 0,
                uncertaintyDays = 0,
                daysElapsed = newDaysElapsed,
                progress = 1.0f,
                phase = RecoveryPhase.MATCH_FIT,
                reinjuryRiskPercentage = 5,
                isResolved = true,
                notes = "Fully recovered and cleared for match selection."
            )

            // Check for potential rare permanent attribute decline for serious / season-ending injuries
            val (updatedPlayerWithPenalty, finalRecord) = evaluateLongTermInjuryEffects(
                player = player,
                injury = resolvedRecord,
                medicalStaff = medicalStaff,
                rng = rng
            )

            val newHistory = (currentInjury.medicalHistory + finalRecord).takeLast(20)
            val clearedInjury = currentInjury.copy(
                isInjured = false,
                injuryName = null,
                weeksRemaining = 0,
                activeInjury = null,
                medicalHistory = newHistory,
                condition = 95,
                matchSharpness = (currentInjury.matchSharpness - 15).coerceAtLeast(40),
                fatigue = 15,
                cautiousReturn = false
            )

            return updatedPlayerWithPenalty.copy(injury = clearedInjury)
        }

        // Still recovering
        val updatedRecord = active.copy(
            currentEstimatedDays = remainingDays,
            uncertaintyDays = newUncertainty,
            daysElapsed = newDaysElapsed,
            progress = progress,
            phase = newPhase,
            reinjuryRiskPercentage = updatedReinjuryRisk
        )

        val updatedWeeks = (remainingDays + 6) / 7
        val updatedInjury = currentInjury.copy(
            isInjured = true,
            injuryName = updatedRecord.injuryName,
            weeksRemaining = updatedWeeks,
            activeInjury = updatedRecord,
            condition = (50 + (progress * 45).roundToInt()).coerceIn(40, 95),
            fatigue = (currentInjury.fatigue - days * 2).coerceAtLeast(10)
        )

        return player.copy(injury = updatedInjury)
    }

    /**
     * Evaluates whether a serious or season-ending injury causes permanent attribute reductions
     * or increased vulnerability upon resolution.
     */
    fun evaluateLongTermInjuryEffects(
        player: Player,
        injury: InjuryRecord,
        medicalStaff: MedicalStaff,
        rng: Random
    ): Pair<Player, InjuryRecord> {
        if (!injury.severity.isSerious) {
            return Pair(player, injury)
        }

        // Long-term effect probability:
        // Serious (43-120 days): ~6% baseline
        // Season-Ending (121-270 days): ~16% baseline
        val baseProb = if (injury.severity == InjurySeverity.SEASON_ENDING) 0.16f else 0.06f

        // Mitigated by top medical staff and surgery
        val staffMitigation = ((medicalStaff.headPhysioRating + medicalStaff.rehabFacilityLevel - 20) / 40f) * 0.05f
        val surgeryMitigation = if (injury.treatment == TreatmentType.SURGICAL_INTERVENTION) 0.03f else 0.0f

        val finalProb = (baseProb - staffMitigation - surgeryMitigation).coerceAtLeast(0.015f)

        if (rng.nextFloat() < finalProb) {
            // Apply permanent penalty:
            // 50% Pace loss (-1), 30% Stamina loss (-1), 20% Proneness increase (+1)
            val penaltyRoll = rng.nextFloat()
            val (updatedPlayer, note) = when {
                penaltyRoll < 0.50f && player.pace > 40 -> {
                    val newPace = (player.pace - 1).coerceAtLeast(30)
                    Pair(player.copy(pace = newPace), "-1 Pace permanent reduction from scar tissue")
                }
                penaltyRoll < 0.80f && player.stamina > 40 -> {
                    val newStamina = (player.stamina - 1).coerceAtLeast(30)
                    Pair(player.copy(stamina = newStamina), "-1 Stamina permanent reduction from joint wear")
                }
                else -> {
                    val newProneness = (player.injury.injuryProneness + 1).coerceAtMost(20)
                    val updatedInj = player.injury.copy(injuryProneness = newProneness)
                    Pair(player.copy(injury = updatedInj), "+1 Injury Susceptibility from recurring joint weakness")
                }
            }

            val finalRecord = injury.copy(
                lingeringAttributePenalty = note,
                notes = "${injury.notes} [Long-term effect: $note]"
            )
            return Pair(updatedPlayer, finalRecord)
        }

        return Pair(player, injury)
    }

    /**
     * Checks and applies reinjury if a player was fielded while not fully recovered.
     */
    fun evaluatePrematureReturnRisk(
        player: Player,
        matchMinutes: Int,
        rng: Random
    ): Pair<Player, Boolean> {
        val active = player.injury.activeInjury ?: return Pair(player, false)

        if (active.phase == RecoveryPhase.MATCH_FIT) {
            return Pair(player, false)
        }

        // Heightened risk if in Full Training or playing with a Knock
        val riskRoll = rng.nextInt(100)
        val threshold = if (player.injury.cautiousReturn) {
            (active.reinjuryRiskPercentage * 0.65f).roundToInt()
        } else {
            active.reinjuryRiskPercentage
        }

        if (riskRoll < threshold) {
            // Reinjury occurred!
            val additionalDays = if (active.severity == InjurySeverity.KNOCK) 10 else 21
            val newDays = active.currentEstimatedDays + additionalDays
            val relapsed = active.copy(
                currentEstimatedDays = newDays,
                initialEstimatedDays = active.initialEstimatedDays + additionalDays,
                phase = RecoveryPhase.LIGHT_REHAB,
                progress = 0.20f,
                reinjuryRiskPercentage = (active.reinjuryRiskPercentage + 20).coerceAtMost(85),
                notes = "${active.notes} [RELAPSE: Reinjured during early match return on ${active.occurrenceDate}]"
            )

            val updatedPlayer = player.copy(
                injury = player.injury.copy(
                    isInjured = true,
                    weeksRemaining = (newDays + 6) / 7,
                    activeInjury = relapsed
                )
            )
            return Pair(updatedPlayer, true)
        }

        return Pair(player, false)
    }

    /**
     * Sets a customized medical treatment for an injured player.
     */
    fun setTreatmentPlan(
        player: Player,
        treatment: TreatmentType
    ): Player {
        val active = player.injury.activeInjury ?: return player
        val updated = active.copy(treatment = treatment)
        return player.copy(injury = player.injury.copy(activeInjury = updated))
    }

    /**
     * Toggles cautious return-to-play clearance for an injured player.
     */
    fun toggleCautiousReturn(
        player: Player,
        enabled: Boolean
    ): Player {
        val active = player.injury.activeInjury
        val updatedActive = active?.copy(cautiousReturn = enabled)
        return player.copy(
            injury = player.injury.copy(
                cautiousReturn = enabled,
                activeInjury = updatedActive
            )
        )
    }
}
