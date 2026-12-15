package com.example.domain.scouting

import com.example.data.model.Club
import com.example.data.model.Formation
import com.example.data.model.GameState
import com.example.data.model.Player
import com.example.data.model.PositionCategory
import com.example.world.model.WorldDatabase
import com.example.world.model.WorldPlayer
import java.util.UUID
import kotlin.random.Random

data class RegionalScoutProcessingResult(
    val updatedMissions: List<ScoutAssignment>,
    val newlyCompletedMissions: List<ScoutAssignment>,
    val newScoutReports: Map<String, ScoutingReport>,
    val updatedWorldDatabase: WorldDatabase,
    val summaryNotification: String? = null
)

object RegionalScoutingEngine {

    fun dispatchScoutMission(
        scoutName: String,
        regionId: String,
        focusCategory: PositionCategory?,
        durationWeeks: Int,
        currentMatchday: Int,
        currentDate: String
    ): ScoutAssignment {
        val region = RegionalScoutingData.getRegionById(regionId)
        val missionId = "scout_mission_${UUID.randomUUID().toString().take(8)}"

        return ScoutAssignment(
            id = missionId,
            scoutName = scoutName,
            regionId = region.id,
            regionName = region.name,
            focusCategory = focusCategory,
            durationWeeks = durationWeeks,
            startMatchday = currentMatchday,
            completedMatchday = currentMatchday + durationWeeks,
            startDate = currentDate,
            isCompleted = false
        )
    }

    /**
     * Advances ongoing scouting missions on matchday progression.
     * Completes missions that have reached their target matchday,
     * discovering talented players from the target region and generating detailed scouting reports.
     */
    fun processMatchdayScoutMissions(
        missions: List<ScoutAssignment>,
        currentMatchday: Int,
        currentDate: String,
        userClub: Club,
        worldDatabase: WorldDatabase,
        existingScoutReports: Map<String, ScoutingReport>,
        seed: Long? = null
    ): RegionalScoutProcessingResult {
        val updatedMissions = mutableListOf<ScoutAssignment>()
        val newlyCompleted = mutableListOf<ScoutAssignment>()
        val updatedReports = existingScoutReports.toMutableMap()
        val updatedWorldPlayers = worldDatabase.players.toMutableMap()

        val rng = if (seed != null) Random(seed + currentMatchday) else Random(currentMatchday * 31L + 997L)

        for (mission in missions) {
            if (mission.isCompleted) {
                updatedMissions.add(mission)
                continue
            }

            if (currentMatchday >= mission.completedMatchday) {
                // Complete the mission! Discover 3-5 players from the region
                val region = RegionalScoutingData.getRegionById(mission.regionId)
                val matchingNationalities = region.associatedNationalities.toSet()

                // 1. Search world database for regional candidates not already in user club
                val userPlayerIds = userClub.squad.map { it.id }.toSet()
                val candidateWorldPlayers = worldDatabase.players.values.filter { wp ->
                    val demonym = worldDatabase.nationalities[wp.nationalityId]?.demonym ?: "English"
                    demonym in matchingNationalities &&
                            !userPlayerIds.contains(wp.id) &&
                            (mission.focusCategory == null || wp.position.category == mission.focusCategory)
                }

                val discoveredPlayers = mutableListOf<Player>()

                if (candidateWorldPlayers.isNotEmpty()) {
                    // Pick top potential or ability candidates
                    val pickedWps = candidateWorldPlayers
                        .sortedByDescending { it.pa + (if (it.age <= 22) 10 else 0) }
                        .take(12)
                        .shuffled(rng)
                        .take(rng.nextInt(2, 5))

                    for (wp in pickedWps) {
                        val demonym = worldDatabase.nationalities[wp.nationalityId]?.demonym ?: "English"
                        discoveredPlayers.add(wp.toPlayer(demonym))
                    }
                }

                // If not enough players exist in world database for the region, generate discovered regional prospects
                while (discoveredPlayers.size < 3) {
                    val nat = region.associatedNationalities.random(rng)
                    val generated = generateDiscoveredRegionalTalent(
                        region = region,
                        nationality = nat,
                        focusCategory = mission.focusCategory,
                        currentYear = 2026,
                        rng = rng
                    )
                    discoveredPlayers.add(generated)

                    // Add to world database so they can be signed or scouted globally
                    val natId = worldDatabase.nationalities.entries.firstOrNull { it.value.demonym == nat }?.key ?: "nat_eng"
                    val wp = WorldPlayer(
                        id = generated.id,
                        name = generated.name,
                        age = generated.age,
                        nationalityId = natId,
                        clubId = "", // Free agent or foreign prospect
                        position = generated.position,
                        pace = generated.pace,
                        passing = generated.passing,
                        shooting = generated.shooting,
                        defending = generated.defending,
                        stamina = generated.stamina,
                        morale = generated.morale,
                        currentAbility = generated.ca,
                        potential = generated.pa,
                        personality = generated.personality,
                        weeklyWage = generated.weeklyWage
                    )
                    updatedWorldPlayers[wp.id] = wp
                }

                // Generate in-depth scouting reports for all discovered players
                val discoveredIds = mutableListOf<String>()
                for (p in discoveredPlayers) {
                    discoveredIds.add(p.id)
                    val report = ScoutingEngine.generateScoutingReport(
                        player = p,
                        userFormation = userClub.formation,
                        currentCalendarDate = currentDate,
                        isOwnPlayer = false
                    )
                    updatedReports[p.id] = report
                }

                val summary = "Scout ${mission.scoutName} has returned from ${region.name} with reports on ${discoveredIds.size} promising targets."

                val completedMission = mission.copy(
                    isCompleted = true,
                    discoveredPlayerIds = discoveredIds,
                    summaryReport = summary
                )

                updatedMissions.add(completedMission)
                newlyCompleted.add(completedMission)
            } else {
                updatedMissions.add(mission)
            }
        }

        val updatedWorldDb = worldDatabase.copy(players = updatedWorldPlayers)
        val notification = if (newlyCompleted.isNotEmpty()) {
            "Scouting mission completed in ${newlyCompleted.first().regionName}! ${newlyCompleted.sumOf { it.discoveredPlayerIds.size }} new players discovered."
        } else null

        return RegionalScoutProcessingResult(
            updatedMissions = updatedMissions,
            newlyCompletedMissions = newlyCompleted,
            newScoutReports = updatedReports,
            updatedWorldDatabase = updatedWorldDb,
            summaryNotification = notification
        )
    }

    /**
     * Spends virtual currency to immediately scout a worldwide region and reveal hidden talent in the transfer market.
     * Generates in-depth scouting reports, unmasks fog-of-war on potential abilities, and uncovers high-potential wonderkids.
     */
    fun scoutRegionAndRevealTalent(
        regionId: String,
        tier: ScoutingPackageTier,
        focusCategory: PositionCategory?,
        userClub: Club,
        worldDatabase: WorldDatabase,
        existingScoutReports: Map<String, ScoutingReport>,
        currentMatchday: Int,
        currentDate: String,
        seed: Long? = null
    ): RegionalScoutInstantRevealResult {
        val region = RegionalScoutingData.getRegionById(regionId)
        val cost = (region.instantCost * tier.costMultiplier).toLong()
        val rng = if (seed != null) Random(seed + currentMatchday) else Random(System.currentTimeMillis() + currentMatchday * 31L)

        val updatedWorldPlayers = worldDatabase.players.toMutableMap()
        val updatedReports = existingScoutReports.toMutableMap()
        val matchingNationalities = region.associatedNationalities.toSet()

        val userPlayerIds = userClub.squad.map { it.id }.toSet()
        val candidateWorldPlayers = worldDatabase.players.values.filter { wp ->
            val demonym = worldDatabase.nationalities[wp.nationalityId]?.demonym ?: "English"
            demonym in matchingNationalities &&
                    !userPlayerIds.contains(wp.id) &&
                    (focusCategory == null || wp.position.category == focusCategory)
        }

        val discoveredPlayers = mutableListOf<Player>()

        // 1. Reveal top existing talents from world database for this region
        if (candidateWorldPlayers.isNotEmpty()) {
            val sorted = candidateWorldPlayers.sortedByDescending {
                it.pa + (if (it.age <= 21) 15 else 0)
            }
            val countToPick = rng.nextInt(tier.guaranteedCountMin, tier.guaranteedCountMax + 1)
                .coerceAtMost(sorted.size)
            val picked = sorted.take(15).shuffled(rng).take(countToPick)
            for (wp in picked) {
                val demonym = worldDatabase.nationalities[wp.nationalityId]?.demonym ?: "English"
                discoveredPlayers.add(wp.toPlayer(demonym))
            }
        }

        // 2. Discover/generate hidden regional gems and wonderkids
        val targetCount = rng.nextInt(tier.guaranteedCountMin, tier.guaranteedCountMax + 1)
        while (discoveredPlayers.size < targetCount) {
            val isWonderkid = rng.nextDouble() < tier.wonderkidChance
            val nat = region.associatedNationalities.random(rng)
            val generated = generateDiscoveredRegionalTalent(
                region = region,
                nationality = nat,
                focusCategory = focusCategory,
                currentYear = 2026,
                rng = rng,
                isWonderkid = isWonderkid
            )
            discoveredPlayers.add(generated)

            val natId = worldDatabase.nationalities.entries.firstOrNull { it.value.demonym == nat }?.key ?: "nat_eng"
            val wp = WorldPlayer(
                id = generated.id,
                name = generated.name,
                age = generated.age,
                nationalityId = natId,
                clubId = "", // Free agent or independent prospect
                position = generated.position,
                pace = generated.pace,
                passing = generated.passing,
                shooting = generated.shooting,
                defending = generated.defending,
                stamina = generated.stamina,
                morale = generated.morale,
                currentAbility = generated.ca,
                potential = generated.pa,
                personality = generated.personality,
                weeklyWage = generated.weeklyWage
            )
            updatedWorldPlayers[wp.id] = wp
        }

        // 3. Generate detailed scouting reports for all discovered players (lifts Fog-of-War)
        val discoveredIds = mutableListOf<String>()
        for (p in discoveredPlayers) {
            discoveredIds.add(p.id)
            val report = ScoutingEngine.generateScoutingReport(
                player = p,
                userFormation = userClub.formation,
                currentCalendarDate = currentDate,
                isOwnPlayer = false
            )
            updatedReports[p.id] = report
        }

        val updatedWorldDb = worldDatabase.copy(players = updatedWorldPlayers)
        val headline = "Scouting mission to ${region.name} (${tier.title}) completed! Revealed ${discoveredPlayers.size} hidden talents."

        return RegionalScoutInstantRevealResult(
            region = region,
            tier = tier,
            currencySpent = cost,
            discoveredPlayers = discoveredPlayers,
            revealedPlayerIds = discoveredIds,
            newScoutReports = updatedReports,
            updatedWorldDatabase = updatedWorldDb,
            headlineSummary = headline
        )
    }

    private fun generateDiscoveredRegionalTalent(
        region: ScoutingRegion,
        nationality: String,
        focusCategory: PositionCategory?,
        currentYear: Int,
        rng: Random,
        isWonderkid: Boolean = false
    ): Player {
        val id = "disc_${UUID.randomUUID().toString().take(8)}"
        val firstNames = listOf("Mateo", "Lucas", "Gabriel", "Santiago", "Henrik", "Soren", "Piotr", "Dusan", "Amadou", "Kwesi", "Jayden", "Enzo", "Felipe", "Kenji", "Liam")
        val lastNames = listOf("Silva", "Santos", "Fernandez", "Larsson", "Kovacic", "Muller", "Okafor", "Diallo", "Mensah", "Van Dijk", "Rodriguez", "Alvarez", "Takahashi")

        val name = "${firstNames.random(rng)} ${lastNames.random(rng)}"
        val age = if (isWonderkid) rng.nextInt(16, 21) else rng.nextInt(18, 24)
        val pos = when (focusCategory) {
            PositionCategory.GOALKEEPER -> com.example.data.model.Position.GK
            PositionCategory.DEFENDER -> listOf(com.example.data.model.Position.CB, com.example.data.model.Position.LB, com.example.data.model.Position.RB).random(rng)
            PositionCategory.FORWARD -> listOf(com.example.data.model.Position.ST, com.example.data.model.Position.LW, com.example.data.model.Position.RW).random(rng)
            PositionCategory.MIDFIELDER -> listOf(com.example.data.model.Position.CM, com.example.data.model.Position.AM, com.example.data.model.Position.DM).random(rng)
            null -> com.example.data.model.Position.values().random(rng)
        }

        val ca = if (isWonderkid) rng.nextInt(71, 80) else rng.nextInt(68, 77)
        val pa = if (isWonderkid) (ca + rng.nextInt(12, 20)).coerceIn(86, 96) else (ca + rng.nextInt(8, 16)).coerceAtMost(90)

        val paceBonus = if (region.id.contains("africa") || region.id.contains("south_america")) 6 else 0
        val techBonus = if (region.id.contains("west_europe") || region.id.contains("south_america")) 5 else 0

        return Player(
            id = id,
            name = name,
            age = age,
            position = pos,
            pace = (rng.nextInt(70, 88) + paceBonus).coerceAtMost(99),
            passing = (rng.nextInt(66, 84) + techBonus).coerceAtMost(99),
            shooting = rng.nextInt(62, 82),
            defending = rng.nextInt(56, 80),
            stamina = rng.nextInt(72, 88),
            morale = 75,
            nationality = nationality,
            currentAbility = ca,
            potentialAbility = pa,
            personality = com.example.data.model.Personality.values().random(rng),
            contractExpiryYear = currentYear,
            weeklyWage = (ca * ca * 1.5).toLong().coerceIn(3_000L, 25_000L)
        )
    }
}
