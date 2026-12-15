package com.example.domain.match

import com.example.data.model.Player
import com.example.data.model.Position
import com.example.data.model.PositionCategory

/**
 * Encapsulates the normalized (0.0 to 1.0) and 0-20 scale attributes of a player during a match,
 * along with their condition factor (form, fitness, morale).
 */
data class PlayerMatchAttributes(
    val player: Player,
    val config: MatchEngineConfig = MatchEngineConfig(),

    // Raw attributes mapped to 0-20 scale
    val pace20: Double,
    val acceleration20: Double,
    val finishing20: Double,
    val technique20: Double,
    val passing20: Double,
    val vision20: Double,
    val decisions20: Double,
    val composure20: Double,
    val firstTouch20: Double,
    val dribbling20: Double,
    val tackling20: Double,
    val strength20: Double,
    val jumpingReach20: Double,
    val concentration20: Double,
    val workRate20: Double,
    val stamina20: Double,
    val agility20: Double,

    // Goalkeeper specialist attributes on 0-20 scale
    val reflexes20: Double,
    val positioning20: Double,
    val handling20: Double,
    val oneOnOnes20: Double,
    val aerialAbility20: Double,
    val distribution20: Double,

    // Condition factors (0.0 - 100.0 inputs -> normalized factors)
    val formFactor: Double,
    val fitnessFactor: Double,
    val moraleFactor: Double,
    val conditionFactor: Double
) {
    // Normalized 0.0 - 1.0 attributes
    val paceNormalized: Double get() = (pace20 / config.attributeScale).coerceIn(0.0, 1.0)
    val accelerationNormalized: Double get() = (acceleration20 / config.attributeScale).coerceIn(0.0, 1.0)
    val finishingNormalized: Double get() = (finishing20 / config.attributeScale).coerceIn(0.0, 1.0)
    val techniqueNormalized: Double get() = (technique20 / config.attributeScale).coerceIn(0.0, 1.0)
    val passingNormalized: Double get() = (passing20 / config.attributeScale).coerceIn(0.0, 1.0)
    val visionNormalized: Double get() = (vision20 / config.attributeScale).coerceIn(0.0, 1.0)
    val decisionsNormalized: Double get() = (decisions20 / config.attributeScale).coerceIn(0.0, 1.0)
    val composureNormalized: Double get() = (composure20 / config.attributeScale).coerceIn(0.0, 1.0)
    val firstTouchNormalized: Double get() = (firstTouch20 / config.attributeScale).coerceIn(0.0, 1.0)
    val dribblingNormalized: Double get() = (dribbling20 / config.attributeScale).coerceIn(0.0, 1.0)
    val tacklingNormalized: Double get() = (tackling20 / config.attributeScale).coerceIn(0.0, 1.0)
    val strengthNormalized: Double get() = (strength20 / config.attributeScale).coerceIn(0.0, 1.0)
    val jumpingReachNormalized: Double get() = (jumpingReach20 / config.attributeScale).coerceIn(0.0, 1.0)
    val concentrationNormalized: Double get() = (concentration20 / config.attributeScale).coerceIn(0.0, 1.0)
    val workRateNormalized: Double get() = (workRate20 / config.attributeScale).coerceIn(0.0, 1.0)
    val staminaNormalized: Double get() = (stamina20 / config.attributeScale).coerceIn(0.0, 1.0)
    val agilityNormalized: Double get() = (agility20 / config.attributeScale).coerceIn(0.0, 1.0)

    val reflexesNormalized: Double get() = (reflexes20 / config.attributeScale).coerceIn(0.0, 1.0)
    val positioningNormalized: Double get() = (positioning20 / config.attributeScale).coerceIn(0.0, 1.0)
    val handlingNormalized: Double get() = (handling20 / config.attributeScale).coerceIn(0.0, 1.0)
    val oneOnOnesNormalized: Double get() = (oneOnOnes20 / config.attributeScale).coerceIn(0.0, 1.0)
    val aerialAbilityNormalized: Double get() = (aerialAbility20 / config.attributeScale).coerceIn(0.0, 1.0)
    val distributionNormalized: Double get() = (distribution20 / config.attributeScale).coerceIn(0.0, 1.0)

    /**
     * Calculates the goalkeeper specialist rating:
     * 0.25 * Reflexes + 0.20 * Positioning + 0.20 * Handling + 0.15 * OneOnOnes + 0.10 * AerialAbility + 0.10 * Distribution
     */
    val goalkeeperRating: Double
        get() = (
            config.gkReflexesWeight * reflexesNormalized +
            config.gkPositioningWeight * positioningNormalized +
            config.gkHandlingWeight * handlingNormalized +
            config.gkOneOnOnesWeight * oneOnOnesNormalized +
            config.gkAerialWeight * aerialAbilityNormalized +
            config.gkDistributionWeight * distributionNormalized
        ).coerceIn(0.0, 1.0)

    /**
     * Calculate role-specific attacking rating on 0.0 - 1.0 scale
     */
    fun calculateAttackingRating(assignedPosition: Position = player.position): Double {
        return when (assignedPosition) {
            Position.ST -> {
                // Striker: Finishing 30%, First Touch 15%, Decisions 15%, Pace 15%, Composure 15%, Shooting Technique 10%
                (
                    config.strikerFinishingWeight * finishingNormalized +
                    config.strikerFirstTouchWeight * firstTouchNormalized +
                    config.strikerDecisionsWeight * decisionsNormalized +
                    config.strikerPaceWeight * paceNormalized +
                    config.strikerComposureWeight * composureNormalized +
                    config.strikerTechniqueWeight * techniqueNormalized
                ).coerceIn(0.0, 1.0)
            }
            Position.LW, Position.RW -> {
                // Winger: Dribbling 25%, Pace 20%, Acceleration 15%, First Touch 15%, Passing 10%, Decisions 10%, Finishing 5%
                (
                    config.wingerDribblingWeight * dribblingNormalized +
                    config.wingerPaceWeight * paceNormalized +
                    config.wingerAccelerationWeight * accelerationNormalized +
                    config.wingerFirstTouchWeight * firstTouchNormalized +
                    config.wingerPassingWeight * passingNormalized +
                    config.wingerDecisionsWeight * decisionsNormalized +
                    config.wingerFinishingWeight * finishingNormalized
                ).coerceIn(0.0, 1.0)
            }
            Position.AM, Position.CM -> {
                // Central midfielder: Passing 25%, Vision 20%, Decisions 15%, First Touch 15%, Work Rate 10%, Stamina 10%, Composure 5%
                (
                    config.cmPassingWeight * passingNormalized +
                    config.cmVisionWeight * visionNormalized +
                    config.cmDecisionsWeight * decisionsNormalized +
                    config.cmFirstTouchWeight * firstTouchNormalized +
                    config.cmWorkRateWeight * workRateNormalized +
                    config.cmStaminaWeight * staminaNormalized +
                    config.cmComposureWeight * composureNormalized
                ).coerceIn(0.0, 1.0)
            }
            Position.DM -> {
                (
                    0.25 * passingNormalized +
                    0.20 * visionNormalized +
                    0.20 * firstTouchNormalized +
                    0.20 * decisionsNormalized +
                    0.15 * composureNormalized
                ).coerceIn(0.0, 1.0)
            }
            Position.LB, Position.RB -> {
                (
                    0.30 * paceNormalized +
                    0.25 * passingNormalized +
                    0.20 * dribblingNormalized +
                    0.15 * decisionsNormalized +
                    0.10 * staminaNormalized
                ).coerceIn(0.0, 1.0)
            }
            Position.CB -> {
                (
                    0.35 * passingNormalized +
                    0.35 * jumpingReachNormalized +
                    0.15 * decisionsNormalized +
                    0.15 * strengthNormalized
                ).coerceIn(0.0, 1.0)
            }
            Position.GK -> {
                (distributionNormalized * 0.70 + passingNormalized * 0.30).coerceIn(0.0, 1.0)
            }
        }
    }

    /**
     * Calculate role-specific defensive rating on 0.0 - 1.0 scale
     */
    fun calculateDefensiveRating(assignedPosition: Position = player.position): Double {
        return when (assignedPosition) {
            Position.CB -> {
                // Centre-back: Tackling 25%, Strength 20%, Jumping Reach 15%, Concentration 15%, Decisions 15%, Pace 10%
                (
                    config.cbTacklingWeight * tacklingNormalized +
                    config.cbStrengthWeight * strengthNormalized +
                    config.cbJumpingReachWeight * jumpingReachNormalized +
                    config.cbConcentrationWeight * concentrationNormalized +
                    config.cbDecisionsWeight * decisionsNormalized +
                    config.cbPaceWeight * paceNormalized
                ).coerceIn(0.0, 1.0)
            }
            Position.LB, Position.RB -> {
                // Full-back: Tackling 20%, Pace 20%, Stamina 15%, Agility 15%, Decisions 15%, Passing 10%, Strength 5%
                (
                    config.fbTacklingWeight * tacklingNormalized +
                    config.fbPaceWeight * paceNormalized +
                    config.fbStaminaWeight * staminaNormalized +
                    config.fbAgilityWeight * agilityNormalized +
                    config.fbDecisionsWeight * decisionsNormalized +
                    config.fbPassingWeight * passingNormalized +
                    config.fbStrengthWeight * strengthNormalized
                ).coerceIn(0.0, 1.0)
            }
            Position.DM -> {
                // Defensive midfielder: Tackling 20%, Decisions 20%, Work Rate 15%, Passing 15%, Strength 10%, Stamina 10%, Concentration 10%
                (
                    config.cdmTacklingWeight * tacklingNormalized +
                    config.cdmDecisionsWeight * decisionsNormalized +
                    config.cdmWorkRateWeight * workRateNormalized +
                    config.cdmPassingWeight * passingNormalized +
                    config.cdmStrengthWeight * strengthNormalized +
                    config.cdmStaminaWeight * staminaNormalized +
                    config.cdmConcentrationWeight * concentrationNormalized
                ).coerceIn(0.0, 1.0)
            }
            Position.CM, Position.AM -> {
                (
                    0.30 * tacklingNormalized +
                    0.25 * workRateNormalized +
                    0.25 * decisionsNormalized +
                    0.20 * concentrationNormalized
                ).coerceIn(0.0, 1.0)
            }
            Position.LW, Position.RW -> {
                (
                    0.30 * tacklingNormalized +
                    0.30 * workRateNormalized +
                    0.20 * paceNormalized +
                    0.20 * decisionsNormalized
                ).coerceIn(0.0, 1.0)
            }
            Position.ST -> {
                (
                    0.40 * workRateNormalized +
                    0.30 * decisionsNormalized +
                    0.30 * tacklingNormalized
                ).coerceIn(0.0, 1.0)
            }
            Position.GK -> goalkeeperRating
        }
    }

    companion object {
        fun from(player: Player, config: MatchEngineConfig = MatchEngineConfig()): PlayerMatchAttributes {
            // Map 1-100 attributes (scaled by player morale) to 0-20 scale
            val pPace = (player.effectivePace / 5.0).coerceIn(1.0, 20.0)
            val pStamina = (player.effectiveStamina / 5.0).coerceIn(1.0, 20.0)
            val pShooting = (player.effectiveShooting / 5.0).coerceIn(1.0, 20.0)
            val pPassing = (player.effectivePassing / 5.0).coerceIn(1.0, 20.0)
            val pDefending = (player.effectiveDefending / 5.0).coerceIn(1.0, 20.0)

            val heightCm = player.physical.heightCm.coerceIn(160, 205)
            val weightKg = player.physical.weightKg.coerceIn(60, 100)
            val professionalism = player.personality.professionalism.toDouble()
            val determination = player.personality.determination.toDouble()
            val overall = player.effectiveOverall.toDouble()

            val acceleration = ((player.effectivePace * 0.95 + player.effectiveStamina * 0.05) / 5.0).coerceIn(1.0, 20.0)
            val finishing = pShooting
            val technique = ((player.effectiveShooting * 0.65 + player.effectivePassing * 0.35) / 5.0).coerceIn(1.0, 20.0)
            val vision = ((player.effectivePassing * 0.75 + determination * 0.25) / 5.0).coerceIn(1.0, 20.0)
            val decisions = ((overall * 0.60 + determination * 0.40) / 5.0).coerceIn(1.0, 20.0)
            val composure = ((overall * 0.50 + professionalism * 0.50) / 5.0).coerceIn(1.0, 20.0)
            val firstTouch = ((player.effectivePassing * 0.55 + player.effectivePace * 0.25 + player.effectiveShooting * 0.20) / 5.0).coerceIn(1.0, 20.0)
            val dribbling = ((player.effectivePace * 0.50 + player.effectivePassing * 0.30 + player.effectiveShooting * 0.20) / 5.0).coerceIn(1.0, 20.0)
            val tackling = pDefending
            val strength = ((player.effectiveDefending * 0.50 + (weightKg - 60) * 1.25) / 5.0).coerceIn(1.0, 20.0)
            val jumpingReach = (((heightCm - 160) * (20.0 / 45.0))).coerceIn(1.0, 20.0)
            val concentration = ((professionalism * 0.70 + player.effectiveDefending * 0.30) / 5.0).coerceIn(1.0, 20.0)
            val workRate = ((determination * 0.60 + player.effectiveStamina * 0.40) / 5.0).coerceIn(1.0, 20.0)
            val agility = ((player.effectivePace * 0.65 + (205 - heightCm) * 0.8) / 5.0).coerceIn(1.0, 20.0)

            // Specialist GK attributes
            val reflexes = ((player.effectiveDefending * 0.70 + player.effectivePace * 0.30) / 5.0).coerceIn(1.0, 20.0)
            val positioning = ((player.effectiveDefending * 0.80 + player.effectiveStamina * 0.20) / 5.0).coerceIn(1.0, 20.0)
            val handling = ((player.effectiveDefending * 0.75 + player.effectivePassing * 0.25) / 5.0).coerceIn(1.0, 20.0)
            val oneOnOnes = ((player.effectiveDefending * 0.60 + player.effectivePace * 0.40) / 5.0).coerceIn(1.0, 20.0)
            val aerial = ((player.effectiveDefending * 0.40 + ((heightCm.coerceIn(175, 205) - 175) * (20.0 / 30.0)) * 3.0) / 5.0).coerceIn(1.0, 20.0)
            val distribution = pPassing

            // Condition factors:
            // form: formRating (5.0 - 10.0) mapped to 0-100
            val form100 = ((player.formRating.coerceIn(5.0f, 10.0f) - 5.0) / 5.0 * 100.0).coerceIn(0.0, 100.0)
            val fitness100 = player.effectiveStamina.toDouble().coerceIn(0.0, 100.0)
            val morale100 = player.morale.toDouble().coerceIn(0.0, 100.0)

            val formFactor = config.formBase + config.formSlope * (form100 / 100.0)
            val fitnessFactor = config.fitnessBase + config.fitnessSlope * (fitness100 / 100.0)
            val moraleFactor = config.moraleBase + config.moraleSlope * (morale100 / 100.0)

            // Injury impairment if playing while injured
            val injuryPenalty = when {
                !player.injury.isInjured -> 1.0
                player.hasInjuryKnock -> 0.88 // carrying a minor knock
                else -> 0.50 // playing with active serious injury
            }
            val conditionFactor = formFactor * fitnessFactor * moraleFactor * injuryPenalty

            return PlayerMatchAttributes(
                player = player,
                config = config,
                pace20 = pPace,
                acceleration20 = acceleration,
                finishing20 = finishing,
                technique20 = technique,
                passing20 = pPassing,
                vision20 = vision,
                decisions20 = decisions,
                composure20 = composure,
                firstTouch20 = firstTouch,
                dribbling20 = dribbling,
                tackling20 = tackling,
                strength20 = strength,
                jumpingReach20 = jumpingReach,
                concentration20 = concentration,
                workRate20 = workRate,
                stamina20 = pStamina,
                agility20 = agility,
                reflexes20 = reflexes,
                positioning20 = positioning,
                handling20 = handling,
                oneOnOnes20 = oneOnOnes,
                aerialAbility20 = aerial,
                distribution20 = distribution,
                formFactor = formFactor,
                fitnessFactor = fitnessFactor,
                moraleFactor = moraleFactor,
                conditionFactor = conditionFactor
            )
        }
    }
}
