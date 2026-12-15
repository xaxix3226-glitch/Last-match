package com.example.domain.academy

import com.example.data.model.Club
import com.example.data.model.DevelopmentSnapshot
import com.example.data.model.Personality
import com.example.data.model.Player
import com.example.data.model.PlayerCareerStats
import com.example.data.model.PlayerInjury
import com.example.data.model.PlayerPhysicalProfile
import com.example.data.model.Position
import com.example.data.model.PositionCategory
import com.example.world.model.WorldDatabase
import java.util.UUID
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Domain model representing a young academy prospect awaiting evaluation, contract signing, or promotion.
 */
data class YouthProspect(
    val id: String,
    val player: Player,
    val estimatedPaMin225: Int,
    val estimatedPaMax225: Int,
    val scoutNotes: String,
    val isSigned: Boolean = false,
    val isRejected: Boolean = false,
    val intakeYear: Int = 2026,
    val scoutRatingStars: Float = 3.0f,
    val potentialLabel: String = "Good Potential"
) {
    val estimatedPotentialDisplay: String
        get() = "$estimatedPaMin225 – $estimatedPaMax225"

    val currentAbilityDisplay: String
        get() = "${player.ca225}"

    val age: Int get() = player.age
    val position: Position get() = player.position
    val name: String get() = player.name
}

/**
 * Summary of an annual youth intake recruitment event.
 */
data class AnnualIntakeReport(
    val seasonYear: Int,
    val clubId: String,
    val intakeDate: String,
    val prospects: List<YouthProspect>,
    val goldenGeneration: Boolean,
    val academyDirectorSummary: String
)

/**
 * Club Youth Academy infrastructure and recruitment reach profile.
 */
data class AcademyFacilitiesProfile(
    val academyLevel: Int = 2, // Category 1 (Elite) to Category 4
    val youthFacilities: Int = 14, // 1-20
    val youthCoaching: Int = 14,   // 1-20
    val recruitmentReach: Int = 14 // 1-20
)

object YouthAcademyEngine {

    private val FIRST_NAMES = listOf(
        "James", "Harry", "Oliver", "George", "Noah", "Arthur", "Leo", "Oscar", "Freddie", "Charlie",
        "Jack", "Lucas", "Mateo", "Liam", "Alex", "Marcus", "Ethan", "Mason", "Jude", "Declan",
        "Cole", "Bukayo", "Phil", "Kobbie", "Harvey", "Rico", "Lewis", "Callum", "Aaron", "Finley"
    )

    private val LAST_NAMES = listOf(
        "Smith", "Jones", "Williams", "Brown", "Taylor", "Davies", "Wilson", "Evans", "Thomas", "Johnson",
        "Roberts", "Walker", "Wright", "Robinson", "Thompson", "White", "Hughes", "Edwards", "Green", "Hall",
        "Palmer", "Bellingham", "Mainoo", "Saka", "Foden", "Alexander", "Sterling", "Rashford", "Rice", "Colwill"
    )

    /**
     * Generates a realistic annual youth intake for a club based on its academy quality,
     * facilities, coaching, and regional talent pool.
     * Incorporates controlled probability curves so elite wonderkids are rare gems,
     * while every club maintains a chance of unearthing star prospects.
     */
    fun generateAnnualIntake(
        club: Club,
        worldDatabase: WorldDatabase,
        seasonYear: Int,
        seed: Long? = null
    ): AnnualIntakeReport {
        val rng = if (seed != null) Random(seed + club.id.hashCode() + seasonYear) else Random(seasonYear * 10007L + club.id.hashCode())

        val worldClub = worldDatabase.clubs[club.id]
        val youthFacility = worldClub?.facilities?.youthAcademy ?: 14
        val coachingFacility = worldClub?.facilities?.trainingFacilities ?: 14
        val recruitmentReach = ((club.reputation / 5).coerceIn(1, 20) + youthFacility) / 2

        // Small clubs have 1.5% golden generation chance; top clubs have up to 7%
        val goldenGenChance = 0.015 + (youthFacility * 0.0025)
        val isGoldenGeneration = rng.nextDouble() < goldenGenChance

        val intakeCount = if (isGoldenGeneration) rng.nextInt(6, 9) else rng.nextInt(4, 7)
        val prospects = mutableListOf<YouthProspect>()

        val regionNationalities = worldDatabase.nationalities.values.toList().ifEmpty {
            listOf(
                com.example.world.model.Nationality(
                    id = "nat_eng",
                    demonym = "English",
                    countryId = "country_eng",
                    firstNames = listOf("Oliver", "George", "Harry", "Noah", "Jack", "Leo", "Arthur"),
                    surnames = listOf("Smith", "Jones", "Taylor", "Brown", "Williams", "Wilson", "Johnson")
                )
            )
        }

        for (i in 0 until intakeCount) {
            val prospect = generateSingleProspect(
                clubId = club.id,
                clubName = club.name,
                seasonYear = seasonYear,
                youthFacility = youthFacility,
                coachingFacility = coachingFacility,
                recruitmentReach = recruitmentReach,
                isGoldenGeneration = isGoldenGeneration,
                nationalities = regionNationalities,
                index = i,
                rng = rng
            )
            prospects.add(prospect)
        }

        val topProspect = prospects.maxByOrNull { it.estimatedPaMax225 }
        val summary = when {
            isGoldenGeneration -> "An extraordinary 'Golden Generation' intake with multiple high-ceiling generational prospects!"
            topProspect != null && topProspect.estimatedPaMax225 >= 185 -> "A standout prospect (${topProspect.name}) headlines a very promising youth intake group."
            else -> "A balanced intake of solid developmental prospects with honest work rates and room for steady development."
        }

        return AnnualIntakeReport(
            seasonYear = seasonYear,
            clubId = club.id,
            intakeDate = "$seasonYear-03-25",
            prospects = prospects,
            goldenGeneration = isGoldenGeneration,
            academyDirectorSummary = summary
        )
    }

    /**
     * Generates an individual youth prospect discovered through continuous scouting.
     */
    fun generateContinuousRecruitmentProspect(
        club: Club,
        worldDatabase: WorldDatabase,
        seasonYear: Int,
        seed: Long? = null
    ): YouthProspect {
        val rng = if (seed != null) Random(seed + club.id.hashCode() + System.currentTimeMillis()) else Random(System.currentTimeMillis())
        val worldClub = worldDatabase.clubs[club.id]
        val youthFacility = worldClub?.facilities?.youthAcademy ?: 14
        val coaching = worldClub?.facilities?.trainingFacilities ?: 14

        val regionNationalities = worldDatabase.nationalities.values.toList().ifEmpty {
            listOf(
                com.example.world.model.Nationality(
                    id = "nat_eng",
                    demonym = "English",
                    countryId = "country_eng",
                    firstNames = listOf("Oliver", "George", "Harry", "Noah", "Jack", "Leo", "Arthur"),
                    surnames = listOf("Smith", "Jones", "Taylor", "Brown", "Williams", "Wilson", "Johnson")
                )
            )
        }

        return generateSingleProspect(
            clubId = club.id,
            clubName = club.name,
            seasonYear = seasonYear,
            youthFacility = youthFacility,
            coachingFacility = coaching,
            recruitmentReach = 14,
            isGoldenGeneration = false,
            nationalities = regionNationalities,
            index = rng.nextInt(100, 999),
            rng = rng
        )
    }

    private fun generateSingleProspect(
        clubId: String,
        clubName: String,
        seasonYear: Int,
        youthFacility: Int,
        coachingFacility: Int,
        recruitmentReach: Int,
        isGoldenGeneration: Boolean,
        nationalities: List<com.example.world.model.Nationality>,
        index: Int,
        rng: Random
    ): YouthProspect {
        val age = rng.nextInt(12, 19) // 12 to 18 years old
        val birthYear = seasonYear - age
        val birthMonth = rng.nextInt(1, 13)
        val birthDay = rng.nextInt(1, 29)

        val position = Position.entries.random(rng)
        val firstName = FIRST_NAMES.random(rng)
        val lastName = LAST_NAMES.random(rng)
        val fullName = "$firstName $lastName"

        // Choose nationality: 75% local domestic, 25% international via recruitment reach
        val nationality = if (rng.nextDouble() < 0.75 || nationalities.size <= 1) {
            nationalities.firstOrNull { it.id == "nat_eng" }?.demonym ?: "English"
        } else {
            nationalities.random(rng).demonym
        }

        // Talent Tier Roll (0 to 100)
        // Higher youthFacility & coaching shifts the bell curve up, but gems can appear anywhere
        val facilityBonus = (youthFacility + coachingFacility + recruitmentReach) / 3f
        val facilityEdge = (facilityBonus / 20.0) * 5.0
        val roll = (rng.nextDouble(0.0, 100.0) + facilityEdge + (if (isGoldenGeneration) 8.0 else 0.0)).coerceIn(0.0, 100.0)

        // Potential Ability on 0-225 scale:
        // Tier 1 (Generational Wonderkid): 195 - 225 (Rare: ~3-6% chance)
        // Tier 2 (Top Flight Star): 170 - 194 (~15%)
        // Tier 3 (Solid Professional): 140 - 169 (~40%)
        // Tier 4 (Squad Depth / Lower League): 90 - 139 (~40%)
        val targetPa225 = when {
            roll >= 96.5 -> rng.nextInt(195, 226)
            roll >= 84.0 -> rng.nextInt(170, 195)
            roll >= 48.0 -> rng.nextInt(140, 170)
            else -> rng.nextInt(90, 140)
        }

        // Current Ability on 0-225 scale (depends on age and developmental headroom):
        // Younger players start lower with massive headroom
        val caHeadroom = when {
            age <= 14 -> rng.nextInt(75, 120)
            age <= 16 -> rng.nextInt(50, 90)
            else -> rng.nextInt(30, 65)
        }
        val targetCa225 = (targetPa225 - caHeadroom).coerceIn(40, (targetPa225 - 5).coerceAtLeast(40))

        // Convert to 1-99 scale for legacy Player internal fields
        val ca99 = (targetCa225 / 2.25f).roundToInt().coerceIn(20, 95)
        val pa99 = (targetPa225 / 2.25f).roundToInt().coerceIn(ca99, 99)

        // Attribute distribution (0-20 scale attributes internally stored as 1-100)
        // Attribute base around CA
        val attrBase = ca99.coerceIn(25, 95)
        val pace = (attrBase + rng.nextInt(-10, 12)).coerceIn(20, 99)
        val passing = (attrBase + rng.nextInt(-10, 12)).coerceIn(20, 99)
        val shooting = (attrBase + rng.nextInt(-10, 12)).coerceIn(20, 99)
        val defending = (attrBase + rng.nextInt(-10, 12)).coerceIn(20, 99)
        val stamina = (attrBase + rng.nextInt(-8, 14)).coerceIn(25, 99)
        val morale = rng.nextInt(65, 88)

        val uniqueId = "youth_${clubId.take(12)}_${seasonYear}_${index}_${UUID.randomUUID().toString().take(6)}"

        val personality = Personality.entries.random(rng)
        val physical = PlayerPhysicalProfile(
            heightCm = rng.nextInt(168, 195),
            weightKg = rng.nextInt(62, 88),
            preferredFoot = if (rng.nextDouble() < 0.72) "Right" else "Left"
        )

        val player = Player(
            id = uniqueId,
            name = fullName,
            age = age,
            position = position,
            pace = pace,
            passing = passing,
            shooting = shooting,
            defending = defending,
            stamina = stamina,
            morale = morale,
            nationality = nationality,
            currentAbility = ca99,
            potentialAbility = pa99,
            personality = personality,
            physical = physical,
            injury = PlayerInjury(),
            stats = PlayerCareerStats(),
            formRating = 6.8f,
            developmentHistory = listOf(
                DevelopmentSnapshot(
                    matchday = 1,
                    seasonYear = seasonYear,
                    currentAbility = ca99,
                    delta = 0,
                    reason = "Recruited through Youth Academy Intake"
                )
            ),
            birthYear = birthYear,
            birthMonth = birthMonth,
            birthDay = birthDay,
            isRetired = false,
            contractExpiryYear = seasonYear + 3,
            role = position.defaultRoleName()
        )

        // Calculate estimated Potential range (Requirement 4: exact PA is kept internal,
        // UI displays estimated potential range like 145-175, with scout error margins)
        val scoutFamiliarityMargin = rng.nextInt(12, 22)
        val estMin = (targetPa225 - scoutFamiliarityMargin + rng.nextInt(-4, 5)).coerceIn(targetCa225, 220)
        val estMax = (targetPa225 + scoutFamiliarityMargin + rng.nextInt(-4, 5)).coerceIn(estMin + 8, 225)

        val stars = (estMax / 45.0f).coerceIn(1.5f, 5.0f)
        val potLabel = when {
            estMax >= 195 -> "World-Class Ceiling"
            estMax >= 170 -> "Premier Division Star"
            estMax >= 145 -> "First-Team Quality"
            else -> "Squad Depth Prospect"
        }

        val notes = "Scout Report: Shows natural athleticism with ${physical.preferredFoot}-foot bias. $potLabel. Projected potential range: $estMin–$estMax (CA: $targetCa225/225)."

        return YouthProspect(
            id = uniqueId,
            player = player,
            estimatedPaMin225 = estMin,
            estimatedPaMax225 = estMax,
            scoutNotes = notes,
            intakeYear = seasonYear,
            scoutRatingStars = ((stars * 2).roundToInt() / 2.0f),
            potentialLabel = potLabel
        )
    }

    private fun Position.defaultRoleName(): String {
        return when (this) {
            Position.GK -> "Goalkeeper"
            Position.CB -> "Centre-Back"
            Position.LB, Position.RB -> "Full-Back"
            Position.DM -> "Ball-Winning Midfielder"
            Position.CM, Position.AM -> "Playmaker"
            Position.LW, Position.RW -> "Winger"
            Position.ST -> "Advanced Forward"
        }
    }
}
