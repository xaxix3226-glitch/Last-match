package com.example.domain.match

/**
 * Chance types during a match, each having its own baseline shot quality (xG),
 * generation probability, and specific tactical characteristics.
 */
enum class ChanceType(
    val label: String,
    val baseShotQuality: Double,
    val generationWeight: Double
) {
    CLEAR_CHANCE("Clear Cut Chance", 0.38, 0.15),
    ONE_ON_ONE("One-on-One", 0.42, 0.12),
    NORMAL_CHANCE("In-the-Box Chance", 0.16, 0.45),
    LONG_RANGE("Long-Range Strike", 0.05, 0.15),
    HEADER("Aerial Header", 0.14, 0.13)
}

/**
 * Configurable mathematical coefficients, attribute weights, condition ranges,
 * shot rate constants, and xG parameters for the football match engine.
 */
data class MatchEngineConfig(
    // 1. Normalization
    val attributeScale: Double = 20.0,

    // 2. Player Condition formulas
    // formFactor = formBase + formSlope * (form / 100.0)
    val formBase: Double = 0.85,
    val formSlope: Double = 0.30,
    // fitnessFactor = fitnessBase + fitnessSlope * (fitness / 100.0)
    val fitnessBase: Double = 0.70,
    val fitnessSlope: Double = 0.30,
    // moraleFactor = moraleBase + moraleSlope * (morale / 100.0)
    val moraleBase: Double = 0.90,
    val moraleSlope: Double = 0.10,

    // 3. Attacking role weights (sum to 1.0)
    // Striker: Finishing 30%, First Touch 15%, Decisions (Off-the-ball) 15%, Pace 15%, Composure 15%, Technique 10%
    val strikerFinishingWeight: Double = 0.30,
    val strikerFirstTouchWeight: Double = 0.15,
    val strikerDecisionsWeight: Double = 0.15,
    val strikerPaceWeight: Double = 0.15,
    val strikerComposureWeight: Double = 0.15,
    val strikerTechniqueWeight: Double = 0.10,

    // Winger: Dribbling 25%, Pace 20%, Acceleration 15%, First Touch 15%, Passing 10%, Decisions 10%, Finishing 5%
    val wingerDribblingWeight: Double = 0.25,
    val wingerPaceWeight: Double = 0.20,
    val wingerAccelerationWeight: Double = 0.15,
    val wingerFirstTouchWeight: Double = 0.15,
    val wingerPassingWeight: Double = 0.10,
    val wingerDecisionsWeight: Double = 0.10,
    val wingerFinishingWeight: Double = 0.05,

    // Central midfielder: Passing 25%, Vision 20%, Decisions 15%, First Touch 15%, Work Rate 10%, Stamina 10%, Composure 5%
    val cmPassingWeight: Double = 0.25,
    val cmVisionWeight: Double = 0.20,
    val cmDecisionsWeight: Double = 0.15,
    val cmFirstTouchWeight: Double = 0.15,
    val cmWorkRateWeight: Double = 0.10,
    val cmStaminaWeight: Double = 0.10,
    val cmComposureWeight: Double = 0.05,

    // 4. Defensive role weights (sum to 1.0)
    // Centre-back: Tackling 25%, Strength 20%, Jumping Reach 15%, Concentration 15%, Decisions 15%, Pace 10%
    val cbTacklingWeight: Double = 0.25,
    val cbStrengthWeight: Double = 0.20,
    val cbJumpingReachWeight: Double = 0.15,
    val cbConcentrationWeight: Double = 0.15,
    val cbDecisionsWeight: Double = 0.15,
    val cbPaceWeight: Double = 0.10,

    // Full-back: Tackling 20%, Pace 20%, Stamina 15%, Agility 15%, Decisions 15%, Passing 10%, Strength 5%
    val fbTacklingWeight: Double = 0.20,
    val fbPaceWeight: Double = 0.20,
    val fbStaminaWeight: Double = 0.15,
    val fbAgilityWeight: Double = 0.15,
    val fbDecisionsWeight: Double = 0.15,
    val fbPassingWeight: Double = 0.10,
    val fbStrengthWeight: Double = 0.05,

    // Defensive midfielder: Tackling 20%, Decisions 20%, Work Rate 15%, Passing 15%, Strength 10%, Stamina 10%, Concentration 10%
    val cdmTacklingWeight: Double = 0.20,
    val cdmDecisionsWeight: Double = 0.20,
    val cdmWorkRateWeight: Double = 0.15,
    val cdmPassingWeight: Double = 0.15,
    val cdmStrengthWeight: Double = 0.10,
    val cdmStaminaWeight: Double = 0.10,
    val cdmConcentrationWeight: Double = 0.10,

    // Goalkeeper specialist weights (sum to 1.0)
    // 0.25 Reflexes + 0.20 Positioning + 0.20 Handling + 0.15 OneOnOnes + 0.10 AerialAbility + 0.10 Distribution
    val gkReflexesWeight: Double = 0.25,
    val gkPositioningWeight: Double = 0.20,
    val gkHandlingWeight: Double = 0.20,
    val gkOneOnOnesWeight: Double = 0.15,
    val gkAerialWeight: Double = 0.10,
    val gkDistributionWeight: Double = 0.10,

    // 5. Strengths and Multipliers bounds
    val baseStrengthOffset: Double = 0.75,
    val minMultiplier: Double = 0.75,
    val maxMultiplier: Double = 1.75,

    // Shot rate: baseShotRate * attackMultiplier / defenceMultiplier * tacticMultiplier * homeMultiplier * fatigueMultiplier
    // 0.13 expected shots per minute gives ~11.7 shots per team per 90 min
    val baseShotRate: Double = 0.13,
    val minShotRate: Double = 0.02,
    val maxShotRate: Double = 0.35,
    val homeAdvantageShotMultiplier: Double = 1.08,

    // 6. Expected Goals (xG) formula coefficients
    // xG = clamp(baseShotQuality + 0.12*(Finishing - 0.5) + 0.08*(Composure - 0.5) + 0.10*(Technique - 0.5) + 0.08*(Decisions - 0.5) + chanceBonus - gkBonus - defPressure, 0.02, 0.80)
    val finishingXgCoefficient: Double = 0.12,
    val composureXgCoefficient: Double = 0.08,
    val techniqueXgCoefficient: Double = 0.10,
    val decisionsXgCoefficient: Double = 0.08,
    val minXg: Double = 0.02,
    val maxXg: Double = 0.80,

    // 7. Tactical fouls, cards, and injuries
    val baseFoulProbabilityPerMinute: Double = 0.11,
    val yellowCardOnFoulProbability: Double = 0.14,
    val redCardOnFoulProbability: Double = 0.015,
    val injuryProbabilityPerMinute: Double = 0.002
)
