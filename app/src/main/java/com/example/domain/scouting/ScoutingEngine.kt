package com.example.domain.scouting

import com.example.data.model.Formation
import com.example.data.model.Personality
import com.example.data.model.Player
import com.example.data.model.Position
import com.example.data.model.PositionCategory
import com.example.domain.market.PlayerMarketValueCalculator
import com.example.world.model.WorldPlayer
import kotlin.random.Random

object ScoutingEngine {

    /**
     * Generates a scouting report for a player based on user club formation,
     * realistic attribute analysis, and bounded scouting uncertainty.
     */
    fun generateScoutingReport(
        player: Player,
        userFormation: Formation = Formation.F_4_4_2,
        currentCalendarDate: String = "2026-08-08",
        isOwnPlayer: Boolean = false,
        seed: Long? = null,
        scoutingEffectiveness: com.example.domain.staff.ScoutingEffectivenessReport? = null
    ): ScoutingReport {
        val rng = if (seed != null) Random(seed) else Random(player.id.hashCode().toLong())

        val ca = player.ca
        val pa = player.pa
        val age = player.age

        // Estimate CA & PA with scouting uncertainty determined by scouting department ratings
        val maxCaError = scoutingEffectiveness?.caEstimationErrorMargin ?: 3
        val maxPaError = scoutingEffectiveness?.paEstimationErrorMargin ?: 4

        val (estCaMin, estCaMax, estPaMin, estPaMax) = if (isOwnPlayer) {
            listOf(ca, ca, pa, pa)
        } else {
            val caOffset = rng.nextInt(0, maxCaError + 1)
            val paOffsetMin = rng.nextInt(1, maxPaError + 1)
            val paOffsetMax = rng.nextInt(1, maxPaError + 1)
            listOf(
                (ca - caOffset).coerceAtLeast(1),
                (ca + caOffset).coerceAtMost(99),
                (pa - paOffsetMin).coerceAtLeast(ca),
                (pa + paOffsetMax).coerceAtMost(99)
            )
        }

        // Formation Suitability
        val (suitabilityScore, suitabilityDesc) = evaluateFormationSuitability(player.position, userFormation, player)

        // Strengths & Weaknesses
        val strengths = mutableListOf<String>()
        val weaknesses = mutableListOf<String>()

        if (player.pace >= 75) strengths.add("Electrifying pace and burst of speed in transition")
        if (player.passing >= 75) strengths.add("Incisive passing vision and distribution accuracy")
        if (player.shooting >= 75) strengths.add("Lethal finisher with composure in the penalty area")
        if (player.defending >= 75) strengths.add("Tenacious ball-winner with elite positional discipline")
        if (player.stamina >= 80) strengths.add("Superb physical engine capable of pressing for 90 minutes")
        if (player.morale >= 80) strengths.add("Determined mentality and leadership under pressure")
        if (player.physical.heightCm >= 190) strengths.add("Imposing aerial presence (${player.physical.heightCm} cm)")
        if (player.personality == Personality.MODEL_PROFESSIONAL || player.personality == Personality.RESOLUTE) {
            strengths.add("Exemplary professionalism and dedication to team tactical plans")
        }

        if (player.defending < 55 && (player.position.category == PositionCategory.DEFENDER || player.position == Position.DM)) {
            weaknesses.add("Vulnerable in 1-on-1 defensive duels and aerial clearances")
        }
        if (player.stamina < 65) weaknesses.add("Low stamina levels; struggles with high-intensity pressing")
        if (player.pace < 60 && (player.position.category == PositionCategory.FORWARD || player.position == Position.RB || player.position == Position.LB)) {
            weaknesses.add("Lacks the acceleration needed to exploit space on the flanks")
        }
        if (player.shooting < 55 && player.position == Position.ST) {
            weaknesses.add("Lacks clinical cutting edge in front of goal")
        }
        if (player.passing < 60 && player.position.category == PositionCategory.MIDFIELDER) {
            weaknesses.add("Limited passing range when pressured in midfield")
        }
        if (player.injury.injuryProneness >= 14) {
            weaknesses.add("History of recurring muscular fatigue and injury setbacks")
        }
        if (player.personality == Personality.CASUAL) {
            weaknesses.add("Can show lapses in tactical concentration")
        }

        if (strengths.isEmpty()) strengths.add("Reliable baseline squad player with well-rounded fundamental attributes")
        if (weaknesses.isEmpty()) weaknesses.add("No glaring tactical flaws observed at current competition level")

        // Value & Wage
        val estimatedValue = PlayerMarketValueCalculator.calculateForPlayer(player)
        val estimatedValueFormatted = PlayerMarketValueCalculator.formatCurrency(estimatedValue)

        // Grade & Recommendation
        val overallAssessment = (ca * 0.45 + pa * 0.35 + suitabilityScore * 0.20)
        val grade = when {
            overallAssessment >= 85 -> ScoutingGrade.A_PLUS
            overallAssessment >= 77 -> ScoutingGrade.A
            overallAssessment >= 68 -> ScoutingGrade.B
            overallAssessment >= 58 -> ScoutingGrade.C
            else -> ScoutingGrade.D
        }

        val recommendation = when {
            grade == ScoutingGrade.A_PLUS -> ScoutingRecommendation.SIGN_IMMEDIATELY
            grade == ScoutingGrade.A && age <= 23 -> ScoutingRecommendation.HIGH_PRIORITY
            grade == ScoutingGrade.A -> ScoutingRecommendation.HIGH_PRIORITY
            age <= 21 && (pa - ca) >= 10 -> ScoutingRecommendation.PROSPECT
            grade == ScoutingGrade.B -> ScoutingRecommendation.ROTATION_OPTION
            grade == ScoutingGrade.C -> ScoutingRecommendation.ROTATION_OPTION
            else -> ScoutingRecommendation.DO_NOT_SIGN
        }

        val scoutComment = when (recommendation) {
            ScoutingRecommendation.SIGN_IMMEDIATELY ->
                "Top-tier target. Possesses game-changing ability and fits our tactical blueprint seamlessly."
            ScoutingRecommendation.HIGH_PRIORITY ->
                "Would immediately elevate our starting eleven. Strong recommendation to monitor contract status."
            ScoutingRecommendation.PROSPECT ->
                "Raw talent with exceptional developmental ceiling. Investing now could pay massive long-term dividends."
            ScoutingRecommendation.ROTATION_OPTION ->
                "Solid depth option who can provide tactical cover across multiple fixtures."
            ScoutingRecommendation.DO_NOT_SIGN ->
                "Does not offer sufficient quality or development headroom for our current squad ambitions."
        }

        return ScoutingReport(
            playerId = player.id,
            scoutedDate = currentCalendarDate,
            estimatedCaMin = estCaMin,
            estimatedCaMax = estCaMax,
            estimatedPaMin = estPaMin,
            estimatedPaMax = estPaMax,
            grade = grade,
            recommendation = recommendation,
            formationSuitabilityScore = suitabilityScore,
            formationSuitabilityDescription = suitabilityDesc,
            strengths = strengths.take(4),
            weaknesses = weaknesses.take(3),
            estimatedValue = estimatedValue,
            estimatedValueFormatted = estimatedValueFormatted,
            scoutComment = scoutComment
        )
    }

    private fun evaluateFormationSuitability(
        position: Position,
        formation: Formation,
        player: Player
    ): Pair<Int, String> {
        val directMatch = formation.slots.any { it.preferredPosition == position }
        val acceptableMatch = formation.slots.any { it.acceptablePositions.contains(position) }
        val categoryMatch = formation.slots.any { it.preferredPosition.category == position.category }

        val score = when {
            directMatch -> 95
            acceptableMatch -> 85
            categoryMatch -> 72
            else -> 45
        }

        val desc = when {
            directMatch -> "Natural tactical fit for ${formation.displayName} as a starting ${position.fullName}"
            acceptableMatch -> "Versatile secondary fit for ${formation.displayName} across key tactical roles"
            categoryMatch -> "Adaptable to ${formation.displayName} within the ${position.category.name.lowercase().replaceFirstChar { it.uppercase() }} unit"
            else -> "Tactical mismatch; requires formation change or positional retraining"
        }

        return Pair(score, desc)
    }
}
