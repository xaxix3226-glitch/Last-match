package com.example.domain.medical

import com.example.data.model.Player
import java.util.Random
import java.util.UUID
import kotlin.math.roundToInt

/**
 * Realistic Football Injury Risk Calculation Engine.
 *
 * Implements:
 * 1. Calibrated baseline injury probability per 90 minutes (~1.5% for time-off injuries, ~2.0% for knocks).
 * 2. Multi-factor risk calculation (workload, fatigue, condition, contact intensity, injury susceptibility, history, training load).
 * 3. Strictly bounded multiplier scaling (0.6x to 2.5x) to eliminate unrealistic spikes.
 * 4. Deterministic and reproducible seeded randomness.
 */
object InjuryRiskEngine {

    const val BASELINE_INJURY_PROBABILITY_PER_90: Float = 0.015f // ~1.5% per 90 min for injuries requiring time off
    const val BASELINE_KNOCK_PROBABILITY_PER_90: Float = 0.020f  // ~2.0% per 90 min for minor knocks
    const val MIN_RISK_MULTIPLIER: Float = 0.60f
    const val MAX_RISK_MULTIPLIER: Float = 2.50f

    /**
     * Calculates the bounded composite injury risk multiplier (0.6x to 2.5x) for a player.
     * Incorporates Sports Science workload protection and injury prevention.
     */
    fun calculateRiskMultiplier(
        player: Player,
        matchMinutes: Int = 90,
        contactIntensityModifier: Float = 1.0f,
        trainingIntensity: String = "Normal",
        staffWorkloadProtectionModifier: Float = 1.0f
    ): Float {
        // 1. Fatigue & Condition factor (baseline: fatigue 20, stamina 80)
        // Fatigue (0-100): high fatigue elevates risk
        val fatigueVal = player.injury.fatigue.coerceIn(0, 100)
        val staminaVal = player.stamina.coerceIn(1, 100)
        val fatigueFactor = 0.85f + (fatigueVal / 100f) * 0.45f // 0.85 to 1.30

        // Stamina resistance: higher stamina provides muscular resilience
        val staminaResistance = 1.15f - (staminaVal / 100f) * 0.30f // 0.85 to 1.15

        // 2. Accumulated workload & Match minutes factor
        val minutesFactor = when {
            matchMinutes >= 80 -> 1.15f
            matchMinutes >= 60 -> 1.05f
            matchMinutes >= 30 -> 0.90f
            else -> 0.70f
        }

        // 3. Contact intensity from tactical aggressive tackling / fouls
        val safeContact = contactIntensityModifier.coerceIn(0.80f, 1.40f)

        // 4. Individual injury susceptibility (1-20 scale; default 5, baseline 10)
        val pronenessVal = player.injury.injuryProneness.coerceIn(1, 20)
        val pronenessFactor = 0.70f + (pronenessVal / 20f) * 0.60f // 0.73 to 1.30

        // 5. Recent medical history factor (scar tissue / vulnerability from past injuries)
        val recentInjuriesCount = player.injury.medicalHistory.takeLast(3).size
        val historyFactor = 1.0f + (recentInjuriesCount * 0.08f).coerceAtMost(0.24f)

        // 6. Training intensity factor
        val trainingFactor = when (trainingIntensity.lowercase()) {
            "high", "double", "intensive" -> 1.25f
            "light", "half", "low" -> 0.80f
            else -> 1.0f
        }

        // 7. Sports Science workload protection modifier (0.80x elite to 1.25x poor)
        val workloadProtection = staffWorkloadProtectionModifier.coerceIn(0.70f, 1.40f)

        // Composite risk calculation without runaway multiplicative compounding:
        // Use a weighted blend around baseline 1.0
        val composite = 1.0f +
                (fatigueFactor - 1.0f) * 0.40f +
                (staminaResistance - 1.0f) * 0.30f +
                (minutesFactor - 1.0f) * 0.35f +
                (safeContact - 1.0f) * 0.45f +
                (pronenessFactor - 1.0f) * 0.50f +
                (historyFactor - 1.0f) * 0.30f +
                (trainingFactor - 1.0f) * 0.35f +
                (workloadProtection - 1.0f) * 0.40f

        return composite.coerceIn(MIN_RISK_MULTIPLIER, MAX_RISK_MULTIPLIER)
    }

    /**
     * Determines whether an injury occurs during match play and returns an InjuryRecord if so.
     */
    fun rollMatchInjury(
        player: Player,
        currentMinute: Int,
        contactIntensityModifier: Float = 1.0f,
        calendarDate: String = "2026-08-15",
        seed: Long? = null
    ): InjuryRecord? {
        val rng = if (seed != null) Random(seed + player.id.hashCode() + currentMinute) else Random()

        val multiplier = calculateRiskMultiplier(
            player = player,
            matchMinutes = currentMinute,
            contactIntensityModifier = contactIntensityModifier
        )

        // Per-minute probability derived from 90-minute expectation
        // P(at least 1 in 90) = 1 - (1 - p)^90 => p ≈ P_90 / 90
        val timeOffProbPerMinute = (BASELINE_INJURY_PROBABILITY_PER_90 * multiplier) / 90f
        val knockProbPerMinute = (BASELINE_KNOCK_PROBABILITY_PER_90 * multiplier) / 90f

        val roll = rng.nextFloat()

        return when {
            roll < timeOffProbPerMinute -> {
                // Time-off injury: Minor, Moderate, Serious, or Season-Ending
                generateInjuryRecord(
                    player = player,
                    forceKnock = false,
                    calendarDate = calendarDate,
                    rng = rng
                )
            }
            roll < (timeOffProbPerMinute + knockProbPerMinute) -> {
                // In-match Knock
                generateInjuryRecord(
                    player = player,
                    forceKnock = true,
                    calendarDate = calendarDate,
                    rng = rng
                )
            }
            else -> null
        }
    }

    /**
     * Evaluates daily or weekly training injury risk.
     */
    fun rollTrainingInjury(
        player: Player,
        trainingIntensity: String,
        calendarDate: String = "2026-08-15",
        seed: Long? = null
    ): InjuryRecord? {
        val rng = if (seed != null) Random(seed + player.id.hashCode()) else Random()
        val multiplier = calculateRiskMultiplier(
            player = player,
            matchMinutes = 0,
            trainingIntensity = trainingIntensity
        )

        // Baseline weekly training injury probability: ~0.8%
        val weeklyTrainingProb = 0.008f * multiplier
        if (rng.nextFloat() < weeklyTrainingProb) {
            val isKnock = rng.nextFloat() < 0.40f
            return generateInjuryRecord(
                player = player,
                forceKnock = isKnock,
                calendarDate = calendarDate,
                rng = rng
            )
        }
        return null
    }

    /**
     * Synthesizes an anatomically realistic injury record with appropriate severity,
     * estimated recovery duration, and uncertainty.
     */
    fun generateInjuryRecord(
        player: Player,
        forceKnock: Boolean,
        calendarDate: String,
        rng: Random,
        diagnosisUncertaintyModifier: Float = 1.0f
    ): InjuryRecord {
        val severity = if (forceKnock) {
            InjurySeverity.KNOCK
        } else {
            // Weighted severity distribution for football injuries requiring time off:
            // ~60% Minor, ~28% Moderate, ~9% Serious, ~3% Season-Ending
            val sevRoll = rng.nextFloat()
            when {
                sevRoll < 0.60f -> InjurySeverity.MINOR
                sevRoll < 0.88f -> InjurySeverity.MODERATE
                sevRoll < 0.97f -> InjurySeverity.SERIOUS
                else -> InjurySeverity.SEASON_ENDING
            }
        }

        // Body area selection based on football epidemiology:
        // Hamstrings, Knees, Ankles, Groin, Thigh account for ~80% of injuries
        val bodyArea = selectBodyArea(severity, rng)
        val injuryName = selectInjuryName(bodyArea, severity, rng)

        // Calculate initial days and uncertainty (modulated by Head of Medical diagnosis accuracy)
        val initialDays = rng.nextInt(severity.maxDays - severity.minDays + 1) + severity.minDays
        val baseUncertainty = when (severity) {
            InjurySeverity.KNOCK -> if (initialDays > 1) 1 else 0
            InjurySeverity.MINOR -> rng.nextInt(3) + 1 // 1-3 days uncertainty
            InjurySeverity.MODERATE -> rng.nextInt(6) + 3 // 3-8 days uncertainty
            InjurySeverity.SERIOUS -> rng.nextInt(14) + 7 // 7-20 days uncertainty
            InjurySeverity.SEASON_ENDING -> rng.nextInt(28) + 14 // 14-41 days uncertainty
        }
        val uncertainty = (baseUncertainty * diagnosisUncertaintyModifier).roundToInt().coerceAtLeast(if (severity == InjurySeverity.KNOCK) 0 else 1)

        val initialPhase = when (severity) {
            InjurySeverity.KNOCK -> RecoveryPhase.FULL_TRAINING
            InjurySeverity.MINOR -> RecoveryPhase.LIGHT_REHAB
            else -> RecoveryPhase.BED_REST
        }

        val defaultTreatment = when (severity) {
            InjurySeverity.KNOCK -> TreatmentType.CONSERVATIVE_REST
            InjurySeverity.MINOR -> TreatmentType.CONSERVATIVE_REST
            InjurySeverity.MODERATE -> TreatmentType.INTENSIVE_REHAB
            InjurySeverity.SERIOUS -> if (bodyArea == BodyArea.KNEE || bodyArea == BodyArea.FOOT) TreatmentType.SURGICAL_INTERVENTION else TreatmentType.INTENSIVE_REHAB
            InjurySeverity.SEASON_ENDING -> TreatmentType.SURGICAL_INTERVENTION
        }

        val initialReinjuryRisk = when (severity) {
            InjurySeverity.KNOCK -> 10
            InjurySeverity.MINOR -> 18
            InjurySeverity.MODERATE -> 28
            InjurySeverity.SERIOUS -> 40
            InjurySeverity.SEASON_ENDING -> 50
        }

        return InjuryRecord(
            id = "inj_${UUID.randomUUID().toString().take(8)}",
            injuryName = injuryName,
            severity = severity,
            bodyArea = bodyArea,
            occurrenceDate = calendarDate,
            initialEstimatedDays = initialDays,
            currentEstimatedDays = initialDays,
            uncertaintyDays = uncertainty,
            daysElapsed = 0,
            progress = 0.0f,
            phase = initialPhase,
            treatment = defaultTreatment,
            reinjuryRiskPercentage = initialReinjuryRisk,
            cautiousReturn = false,
            isResolved = false,
            notes = "Diagnosed on $calendarDate during training/match play."
        )
    }

    private fun selectBodyArea(severity: InjurySeverity, rng: Random): BodyArea {
        if (severity == InjurySeverity.SEASON_ENDING) {
            // Season ending is predominantly Knee ACL, Achilles, or complex fracture
            return if (rng.nextFloat() < 0.65f) BodyArea.KNEE else if (rng.nextFloat() < 0.5f) BodyArea.CALF else BodyArea.FOOT
        }
        val roll = rng.nextFloat()
        return when {
            roll < 0.32f -> BodyArea.HAMSTRING
            roll < 0.52f -> BodyArea.KNEE
            roll < 0.70f -> BodyArea.ANKLE
            roll < 0.82f -> BodyArea.THIGH
            roll < 0.90f -> BodyArea.GROIN
            roll < 0.94f -> BodyArea.CALF
            roll < 0.97f -> BodyArea.FOOT
            roll < 0.99f -> BodyArea.HEAD
            else -> BodyArea.BACK
        }
    }

    private fun selectInjuryName(bodyArea: BodyArea, severity: InjurySeverity, rng: Random): String {
        return when (bodyArea) {
            BodyArea.HAMSTRING -> when (severity) {
                InjurySeverity.KNOCK -> "Hamstring Tightness"
                InjurySeverity.MINOR -> "Mild Hamstring Strain"
                InjurySeverity.MODERATE -> "Grade 2 Hamstring Tear"
                InjurySeverity.SERIOUS -> "Severe Biceps Femoris Rupture"
                InjurySeverity.SEASON_ENDING -> "Complete Hamstring Tendon Avulsion"
            }
            BodyArea.KNEE -> when (severity) {
                InjurySeverity.KNOCK -> "Knee Contusion"
                InjurySeverity.MINOR -> "MCL Sprain"
                InjurySeverity.MODERATE -> "Partial Meniscus Tear"
                InjurySeverity.SERIOUS -> "Torn Meniscus & Capsule Strain"
                InjurySeverity.SEASON_ENDING -> "Anterior Cruciate Ligament (ACL) Rupture"
            }
            BodyArea.ANKLE -> when (severity) {
                InjurySeverity.KNOCK -> "Twisted Ankle"
                InjurySeverity.MINOR -> "Lateral Ankle Ligament Sprain"
                InjurySeverity.MODERATE -> "High Ankle Syndesmosis Sprain"
                InjurySeverity.SERIOUS -> "Severe Ankle Ligament Tear"
                InjurySeverity.SEASON_ENDING -> "Ankle Fracture-Dislocation"
            }
            BodyArea.THIGH -> when (severity) {
                InjurySeverity.KNOCK -> "Dead Leg (Contusion)"
                InjurySeverity.MINOR -> "Quadriceps Strain"
                InjurySeverity.MODERATE -> "Rectus Femoris Tear"
                InjurySeverity.SERIOUS -> "Deep Thigh Muscle Hematoma"
                InjurySeverity.SEASON_ENDING -> "Tendon Rupture in Quadriceps"
            }
            BodyArea.GROIN -> when (severity) {
                InjurySeverity.KNOCK -> "Groin Soreness"
                InjurySeverity.MINOR -> "Adductor Strain"
                InjurySeverity.MODERATE -> "Grade 2 Groin Pull"
                InjurySeverity.SERIOUS -> "Sports Hernia (Athletic Pubalgia)"
                InjurySeverity.SEASON_ENDING -> "Severe Symphysis Instability"
            }
            BodyArea.CALF -> when (severity) {
                InjurySeverity.KNOCK -> "Calf Cramp & Bruise"
                InjurySeverity.MINOR -> "Gastrocnemius Strain"
                InjurySeverity.MODERATE -> "Soleus Muscle Tear"
                InjurySeverity.SERIOUS -> "Severe Calf Tear"
                InjurySeverity.SEASON_ENDING -> "Ruptured Achilles Tendon"
            }
            BodyArea.FOOT -> when (severity) {
                InjurySeverity.KNOCK -> "Stubbed Toe & Foot Bruise"
                InjurySeverity.MINOR -> "Bruised Metatarsal"
                InjurySeverity.MODERATE -> "Plantar Fascia Strain"
                InjurySeverity.SERIOUS -> "Fractured 5th Metatarsal"
                InjurySeverity.SEASON_ENDING -> "Lisfranc Ligament Rupture"
            }
            BodyArea.HEAD -> when (severity) {
                InjurySeverity.KNOCK -> "Facial Cut & Dizziness"
                InjurySeverity.MINOR -> "Mild Concussion Protocol"
                InjurySeverity.MODERATE -> "Moderate Concussion with Headaches"
                InjurySeverity.SERIOUS -> "Severe Concussion & Facial Fracture"
                InjurySeverity.SEASON_ENDING -> "Complex Craniofacial Fracture"
            }
            BodyArea.BACK -> when (severity) {
                InjurySeverity.KNOCK -> "Lower Back Stiffness"
                InjurySeverity.MINOR -> "Lumbar Muscle Spasm"
                InjurySeverity.MODERATE -> "Sacroiliac Joint Strain"
                InjurySeverity.SERIOUS -> "Herniated Lumbar Disc"
                InjurySeverity.SEASON_ENDING -> "Vertebral Stress Fracture"
            }
            BodyArea.SHOULDER -> when (severity) {
                InjurySeverity.KNOCK -> "Shoulder Bump"
                InjurySeverity.MINOR -> "AC Joint Sprain"
                InjurySeverity.MODERATE -> "Subluxated Shoulder"
                InjurySeverity.SERIOUS -> "Dislocated Shoulder with Labral Tear"
                InjurySeverity.SEASON_ENDING -> "Severe Rotator Cuff Rupture"
            }
        }
    }
}
