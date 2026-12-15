package com.example.domain.development

import com.example.data.model.Club
import com.example.data.model.DevelopmentSnapshot
import com.example.data.model.Player
import com.example.data.model.PositionCategory
import java.util.Random
import kotlin.math.roundToInt

object PlayerDevelopmentEngine {

    data class DevelopmentContext(
        val trainingFacilities: Int = 14,      // 1-20
        val youthAcademy: Int = 14,            // 1-20
        val coachingQuality: Int = 14,         // 1-20
        val attackingCoachingScore: Float = 50f, // 0-100
        val defensiveCoachingScore: Float = 50f, // 0-100
        val technicalCoachingScore: Float = 50f, // 0-100
        val physicalCoachingScore: Float = 50f,  // 0-100
        val youthDevelopmentQuality: Float = 50f,// 0-100
        val currentMatchday: Int = 1,
        val seasonYear: Int = 2026,
        val calendarDate: String = "2026-08-08",
        val teamTrainingFocus: String = "Balanced",
        val teamTrainingIntensity: String = "Normal",
        val matchMinutesPlayed: Int = 0,
        val isStarter: Boolean = false,
        val seed: Long? = null
    )

    /**
     * Evaluates and applies player development.
     *
     * Principles:
     * - Age is calculated dynamically from the player's Date of Birth and the world calendar.
     * - Potential Ability (PA) is a hard ceiling (CA <= PA).
     * - Physical development, peak prime years (26-29), and age-related physical decline (30+).
     * - Training focus guides individual attribute gains (Attacking, Defending, Physical, Passing/Balanced).
     * - Training intensity balances development speed against fatigue and injury risk.
     * - Match experience awards minutes and appearance progression, preventing reserve stagnation.
     * - Transient state (form, morale, stamina, injuries) is strictly separated from permanent attributes.
     */
    fun developPlayer(
        player: Player,
        context: DevelopmentContext
    ): Player {
        val rng = if (context.seed != null) Random(context.seed + player.id.hashCode() + context.currentMatchday) else Random()

        // 1. Sync Age from Date of Birth & Calendar Date
        val dateParts = context.calendarDate.split("-")
        val calYear = dateParts.getOrNull(0)?.toIntOrNull() ?: context.seasonYear
        val calMonth = dateParts.getOrNull(1)?.toIntOrNull() ?: 8
        val calDay = dateParts.getOrNull(2)?.toIntOrNull() ?: 8
        val dynamicAge = player.calculateAgeAt(calYear, calMonth, calDay)

        val currentCa = player.ca
        val maxPa = player.pa
        val headroom = (maxPa - currentCa).coerceAtLeast(0)

        // 2. Age Curve Factor
        // Adolescence: rapid physical and potential surge
        // 22-25: technical and tactical maturation
        // 26-29: peak prime stability
        // 30-33: gradual physical decline
        // 34+: accelerating veteran decline
        val ageFactor = when {
            dynamicAge <= 18 -> 0.45f
            dynamicAge <= 21 -> 0.35f
            dynamicAge <= 24 -> 0.20f
            dynamicAge <= 28 -> 0.05f
            dynamicAge <= 31 -> -0.15f
            dynamicAge <= 34 -> -0.45f
            dynamicAge <= 37 -> -0.90f
            else -> -1.5f
        }

        // 3. Facilities & Coaching Quality Factor
        val relevantFacility = if (dynamicAge <= 21) context.youthAcademy else context.trainingFacilities
        val facilityScore = ((relevantFacility - 10) / 10f) * 0.25f

        // Coaching quality: youth prospects (<= 20) are coached primarily by Youth Academy staff
        val effectiveCoaching = if (dynamicAge <= 20) {
            (context.coachingQuality * 0.35f + (context.youthDevelopmentQuality / 5f) * 0.65f)
        } else {
            context.coachingQuality.toFloat()
        }
        val coachingScore = ((effectiveCoaching - 10f) / 10f) * 1.20f

        // 4. Match Experience & Playing Time Factor
        val matchExperienceScore = when {
            context.isStarter || context.matchMinutesPlayed >= 60 -> 0.35f
            context.matchMinutesPlayed > 0 -> 0.15f
            player.stats.appearances >= 5 -> 0.05f
            else -> -0.15f // Stagnation from lack of competitive game time
        }

        // 5. Training Focus & Intensity Factor
        val activeIntensity = player.trainingIntensity.ifBlank { context.teamTrainingIntensity }
        val intensityBonus = when (activeIntensity.lowercase()) {
            "high", "double", "intensive" -> 0.35f
            "half", "light", "low" -> -0.25f
            else -> 0.0f
        }

        // 6. Professionalism, Determination & Mentality
        val professionalismScore = ((player.personality.professionalism - 65) / 35f) * 0.25f

        // 7. Performance & Form Rating (Baseline 7.0f)
        val formScore = ((player.formRating - 7.0f) * 0.20f).coerceIn(-0.30f, 0.30f)

        // 8. Injuries & Physical Fitness Penalties
        val injuryPenalty = if (player.injury.isInjured) -0.85f else 0.0f
        val fitnessScore = if (player.stamina >= 80) 0.10f else if (player.stamina < 60) -0.25f else 0.0f

        // 9. Controlled Variance
        val noise = (rng.nextFloat() * 0.16f - 0.08f)

        val totalScore = ageFactor + facilityScore + coachingScore + matchExperienceScore +
                intensityBonus + professionalismScore + formScore + injuryPenalty + fitnessScore + noise

        // Determine CA Delta (-2 to +2 per development evaluation)
        var caDelta = when {
            totalScore >= 1.65f && headroom >= 2 -> 2
            totalScore >= 0.70f && headroom >= 1 -> 1
            totalScore <= -1.45f -> -2
            totalScore <= -0.65f -> -1
            else -> 0
        }

        // Enforce strict ceiling: CA cannot exceed PA
        if (currentCa + caDelta > maxPa) {
            caDelta = (maxPa - currentCa).coerceAtLeast(0)
        }

        val newCa = (currentCa + caDelta).coerceIn(30, maxPa)

        // Adjust transient fatigue from training intensity (mitigated by physical coaching quality)
        var updatedStamina = player.stamina
        val physicalCoachingProtection = (context.physicalCoachingScore - 50f) / 50f
        if (activeIntensity.equals("high", ignoreCase = true) || activeIntensity.equals("double", ignoreCase = true)) {
            val drain = if (physicalCoachingProtection > 0.35f) 1 else 2
            updatedStamina = (updatedStamina - drain).coerceAtLeast(40)
        } else if (activeIntensity.equals("light", ignoreCase = true) || activeIntensity.equals("half", ignoreCase = true)) {
            val recovery = if (physicalCoachingProtection > 0.35f) 5 else 4
            updatedStamina = (updatedStamina + recovery).coerceAtMost(99)
        }

        // If no CA change and age matches, return player with updated age and stamina
        if (caDelta == 0) {
            return if (dynamicAge != player.age || updatedStamina != player.stamina) {
                player.copy(age = dynamicAge, stamina = updatedStamina)
            } else {
                player
            }
        }

        // Contextual explainable reason
        val reason = buildString {
            when {
                caDelta > 0 && dynamicAge <= 20 -> append("Youth development breakthrough in academy program")
                caDelta > 0 && (context.isStarter || context.matchMinutesPlayed > 0) -> append("First-team match experience & tactical development")
                caDelta > 0 && intensityBonus > 0 -> append("High intensity training progression")
                caDelta > 0 -> append("Technical training progression")
                caDelta < 0 && dynamicAge >= 32 -> append("Natural age-related physical and athletic decline")
                caDelta < 0 && player.injury.isInjured -> append("Physical setback from recurring injury")
                caDelta < 0 && matchExperienceScore < 0 -> append("Stagnation due to lack of competitive match minutes")
                else -> append("Tactical squad development routine")
            }
        }

        val snapshot = DevelopmentSnapshot(
            matchday = context.currentMatchday,
            seasonYear = context.seasonYear,
            currentAbility = newCa,
            delta = caDelta,
            reason = reason
        )

        // Attribute distribution guided by Training Focus, Player Position, and Staff Coaching Disciplines
        val activeFocus = player.trainingFocus.ifBlank { context.teamTrainingFocus }

        val paceMod = when {
            caDelta < 0 && dynamicAge >= 31 -> -1
            caDelta > 0 && (activeFocus.contains("Physical", ignoreCase = true) || activeFocus.contains("Attacking", ignoreCase = true) || dynamicAge <= 20 || context.physicalCoachingScore >= 75f) -> 1
            else -> 0
        }

        val shootMod = when {
            caDelta > 0 && (activeFocus.contains("Attacking", ignoreCase = true) || player.position.category == PositionCategory.FORWARD || context.attackingCoachingScore >= 75f) -> 1
            caDelta < 0 && player.position.category != PositionCategory.FORWARD -> -1
            else -> 0
        }

        val defMod = when {
            caDelta > 0 && (activeFocus.contains("Defending", ignoreCase = true) || player.position.category in listOf(PositionCategory.DEFENDER, PositionCategory.GOALKEEPER) || context.defensiveCoachingScore >= 75f) -> 1
            caDelta < 0 && player.position.category !in listOf(PositionCategory.DEFENDER, PositionCategory.GOALKEEPER) -> -1
            else -> 0
        }

        val passMod = when {
            caDelta > 0 && (activeFocus.contains("Passing", ignoreCase = true) || activeFocus.contains("General", ignoreCase = true) || activeFocus.contains("Balanced", ignoreCase = true) || player.position.category == PositionCategory.MIDFIELDER || context.technicalCoachingScore >= 75f) -> 1
            caDelta < 0 && dynamicAge >= 35 -> -1
            else -> 0
        }

        return player.copy(
            age = dynamicAge,
            currentAbility = newCa,
            stamina = updatedStamina,
            pace = (player.pace + paceMod).coerceIn(1, 99),
            passing = (player.passing + passMod).coerceIn(1, 99),
            shooting = (player.shooting + shootMod).coerceIn(1, 99),
            defending = (player.defending + defMod).coerceIn(1, 99),
            developmentHistory = (player.developmentHistory + snapshot).takeLast(25)
        )
    }

    /**
     * Develops an entire club squad for a matchday, accounting for starters, substitutes,
     * youth prospects, and syncing all player ages from Date of Birth.
     * Incorporates club coaching staff and youth department quality.
     */
    fun developClubSquad(
        club: Club,
        context: DevelopmentContext,
        matchdayStarterIds: Set<String> = emptySet(),
        matchMinutesMap: Map<String, Int> = emptyMap(),
        seed: Long? = null
    ): Club {
        val coachingReport = com.example.domain.staff.StaffEffectEngine.evaluateCoachingEffectiveness(club)
        val youthQuality = com.example.domain.staff.StaffEffectEngine.calculateYouthDevelopmentPercentage(club)

        val squadContext = context.copy(
            coachingQuality = coachingReport.overallCoachingQuality,
            attackingCoachingScore = coachingReport.attackingTrainingScore,
            defensiveCoachingScore = coachingReport.defensiveTrainingScore,
            technicalCoachingScore = coachingReport.technicalTrainingScore,
            physicalCoachingScore = coachingReport.physicalTrainingScore,
            youthDevelopmentQuality = youthQuality
        )

        val updatedSquad = club.squad.mapIndexed { idx, player ->
            val isStarter = player.id in matchdayStarterIds
            val minutes = matchMinutesMap[player.id] ?: if (isStarter) 90 else 0

            val playerCtx = squadContext.copy(
                isStarter = isStarter,
                matchMinutesPlayed = minutes,
                seed = seed?.let { it + idx * 31L + player.id.hashCode() }
            )
            developPlayer(player, playerCtx)
        }

        return club.copy(squad = updatedSquad)
    }
}
