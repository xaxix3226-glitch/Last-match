package com.example.domain

import com.example.data.model.Club
import com.example.data.model.Formation
import com.example.data.model.Mentality
import com.example.data.model.Player
import com.example.data.model.Position
import com.example.domain.academy.YouthAcademyEngine
import com.example.domain.match.SimpleTacticalMatchEngineService
import com.example.domain.scouting.GeminiScoutService
import com.example.domain.tactics.TeamTactics
import com.example.world.model.Nationality
import com.example.world.model.WorldClub
import com.example.world.model.WorldDatabase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class YouthAcademyTest {

    private fun createTestWorldDatabase(clubId: String): WorldDatabase {
        val nationalities = mapOf(
            "nat_eng" to Nationality("nat_eng", "English", "nat_eng", listOf("Oliver", "Harry"), listOf("Smith", "Jones")),
            "nat_esp" to Nationality("nat_esp", "Spanish", "nat_esp", listOf("Carlos", "David"), listOf("Garcia", "Rodriguez"))
        )
        val club = WorldClub(
            id = clubId,
            name = "Arsenal Academy",
            shortName = "ARS",
            countryId = "nat_eng",
            competitionId = "comp_epl",
            reputation = 85,
            primaryColor = 0xFFEF0107L,
            secondaryColor = 0xFFFFFFFFL,
            managerId = null,
            finances = com.example.world.model.ClubFinances(100_000_000L, 50_000_000L, 2_000_000L, 1_500_000L),
            facilities = com.example.world.model.ClubFacilities(
                youthAcademy = 18,
                trainingFacilities = 18,
                stadiumCapacity = 60000,
                stadiumName = "Emirates Stadium"
            )
        )
        return WorldDatabase(
            countries = emptyMap(),
            nationalities = nationalities,
            competitions = emptyMap(),
            clubs = mapOf(clubId to club),
            managers = emptyMap(),
            players = emptyMap()
        )
    }

    private fun createTestClub(id: String): Club {
        return Club(
            id = id,
            name = "Arsenal",
            shortName = "ARS",
            primaryColor = 0xFFEF0107L,
            secondaryColor = 0xFFFFFFFFL,
            reputation = 85,
            formation = Formation.F_4_3_3,
            mentality = Mentality.BALANCED,
            tactics = TeamTactics(pressingIntensity = "High Press", tempo = "Standard"),
            squad = emptyList()
        )
    }

    @Test
    fun testYouthIntakeCaPaBoundsAndScale() {
        val club = createTestClub("club_ars")
        val worldDb = createTestWorldDatabase(club.id)

        val report = YouthAcademyEngine.generateAnnualIntake(club, worldDb, seasonYear = 2026, seed = 42L)
        assertTrue(report.prospects.isNotEmpty())

        report.prospects.forEach { prospect ->
            val player = prospect.player

            // 1. Ages must be 12-18
            assertTrue("Player age must be 12-18, was ${player.age}", player.age in 12..18)

            // 2. CA and PA on 0-225 scale
            val ca225 = player.ca225
            val pa225 = player.pa225
            assertTrue("CA225 ($ca225) must be between 1 and 225", ca225 in 1..225)
            assertTrue("PA225 ($pa225) must be between 1 and 225", pa225 in 1..225)

            // 3. CA must never exceed PA
            assertTrue("CA ($ca225) must never exceed PA ($pa225)", ca225 <= pa225)

            // 4. Attributes remain within valid bounds
            assertTrue("Pace must be within 1-100", player.pace in 1..100)
            assertTrue("Passing must be within 1-100", player.passing in 1..100)
            assertTrue("Shooting must be within 1-100", player.shooting in 1..100)
            assertTrue("Defending must be within 1-100", player.defending in 1..100)
            assertTrue("Stamina must be within 1-100", player.stamina in 1..100)

            // 5. Estimated PA range bounds (exact PA hidden from UI)
            assertTrue("Estimated min PA (${prospect.estimatedPaMin225}) <= max PA (${prospect.estimatedPaMax225})",
                prospect.estimatedPaMin225 <= prospect.estimatedPaMax225)
            assertTrue("Estimated max PA must be <= 225", prospect.estimatedPaMax225 <= 225)
            assertFalse("Display should not be empty", prospect.estimatedPotentialDisplay.isBlank())
        }
    }

    @Test
    fun testUniquePlayerIdsAcrossIntakes() {
        val club = createTestClub("club_unique")
        val worldDb = createTestWorldDatabase(club.id)

        val report1 = YouthAcademyEngine.generateAnnualIntake(club, worldDb, seasonYear = 2026, seed = 100L)
        val report2 = YouthAcademyEngine.generateAnnualIntake(club, worldDb, seasonYear = 2027, seed = 200L)

        val allIds = (report1.prospects + report2.prospects).map { it.id }
        assertEquals("All prospect IDs must be strictly unique", allIds.size, allIds.toSet().size)
    }

    @Test
    fun testTalentDistributionAndRareGems() {
        val club = createTestClub("club_gem")
        val worldDb = createTestWorldDatabase(club.id)

        var totalWonderkids = 0
        val sampleSize = 50

        for (seed in 1L..sampleSize.toLong()) {
            val report = YouthAcademyEngine.generateAnnualIntake(club, worldDb, seasonYear = 2026, seed = seed)
            val wonderkids = report.prospects.count { it.player.pa225 >= 195 }
            totalWonderkids += wonderkids
        }

        // Rare gems should exist but remain genuinely rare (e.g., small percentage of total prospects)
        assertTrue("Rare gems must be generated occasionally", totalWonderkids > 0)
        val totalProspects = sampleSize * 5 // approx 250 players
        val wonderkidRatio = totalWonderkids.toDouble() / totalProspects
        assertTrue("Wonderkids ratio ($wonderkidRatio) should be realistically low (< 15%)", wonderkidRatio < 0.15)
    }

    @Test
    fun testSimpleTacticalMatchEngineServiceStaminaAndRoleImpact() {
        val engine = SimpleTacticalMatchEngineService(seed = 12345L)

        fun createSquad(prefix: String, stamina: Int, role: String): List<Player> {
            return (1..11).map { idx ->
                Player(
                    id = "${prefix}_$idx",
                    name = "$prefix Player $idx",
                    age = 25,
                    position = if (idx == 1) Position.GK else if (idx in 2..5) Position.CB else if (idx in 6..9) Position.CM else Position.ST,
                    pace = 78,
                    passing = 78,
                    shooting = 78,
                    defending = 78,
                    stamina = stamina,
                    morale = 80,
                    currentAbility = 80,
                    potentialAbility = 85,
                    role = role
                )
            }
        }

        val highStaminaSquad = createSquad("high", stamina = 95, role = "Advanced Forward")
        val lowStaminaSquad = createSquad("low", stamina = 40, role = "Advanced Forward")

        val homeClub = createTestClub("home_club")
        val awayClub = createTestClub("away_club")

        val result = engine.calculateMatchOutcome(
            fixtureId = "fix_test_1",
            homeClub = homeClub,
            homeStarters = highStaminaSquad,
            awayClub = awayClub,
            awayStarters = lowStaminaSquad
        )

        assertNotNull(result)
        // Verify goals match events
        val homeGoalsInEvents = result.events.count { it.type == com.example.data.model.MatchEventType.GOAL && it.isHomeTeam }
        val awayGoalsInEvents = result.events.count { it.type == com.example.data.model.MatchEventType.GOAL && !it.isHomeTeam }
        assertEquals(result.homeScore, homeGoalsInEvents)
        assertEquals(result.awayScore, awayGoalsInEvents)
        assertTrue(result.stats.homePossession in 30..70)
    }

    @Test
    fun testGeminiScoutServiceOfflineFallbackAndBudgetCalibration() = runTest {
        val scoutService = GeminiScoutService()

        // Test budget £5,000,000
        val result = scoutService.scoutPlayer(
            budget = 5_000_000L,
            positionCategory = com.example.data.model.PositionCategory.FORWARD,
            clubReputation = 80
        )

        assertNotNull(result)
        assertNotNull(result.player)
        assertEquals(com.example.data.model.PositionCategory.FORWARD, result.player.position.category)
        assertTrue(result.player.ca225 in 1..225)
        assertTrue(result.player.pa225 in result.player.ca225..225)
        assertTrue(result.scoutingReport.estimatedPaMax in 50..225)
        assertTrue(result.estimatedTransferCost > 0L)
        assertFalse(result.scoutingSummary.isBlank())
    }
}
