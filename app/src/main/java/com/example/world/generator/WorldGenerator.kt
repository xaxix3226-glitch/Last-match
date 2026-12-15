package com.example.world.generator

import com.example.data.model.Player
import com.example.data.model.Position
import com.example.data.model.PositionCategory
import com.example.world.data.EnglandPyramidConfig
import com.example.world.data.NationalityData
import com.example.world.model.ClubFacilities
import com.example.world.model.ClubFinances
import com.example.world.model.Competition
import com.example.world.model.Country
import com.example.world.model.Manager
import com.example.world.model.Nationality
import com.example.world.model.WorldClub
import com.example.world.model.WorldDatabase
import com.example.world.model.WorldPlayer
import java.util.Random
import kotlin.math.roundToInt

class WorldGenerator(private val seed: Long = 2026L) {

    private val rng = Random(seed)

    /**
     * Generates a complete, deterministic football world with England pyramid,
     * 100 nationalities, clubs with finances/facilities, managers, and balanced squads of players aged 12-40.
     */
    fun generateWorld(
        tier1ClubCount: Int = 20,
        tier2ClubCount: Int = 24,
        tier3ClubCount: Int = 24
    ): WorldDatabase {
        val countries = mutableMapOf<String, Country>()
        countries[EnglandPyramidConfig.ENGLAND_COUNTRY.id] = EnglandPyramidConfig.ENGLAND_COUNTRY

        // Map of all 100 nationalities
        val nationalities = NationalityData.ALL_100_NATIONALITIES.associateBy { it.id }.toMutableMap()

        // Also add countries corresponding to nationalities for foreign players
        nationalities.values.forEach { nat ->
            if (!countries.containsKey(nat.countryId)) {
                countries[nat.countryId] = Country(
                    id = nat.countryId,
                    name = nat.demonym,
                    code = nat.countryId,
                    continent = "International",
                    reputation = 65
                )
            }
        }

        val competitionsList = EnglandPyramidConfig.createCompetitions(
            tier1ClubCount = tier1ClubCount,
            tier2ClubCount = tier2ClubCount,
            tier3ClubCount = tier3ClubCount
        )
        val competitions = competitionsList.associateBy { it.id }

        val clubs = mutableMapOf<String, WorldClub>()
        val managers = mutableMapOf<String, Manager>()
        val players = mutableMapOf<String, WorldPlayer>()

        var globalPlayerCounter = 1
        var globalManagerCounter = 1

        // English nationality reference
        val englishNat = nationalities["nat_eng"] ?: nationalities.values.first()
        val allNationalitiesList = nationalities.values.toList()

        // Formations pool for managers
        val formationsPool = listOf("4-4-2", "4-3-3", "3-5-2", "4-2-3-1", "5-3-2")
        val mentalitiesPool = listOf("Balanced", "Attacking", "Defensive")

        // Generator helper for each tier
        fun generateTierClubs(
            comp: Competition,
            blueprints: List<EnglandPyramidConfig.ClubBlueprint>,
            baseMeanAbility: Double,
            baseStdDev: Double,
            repRange: IntRange,
            balanceRange: LongRange,
            transferBudgetRange: LongRange,
            wageBudgetRange: LongRange,
            facilitiesRange: IntRange
        ) {
            val count = comp.clubCount
            for (i in 0 until count) {
                val blueprint = blueprints.getOrNull(i) ?: EnglandPyramidConfig.ClubBlueprint(
                    id = "c_${comp.id}_$i",
                    name = "Club ${comp.shortName} $i",
                    shortName = "${comp.shortName}$i",
                    stadiumName = "Stadium ${comp.shortName} $i",
                    stadiumCapacity = 15000,
                    primaryColor = 0xFF1E3A8A,
                    secondaryColor = 0xFF93C5FD
                )

                val clubReputation = repRange.first + rng.nextInt(repRange.last - repRange.first + 1)

                // Finances & Facilities
                val balance = balanceRange.first + (rng.nextDouble() * (balanceRange.last - balanceRange.first)).toLong()
                val transferBudget = transferBudgetRange.first + (rng.nextDouble() * (transferBudgetRange.last - transferBudgetRange.first)).toLong()
                val weeklyWageBudget = wageBudgetRange.first + (rng.nextDouble() * (wageBudgetRange.last - wageBudgetRange.first)).toLong()

                val trainingFac = facilitiesRange.first + rng.nextInt(facilitiesRange.last - facilitiesRange.first + 1)
                val youthFac = facilitiesRange.first + rng.nextInt(facilitiesRange.last - facilitiesRange.first + 1)

                val managerId = "mgr_${globalManagerCounter++}"
                // Generate manager
                val mgrNat = if (rng.nextFloat() < 0.70f) englishNat else allNationalitiesList[rng.nextInt(allNationalitiesList.size)]
                val mgrFName = mgrNat.firstNames[rng.nextInt(mgrNat.firstNames.size)]
                val mgrLName = mgrNat.surnames[rng.nextInt(mgrNat.surnames.size)]
                val manager = Manager(
                    id = managerId,
                    name = "$mgrFName $mgrLName",
                    age = 35 + rng.nextInt(36), // 35 to 70
                    nationalityId = mgrNat.id,
                    clubId = blueprint.id,
                    reputation = clubReputation - 5 + rng.nextInt(10),
                    preferredFormation = formationsPool[rng.nextInt(formationsPool.size)],
                    preferredMentality = mentalitiesPool[rng.nextInt(mentalitiesPool.size)]
                )
                managers[manager.id] = manager

                // Generate Balanced Squad of 24 players:
                // 3 GK, 8 DEF (2 LB, 4 CB, 2 RB), 7 MID (2 DM, 3 CM, 2 AM), 6 FWD (2 LW, 2 RW, 2 ST)
                val squadPositions = listOf(
                    Position.GK, Position.GK, Position.GK,
                    Position.LB, Position.LB,
                    Position.CB, Position.CB, Position.CB, Position.CB,
                    Position.RB, Position.RB,
                    Position.DM, Position.DM,
                    Position.CM, Position.CM, Position.CM,
                    Position.AM, Position.AM,
                    Position.LW, Position.LW,
                    Position.RW, Position.RW,
                    Position.ST, Position.ST
                )

                val clubPlayerIds = mutableListOf<String>()
                var totalWeeklyWages = 0L

                squadPositions.forEachIndexed { pIndex, pos ->
                    val playerId = "ply_${comp.shortName.lowercase()}_${blueprint.shortName.lowercase()}_${globalPlayerCounter++}"

                    // Nationality: ~70% English for domestic core, 30% international across the 100 nationalities
                    val playerNat = if (rng.nextFloat() < 0.70f) {
                        englishNat
                    } else {
                        allNationalitiesList[rng.nextInt(allNationalitiesList.size)]
                    }

                    val firstName = playerNat.firstNames[rng.nextInt(playerNat.firstNames.size)]
                    val surname = playerNat.surnames[rng.nextInt(playerNat.surnames.size)]

                    // Age distribution: 12-40
                    // - 2 youth academy prospects per squad (aged 12-17)
                    // - 19 established professionals (aged 18-31)
                    // - 3 experienced veterans (aged 32-40)
                    val age = when {
                        pIndex in 0..1 -> 15 + rng.nextInt(3) // 15 to 17 (Youth prospect)
                        pIndex in 2..4 -> 32 + rng.nextInt(9) // 32 to 40 (Veteran)
                        else -> 18 + rng.nextInt(14)         // 18 to 31 (Senior / Prime)
                    }

                    // Gaussian ability distribution centered on division baseline
                    // Higher divisions contain stronger squads
                    val abilitySample = baseMeanAbility + (rng.nextGaussian() * baseStdDev)
                    val ageModifier = when {
                        age < 18 -> -12.0 // Young prodigy still developing
                        age in 24..29 -> +3.0 // Peak physical & technical years
                        age > 33 -> -4.0 // Physical decline
                        else -> 0.0
                    }

                    val targetOverall = (abilitySample + ageModifier).roundToInt().coerceIn(40, 95)

                    // Attribute variations around target overall
                    val pace = (targetOverall + (rng.nextGaussian() * 6).roundToInt() + if (pos == Position.LW || pos == Position.RW || pos == Position.ST) 5 else 0).coerceIn(30, 98)
                    val passing = (targetOverall + (rng.nextGaussian() * 6).roundToInt() + if (pos == Position.CM || pos == Position.AM) 6 else 0).coerceIn(30, 98)
                    val shooting = (targetOverall + (rng.nextGaussian() * 6).roundToInt() + if (pos == Position.ST || pos == Position.AM) 8 else -10).coerceIn(25, 98)
                    val defending = (targetOverall + (rng.nextGaussian() * 6).roundToInt() + if (pos == Position.CB || pos == Position.LB || pos == Position.RB || pos == Position.GK) 8 else -12).coerceIn(25, 98)
                    val stamina = (70 + (rng.nextGaussian() * 10).roundToInt() - if (age > 33) 8 else 0).coerceIn(45, 99)
                    val morale = (75 + rng.nextInt(20)).coerceIn(50, 99)

                    // Potential is higher for young prospects
                    val potential = when {
                        age < 18 -> (targetOverall + 15 + rng.nextInt(15)).coerceIn(65, 99)
                        age < 23 -> (targetOverall + 5 + rng.nextInt(10)).coerceIn(50, 99)
                        else -> (targetOverall + rng.nextInt(3)).coerceIn(targetOverall, 99)
                    }

                    val personality = com.example.data.model.Personality.entries[rng.nextInt(com.example.data.model.Personality.entries.size)]
                    val height = when (pos.category) {
                        PositionCategory.GOALKEEPER -> 188 + rng.nextInt(10)
                        PositionCategory.DEFENDER -> 181 + rng.nextInt(12)
                        PositionCategory.MIDFIELDER -> 174 + rng.nextInt(14)
                        PositionCategory.FORWARD -> 176 + rng.nextInt(16)
                    }
                    val weight = (height - 105 + rng.nextInt(12)).coerceIn(65, 96)
                    val preferredFoot = when (rng.nextInt(10)) {
                        0, 1 -> "Left"
                        2 -> "Both"
                        else -> "Right"
                    }

                    // Historical Awards for elite top division players
                    val playerAwards = mutableListOf<com.example.data.model.PlayerAward>()
                    if (comp.tier == 1 && targetOverall >= 85 && age >= 25) {
                        if (pos == Position.ST && rng.nextFloat() < 0.35f) {
                            playerAwards.add(com.example.data.model.PlayerAward("awd_${playerId}_1", "Golden Boot", 2024, comp.name, "Top goalscorer with 26 league goals"))
                        }
                        if (pos == Position.GK && rng.nextFloat() < 0.40f) {
                            playerAwards.add(com.example.data.model.PlayerAward("awd_${playerId}_2", "Goalkeeper of the Season", 2024, comp.name, "Conceded fewest goals and led league in clean sheets"))
                        }
                        if (rng.nextFloat() < 0.20f) {
                            playerAwards.add(com.example.data.model.PlayerAward("awd_${playerId}_3", "Player of the Season", 2023, comp.name, "Selected as competition MVP"))
                        }
                        if (targetOverall >= 90 && rng.nextFloat() < 0.25f) {
                            playerAwards.add(com.example.data.model.PlayerAward("awd_${playerId}_4", "Ballon d'Or", 2024, "World Football Awards", "Voted best player in world football"))
                        }
                    }

                    val appearances = (age - 17).coerceAtLeast(0) * (18 + rng.nextInt(15))
                    val cleanSheets = if (pos == Position.GK) (appearances * (0.28f + (targetOverall / 300f))).roundToInt() else 0
                    val goals = if (pos.category == PositionCategory.FORWARD) (appearances * (0.30f + (targetOverall / 350f))).roundToInt() else if (pos == Position.AM) (appearances * 0.18f).roundToInt() else 0
                    val assists = if (pos.category == PositionCategory.MIDFIELDER) (appearances * 0.22f).roundToInt() else 0

                    val devHistory = mutableListOf<com.example.data.model.DevelopmentSnapshot>()
                    if (age >= 18) {
                        devHistory.add(com.example.data.model.DevelopmentSnapshot(1, 2024, (targetOverall - 3).coerceAtLeast(40), 2, "Youth development & academy promotion"))
                        if (age >= 22) {
                            devHistory.add(com.example.data.model.DevelopmentSnapshot(1, 2025, targetOverall, 1, "First-team match consistency"))
                        }
                    }

                    val player = WorldPlayer(
                        id = playerId,
                        name = "$firstName $surname",
                        age = age,
                        nationalityId = playerNat.id,
                        clubId = blueprint.id,
                        position = pos,
                        pace = pace,
                        passing = passing,
                        shooting = shooting,
                        defending = defending,
                        stamina = stamina,
                        morale = morale,
                        potential = potential,
                        currentAbility = targetOverall,
                        personality = personality,
                        physical = com.example.data.model.PlayerPhysicalProfile(height, weight, preferredFoot),
                        stats = com.example.data.model.PlayerCareerStats(
                            appearances = appearances,
                            goals = goals,
                            assists = assists,
                            cleanSheets = cleanSheets,
                            averageRating = (6.8f + (targetOverall / 100f) * 0.9f).coerceIn(6.2f, 8.2f)
                        ),
                        developmentHistory = devHistory,
                        awards = playerAwards
                    )

                    players[player.id] = player
                    clubPlayerIds.add(player.id)

                    val wageForPlayer = (player.overall * player.overall * (if (comp.tier == 1) 3.5 else if (comp.tier == 2) 0.8 else 0.25)).toLong()
                    totalWeeklyWages += wageForPlayer
                }

                val club = WorldClub(
                    id = blueprint.id,
                    name = blueprint.name,
                    shortName = blueprint.shortName,
                    countryId = "ENG",
                    competitionId = comp.id,
                    reputation = clubReputation,
                    primaryColor = blueprint.primaryColor,
                    secondaryColor = blueprint.secondaryColor,
                    managerId = managerId,
                    finances = ClubFinances(
                        balance = balance,
                        transferBudget = transferBudget,
                        weeklyWageBudget = weeklyWageBudget,
                        weeklyWageSpend = totalWeeklyWages
                    ),
                    facilities = ClubFacilities(
                        trainingFacilities = trainingFac,
                        youthAcademy = youthFac,
                        stadiumCapacity = blueprint.stadiumCapacity,
                        stadiumName = blueprint.stadiumName
                    ),
                    playerIds = clubPlayerIds,
                    officialName = blueprint.name,
                    abbreviation = blueprint.abbreviation,
                    badgeAssetRef = blueprint.badgeAssetRef
                )
                clubs[club.id] = club
            }
        }

        // Generate Tier 1: Premier Championship (20 clubs)
        val tier1 = competitions[EnglandPyramidConfig.TIER_1_ID]!!
        generateTierClubs(
            comp = tier1,
            blueprints = EnglandPyramidConfig.TIER_1_TEMPLATES,
            baseMeanAbility = 75.0,
            baseStdDev = 5.5,
            repRange = 75..94,
            balanceRange = 25_000_000L..160_000_000L,
            transferBudgetRange = 15_000_000L..90_000_000L,
            wageBudgetRange = 600_000L..2_500_000L,
            facilitiesRange = 14..20
        )

        // Generate Tier 2: Championship Division (24 clubs)
        val tier2 = competitions[EnglandPyramidConfig.TIER_2_ID]!!
        generateTierClubs(
            comp = tier2,
            blueprints = EnglandPyramidConfig.TIER_2_TEMPLATES,
            baseMeanAbility = 66.0,
            baseStdDev = 4.8,
            repRange = 55..74,
            balanceRange = 6_000_000L..30_000_000L,
            transferBudgetRange = 2_500_000L..12_000_000L,
            wageBudgetRange = 180_000L..550_000L,
            facilitiesRange = 10..16
        )

        // Generate Tier 3: League One (24 clubs)
        val tier3 = competitions[EnglandPyramidConfig.TIER_3_ID]!!
        generateTierClubs(
            comp = tier3,
            blueprints = EnglandPyramidConfig.TIER_3_TEMPLATES,
            baseMeanAbility = 58.0,
            baseStdDev = 4.5,
            repRange = 40..54,
            balanceRange = 900_000L..4_500_000L,
            transferBudgetRange = 300_000L..1_800_000L,
            wageBudgetRange = 45_000L..130_000L,
            facilitiesRange = 6..12
        )

        return WorldDatabase(
            version = 1,
            seed = seed,
            countries = countries,
            nationalities = nationalities,
            competitions = competitions,
            clubs = clubs,
            managers = managers,
            players = players
        )
    }
}
