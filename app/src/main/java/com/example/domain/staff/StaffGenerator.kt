package com.example.domain.staff

import com.example.data.model.Personality
import java.util.Random
import java.util.UUID

/**
 * Generator for realistic football backroom staff entities with position-specific 0–20 attributes.
 */
object StaffGenerator {

    private val FIRST_NAMES = listOf(
        "Michael", "James", "David", "Carlos", "Antonio", "Marco", "Julian", "Thomas",
        "Oliver", "Laurent", "Didier", "Roberto", "Frank", "Graham", "Steven", "Neil",
        "Paul", "Simon", "Richard", "Ian", "Brian", "Gary", "Nigel", "Stuart", "Keith",
        "Alejandro", "Mateo", "Claudio", "Javier", "Gianluigi", "Massimo", "Enzo", "Fabio"
    )

    private val SURNAMES = listOf(
        "Edwards", "Taylor", "Collins", "Vance", "Mercer", "Harrison", "Fletcher", "Barrett",
        "Gallagher", "Morrison", "Preston", "Bennett", "Armstrong", "Carrington", "Harding",
        "Moreno", "Navarro", "Sartori", "De Luca", "Bianchi", "Schumacher", "Weber", "Dubois",
        "Lemaire", "Van Dijk", "Janssen", "Nielsen", "Larsson", "Kovacic", "Petrovic"
    )

    private val NATIONALITIES = listOf(
        "English", "Scottish", "Welsh", "Irish", "Spanish", "Italian", "German",
        "French", "Dutch", "Portuguese", "Belgian", "Danish", "Swedish", "Argentine"
    )

    /**
     * Generates an individual staff member with position-specific attributes.
     */
    fun generateStaffMember(
        position: StaffPosition,
        clubReputation: Int = 75,
        targetAge: Int? = null,
        seed: Long? = null,
        clubId: String? = null,
        targetReputation: Int? = null
    ): StaffMember {
        val effectiveRep = targetReputation ?: clubReputation
        val rng = if (seed != null) Random(seed) else Random()

        val firstName = FIRST_NAMES[rng.nextInt(FIRST_NAMES.size)]
        val surname = SURNAMES[rng.nextInt(SURNAMES.size)]
        val nationality = NATIONALITIES[rng.nextInt(NATIONALITIES.size)]

        val age = targetAge ?: (rng.nextInt(35) + 32) // 32 to 66 years old
        val personality = Personality.entries[rng.nextInt(Personality.entries.size)]

        // Staff ability baseline scaled by club reputation (50 to 95)
        // High rep clubs hire 14-18 rated staff, lower rep clubs hire 8-12 rated staff
        val repFactor = (effectiveRep.coerceIn(40, 95) / 100f)
        val baseAttr = (repFactor * 16f + (rng.nextFloat() * 4f - 2f)).toInt().coerceIn(4, 18)

        // Generate position-specific attributes map (strictly matching position.attributeNames)
        val attributes = mutableMapOf<String, Int>()
        position.attributeNames.forEach { attrName ->
            // Natural variance (-3 to +3) around base attribute
            val variance = rng.nextInt(7) - 3
            val finalVal = (baseAttr + variance).coerceIn(1, 20)
            attributes[attrName] = finalVal
        }

        val avgAttr = attributes.values.average().toFloat()
        val currentAbility = ((avgAttr / 20f) * 200f).toInt().coerceIn(40, 200)
        val headroom = if (age < 45) rng.nextInt(25) + 5 else 0
        val potentialAbility = (currentAbility + headroom).coerceIn(currentAbility, 200)

        // Salary scales with position importance and ability
        val positionWageMultiplier = when (position) {
            StaffPosition.ASSISTANT_MANAGER -> 1.5f
            StaffPosition.TECHNICAL_DIRECTOR -> 1.6f
            StaffPosition.HEAD_OF_MEDICAL -> 1.25f
            StaffPosition.HEAD_OF_YOUTH_DEVELOPMENT -> 1.25f
            StaffPosition.CHIEF_SCOUT -> 1.20f
            StaffPosition.FIRST_TEAM_COACH -> 1.10f
            else -> 0.90f
        }

        val baseSalary = (currentAbility * currentAbility * 0.40f * positionWageMultiplier).toLong()
        val weeklySalary = ((baseSalary / 250L) * 250L).coerceIn(1_250L, 35_000L)

        val contractYears = rng.nextInt(3) + 2 // 2 to 4 year deal
        val contractExpiryYear = 2026 + contractYears

        val pastClubs = listOf("Academy FC", "Athletic United", "City Rovers", "Metropolitan FC", "Sporting")
        val history = listOf(
            StaffEmploymentRecord(
                clubName = pastClubs[rng.nextInt(pastClubs.size)],
                positionTitle = position.title,
                startYear = 2026 - rng.nextInt(8) - 2,
                endYear = 2026,
                achievements = "Staff progression & player development oversight"
            )
        )

        return StaffMember(
            id = "stf_${UUID.randomUUID().toString().take(8)}",
            name = "$firstName $surname",
            age = age,
            nationality = nationality,
            position = position,
            attributes = attributes,
            personality = personality,
            reputation = ((avgAttr / 20f) * 100f).toInt().coerceIn(20, 95),
            weeklySalary = weeklySalary,
            contractExpiryYear = contractExpiryYear,
            currentAbility = currentAbility,
            potentialAbility = potentialAbility,
            relationshipWithManager = rng.nextInt(20) + 65,
            employmentHistory = history
        )
    }

    /**
     * Generates a balanced, complete default backroom staff setup for a club.
     */
    fun generateClubStaff(
        clubId: String,
        clubReputation: Int = 75,
        seed: Long? = null,
        reputation: Int? = null
    ): List<StaffMember> {
        val effectiveRep = reputation ?: clubReputation
        val baseSeed = seed ?: clubId.hashCode().toLong()
        val staffList = mutableListOf<StaffMember>()

        // 1 Assistant Manager
        staffList.add(generateStaffMember(StaffPosition.ASSISTANT_MANAGER, effectiveRep, seed = baseSeed + 1))
        // 2 First Team Coaches
        staffList.add(generateStaffMember(StaffPosition.FIRST_TEAM_COACH, effectiveRep, seed = baseSeed + 2))
        staffList.add(generateStaffMember(StaffPosition.FIRST_TEAM_COACH, effectiveRep, seed = baseSeed + 3))

        // Medical & Sports Science
        staffList.add(generateStaffMember(StaffPosition.HEAD_OF_MEDICAL, effectiveRep, seed = baseSeed + 4))
        staffList.add(generateStaffMember(StaffPosition.PHYSIOTHERAPIST, effectiveRep, seed = baseSeed + 5))
        staffList.add(generateStaffMember(StaffPosition.SPORTS_SCIENTIST, effectiveRep, seed = baseSeed + 6))
        staffList.add(generateStaffMember(StaffPosition.FITNESS_COACH, effectiveRep, seed = baseSeed + 7))

        // Tactical & Technical
        staffList.add(generateStaffMember(StaffPosition.GOALKEEPING_COACH, effectiveRep, seed = baseSeed + 8))
        staffList.add(generateStaffMember(StaffPosition.SET_PIECE_COACH, effectiveRep, seed = baseSeed + 9))
        staffList.add(generateStaffMember(StaffPosition.TECHNICAL_DIRECTOR, effectiveRep, seed = baseSeed + 10))

        // Recruitment
        staffList.add(generateStaffMember(StaffPosition.CHIEF_SCOUT, effectiveRep, seed = baseSeed + 11))
        staffList.add(generateStaffMember(StaffPosition.FIRST_TEAM_SCOUT, effectiveRep, seed = baseSeed + 12))
        staffList.add(generateStaffMember(StaffPosition.YOUTH_SCOUT, effectiveRep, seed = baseSeed + 13))

        // Youth
        staffList.add(generateStaffMember(StaffPosition.HEAD_OF_YOUTH_DEVELOPMENT, effectiveRep, seed = baseSeed + 14))
        staffList.add(generateStaffMember(StaffPosition.YOUTH_COACH, effectiveRep, seed = baseSeed + 15))

        return staffList
    }

    /**
     * Generates a pool of unattached staff candidates available on the market for recruitment.
     */
    fun generateCandidatePool(
        seed: Long? = null,
        countPerPosition: Int = 2
    ): List<StaffMember> {
        val rngSeed = seed ?: 998877L
        val candidates = mutableListOf<StaffMember>()
        var offset = 100L

        StaffPosition.entries.forEach { pos ->
            repeat(countPerPosition) {
                val rep = (offset % 40).toInt() + 50 // rep 50 to 90
                val cand = generateStaffMember(pos, clubReputation = rep, seed = rngSeed + offset)
                candidates.add(cand)
                offset++
            }
        }
        return candidates
    }

    fun generateCandidatePool(count: Int): List<StaffMember> {
        val countPerPos = (count / 14).coerceAtLeast(1)
        return generateCandidatePool(countPerPosition = countPerPos)
    }
}
