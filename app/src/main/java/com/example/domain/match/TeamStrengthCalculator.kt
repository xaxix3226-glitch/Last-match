package com.example.domain.match

import com.example.data.model.Club
import com.example.data.model.Formation
import com.example.data.model.Mentality
import com.example.data.model.Player
import com.example.data.model.Position
import com.example.data.model.PositionCategory

data class TeamRatings(
    val attackRating: Float,
    val midfieldRating: Float,
    val defenseRating: Float,
    val goalkeeperRating: Float,
    val overallStrength: Float,
    val attackStrengthNormalized: Double = (attackRating / 100.0).coerceIn(0.0, 1.0),
    val defenceStrengthNormalized: Double = (defenseRating / 100.0).coerceIn(0.0, 1.0),
    val attackMultiplier: Double = (0.75 + attackStrengthNormalized).coerceIn(0.75, 1.75),
    val defenceMultiplier: Double = (0.75 + defenceStrengthNormalized).coerceIn(0.75, 1.75)
)

object TeamStrengthCalculator {

    val defaultConfig = MatchEngineConfig()

    /**
     * Calculates team ratings using the explicit mathematical model:
     * 1. Normalized attributes
     * 2. Player condition factors
     * 3. Role-specific ratings
     * 4. Formation-weighted outfield ratings for attack and defense
     * 5. Goalkeeper specialist rating
     */
    fun calculateRatings(
        club: Club,
        starters: List<Player>,
        formation: Formation = club.formation,
        mentality: Mentality = club.mentality,
        tactics: com.example.domain.tactics.TeamTactics = club.tactics,
        config: MatchEngineConfig = defaultConfig,
        seed: Long? = null
    ): TeamRatings {
        val safeStarters = if (starters.size == 11) starters else club.squad.take(11)
        val slotMap = formation.slots.associateBy { it.slotIndex }

        var weightedAttackSum = 0.0
        var attackWeightSum = 0.0

        var weightedDefenseSum = 0.0
        var defenseWeightSum = 0.0

        var totalMidfieldContribution = 0.0
        var midfieldCount = 0

        var gkRatingNormalized = 0.70

        safeStarters.forEachIndexed { index, player ->
            val slot = slotMap[index]
            val assignedPos = slot?.preferredPosition ?: player.position

            val positionalSuitability = when {
                slot == null -> 1.0
                player.position == slot.preferredPosition -> 1.0
                player.position in slot.acceptablePositions -> 0.90
                player.position.category == slot.preferredPosition.category -> 0.80
                else -> 0.65 // Penalty for playing completely out of natural category
            }

            // Role suitability evaluated as a bounded performance influence (0.92 - 1.08)
            val assignedRole = com.example.domain.tactics.PlayerRole.fromRoleString(player.role, assignedPos)
            val roleResult = com.example.domain.tactics.RoleSuitabilityCalculator.calculateSuitability(player, assignedRole)
            val roleMultiplier = roleResult.performanceMultiplier

            val pAttrs = PlayerMatchAttributes.from(player, config)
            val condition = pAttrs.conditionFactor * positionalSuitability * roleMultiplier

            if (assignedPos == Position.GK || player.position.category == PositionCategory.GOALKEEPER) {
                gkRatingNormalized = pAttrs.goalkeeperRating * condition
            } else {
                val attRating = pAttrs.calculateAttackingRating(assignedPos) * condition
                val defRating = pAttrs.calculateDefensiveRating(assignedPos) * condition

                // Outfield role weights in team attacking and defensive phases
                val roleAttWeight = when (player.position.category) {
                    PositionCategory.FORWARD -> 2.0
                    PositionCategory.MIDFIELDER -> if (assignedPos in listOf(Position.LW, Position.RW, Position.AM)) 1.5 else 1.0
                    PositionCategory.DEFENDER -> if (assignedPos in listOf(Position.LB, Position.RB)) 0.6 else 0.3
                    PositionCategory.GOALKEEPER -> 0.0
                }

                val roleDefWeight = when (player.position.category) {
                    PositionCategory.DEFENDER -> if (assignedPos == Position.CB) 2.0 else 1.5
                    PositionCategory.MIDFIELDER -> if (assignedPos == Position.DM) 1.6 else 1.0
                    PositionCategory.FORWARD -> 0.4
                    PositionCategory.GOALKEEPER -> 0.0
                }

                weightedAttackSum += attRating * roleAttWeight
                attackWeightSum += roleAttWeight

                weightedDefenseSum += defRating * roleDefWeight
                defenseWeightSum += roleDefWeight

                if (player.position.category == PositionCategory.MIDFIELDER) {
                    totalMidfieldContribution += (pAttrs.passingNormalized * 0.5 + pAttrs.decisionsNormalized * 0.3 + pAttrs.workRateNormalized * 0.2) * condition
                    midfieldCount++
                }
            }
        }

        val attackStrength = if (attackWeightSum > 0.0) (weightedAttackSum / attackWeightSum).coerceIn(0.0, 1.0) else 0.5
        val defenceStrength = if (defenseWeightSum > 0.0) (weightedDefenseSum / defenseWeightSum).coerceIn(0.0, 1.0) else 0.5
        val midfieldControl = if (midfieldCount > 0) (totalMidfieldContribution / midfieldCount).coerceIn(0.0, 1.0) else 0.5

        // Tactical adjustments bounded strictly
        val tacticsAttBonus = when (tactics.pressingIntensity) {
            "Gegenpress" -> 0.03
            "High Press" -> 0.02
            else -> 0.0
        } + when (tactics.buildUpApproach) {
            "Play Out From Back" -> 0.02
            "Direct To Target" -> 0.01
            else -> 0.0
        } + when (tactics.chanceCreation) {
            "Shoot on Sight" -> 0.015
            "Work into Box" -> 0.02
            else -> 0.01
        } + (if (tactics.counterAttack) 0.015 else 0.0)

        val tacticsDefBonus = when (tactics.defensiveLine) {
            "Deep" -> 0.03
            else -> 0.0
        } + when (tactics.tacklingIntensity) {
            "Aggressive" -> 0.03
            "Cautious" -> -0.02
            else -> 0.0
        } + when (tactics.pressingIntensity) {
            "Low Block" -> 0.04
            else -> 0.0
        } + when (tactics.defensiveWidth) {
            "Narrow" -> 0.02
            else -> 0.01
        } + (if (tactics.offsideTrap) 0.015 else 0.0)

        val tacticsMidBonus = when (tactics.defensiveLine) {
            "High Line" -> 0.03
            "Deep" -> -0.03
            else -> 0.0
        } + when (tactics.passingStyle) {
            "Short" -> 0.03
            "Long Ball" -> -0.02
            else -> 0.0
        } + when (tactics.progressionThroughMidfield) {
            "Work Through Middle" -> 0.025
            else -> 0.01
        } + (if (tactics.counterPressing) 0.02 else 0.0)

        // Mentality adjustments
        val adjustedAttackStrength = ((attackStrength + tacticsAttBonus) * mentality.attackModifier).coerceIn(0.05, 0.99)
        val adjustedDefenceStrength = ((defenceStrength + tacticsDefBonus) * mentality.defenseModifier).coerceIn(0.05, 0.99)
        val adjustedMidfieldControl = (midfieldControl + tacticsMidBonus).coerceIn(0.05, 0.99)

        val attackMultiplier = (config.baseStrengthOffset + adjustedAttackStrength).coerceIn(config.minMultiplier, config.maxMultiplier)
        val defenceMultiplier = (config.baseStrengthOffset + adjustedDefenceStrength).coerceIn(config.minMultiplier, config.maxMultiplier)

        val attackRatingScore = (adjustedAttackStrength * 100.0).toFloat()
        val defenseRatingScore = (adjustedDefenceStrength * 100.0).toFloat()
        val midfieldRatingScore = (adjustedMidfieldControl * 100.0).toFloat()
        val gkRatingScore = (gkRatingNormalized * 100.0).toFloat()
        val overall = (attackRatingScore * 0.35f + midfieldRatingScore * 0.30f + defenseRatingScore * 0.25f + gkRatingScore * 0.10f)

        return TeamRatings(
            attackRating = attackRatingScore,
            midfieldRating = midfieldRatingScore,
            defenseRating = defenseRatingScore,
            goalkeeperRating = gkRatingScore,
            overallStrength = overall,
            attackStrengthNormalized = adjustedAttackStrength,
            defenceStrengthNormalized = adjustedDefenceStrength,
            attackMultiplier = attackMultiplier,
            defenceMultiplier = defenceMultiplier
        )
    }
}
