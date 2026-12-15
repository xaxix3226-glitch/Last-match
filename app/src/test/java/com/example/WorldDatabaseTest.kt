package com.example

import com.example.data.model.PositionCategory
import com.example.world.data.EnglandPyramidConfig
import com.example.world.data.NationalityData
import com.example.world.generator.WorldGenerator
import com.example.world.generator.WorldValidator
import com.example.world.model.AgeGroup
import com.example.world.model.WorldClub
import com.example.world.model.WorldDatabase
import com.example.world.model.WorldPlayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorldDatabaseTest {

    @Test
    fun testGenerates100NationalitiesWithAuthenticNamePools() {
        val nats = NationalityData.ALL_100_NATIONALITIES
        assertEquals("Must support 100 initial nationalities", 100, nats.size)

        nats.forEach { nat ->
            assertTrue("Nationality ${nat.id} must have first names", nat.firstNames.isNotEmpty())
            assertTrue("Nationality ${nat.id} must have surnames", nat.surnames.isNotEmpty())
            assertTrue("Country code must not be empty", nat.countryId.isNotBlank())
        }
    }

    @Test
    fun testEnglandPyramidHasConfigurableDivisionsAndRules() {
        val competitions = EnglandPyramidConfig.createCompetitions(
            tier1ClubCount = 20,
            tier2ClubCount = 24,
            tier3ClubCount = 24
        )
        assertEquals("Must have 3 tiers in England pyramid", 3, competitions.size)

        val tier1 = competitions.first { it.tier == 1 }
        val tier2 = competitions.first { it.tier == 2 }
        val tier3 = competitions.first { it.tier == 3 }

        assertEquals(20, tier1.clubCount)
        assertEquals(24, tier2.clubCount)
        assertEquals(24, tier3.clubCount)

        // Verify promotion / relegation rules
        assertEquals("Tier 1 relegates 3 clubs to Tier 2", 3, tier1.rules.autoRelegationSpots)
        assertEquals(tier2.id, tier1.rules.relegatesToCompetitionId)

        assertEquals("Tier 2 auto-promotes 2 clubs to Tier 1", 2, tier2.rules.autoPromotionSpots)
        assertEquals("Tier 2 has 4 playoff spots", 4, tier2.rules.playoffSpots)
        assertEquals(tier1.id, tier2.rules.promotesToCompetitionId)
        assertEquals(tier3.id, tier2.rules.relegatesToCompetitionId)
    }

    @Test
    fun testCompleteWorldValidationAndSquadComposition() {
        val generator = WorldGenerator(seed = 9999L)
        val world = generator.generateWorld(
            tier1ClubCount = 20,
            tier2ClubCount = 24,
            tier3ClubCount = 24
        )

        assertEquals("Total clubs: 20 + 24 + 24 = 68", 68, world.totalClubsCount)
        assertEquals("Each club has 24 players: 68 * 24 = 1632 players", 1632, world.totalPlayersCount)
        assertEquals("Total managers = 68", 68, world.managers.size)

        val report = WorldValidator.validateWorld(world)
        assertTrue(
            "World validation failed with errors: ${report.errors.joinToString("\n")}",
            report.isValid
        )
        assertTrue("No validation errors expected", report.errors.isEmpty())
    }

    @Test
    fun testPlayerAgeSpan12To40AndAgeGroups() {
        val generator = WorldGenerator(seed = 12345L)
        val world = generator.generateWorld()

        val allPlayers = world.players.values
        val minAge = allPlayers.minOf { it.age }
        val maxAge = allPlayers.maxOf { it.age }

        assertTrue("Min age must be >= 12, was $minAge", minAge >= 12)
        assertTrue("Max age must be <= 40, was $maxAge", maxAge <= 40)

        val youthPlayers = allPlayers.filter { it.ageGroup == AgeGroup.YOUTH }
        val seniorPlayers = allPlayers.filter { it.ageGroup == AgeGroup.SENIOR }
        val veteranPlayers = allPlayers.filter { it.ageGroup == AgeGroup.VETERAN }

        assertTrue("Must include youth prospects aged 12-17", youthPlayers.isNotEmpty())
        assertTrue("Must include senior players aged 18-31", seniorPlayers.isNotEmpty())
        assertTrue("Must include veteran players aged 32-40", veteranPlayers.isNotEmpty())

        // Young players have high potential
        val averageYouthPotential = youthPlayers.map { it.potential }.average()
        val averageYouthOverall = youthPlayers.map { it.overall }.average()
        assertTrue(
            "Youth potential ($averageYouthPotential) should exceed current overall ($averageYouthOverall)",
            averageYouthPotential > averageYouthOverall
        )
    }

    @Test
    fun testAbilityDistributionIsHigherInTopDivisions() {
        val generator = WorldGenerator(seed = 54321L)
        val world = generator.generateWorld()

        val tier1Clubs = world.getClubsForCompetition(EnglandPyramidConfig.TIER_1_ID)
        val tier2Clubs = world.getClubsForCompetition(EnglandPyramidConfig.TIER_2_ID)
        val tier3Clubs = world.getClubsForCompetition(EnglandPyramidConfig.TIER_3_ID)

        val tier1AvgOverall = tier1Clubs.flatMap { world.getPlayersForClub(it.id) }.map { it.overall }.average()
        val tier2AvgOverall = tier2Clubs.flatMap { world.getPlayersForClub(it.id) }.map { it.overall }.average()
        val tier3AvgOverall = tier3Clubs.flatMap { world.getPlayersForClub(it.id) }.map { it.overall }.average()

        assertTrue(
            "Tier 1 ($tier1AvgOverall) must have higher average ability than Tier 2 ($tier2AvgOverall)",
            tier1AvgOverall > tier2AvgOverall
        )
        assertTrue(
            "Tier 2 ($tier2AvgOverall) must have higher average ability than Tier 3 ($tier3AvgOverall)",
            tier2AvgOverall > tier3AvgOverall
        )
    }

    @Test
    fun testClubFinancesAndFacilitiesGenerated() {
        val generator = WorldGenerator(seed = 777L)
        val world = generator.generateWorld()

        world.clubs.values.forEach { club ->
            assertTrue("Club balance must be positive", club.finances.balance > 0)
            assertTrue("Transfer budget must be positive", club.finances.transferBudget > 0)
            assertTrue("Weekly wage budget must be positive", club.finances.weeklyWageBudget > 0)
            assertTrue("Stadium capacity must be reasonable (> 5000)", club.facilities.stadiumCapacity >= 5000)
            assertTrue("Training facilities must be 1-20", club.facilities.trainingFacilities in 1..20)
            assertTrue("Youth academy must be 1-20", club.facilities.youthAcademy in 1..20)
            assertNotNull("Manager must be assigned", club.managerId)
        }
    }

    @Test
    fun testDeterministicGeneration() {
        val seed = 888888L
        val world1 = WorldGenerator(seed).generateWorld()
        val world2 = WorldGenerator(seed).generateWorld()

        assertEquals("Clubs count must match", world1.totalClubsCount, world2.totalClubsCount)
        assertEquals("Players count must match", world1.totalPlayersCount, world2.totalPlayersCount)

        world1.players.keys.forEach { pId ->
            val p1 = world1.players[pId]!!
            val p2 = world2.players[pId]
            assertNotNull("Player $pId must exist in world2", p2)
            assertEquals(p1.name, p2?.name)
            assertEquals(p1.age, p2?.age)
            assertEquals(p1.overall, p2?.overall)
            assertEquals(p1.potential, p2?.potential)
        }
    }
}
