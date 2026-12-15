package com.example.domain

import com.example.data.DefaultDataFactory
import com.example.data.model.GameState
import com.example.data.model.PositionCategory
import com.example.domain.market.PlayerMarketSearchEngine
import com.example.domain.market.PlayerSearchFilter
import com.example.domain.scouting.RegionalScoutingData
import com.example.domain.scouting.RegionalScoutingEngine
import com.example.domain.scouting.ScoutingPackageTier
import com.example.world.generator.WorldGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RegionalScoutingCurrencyTest {

    private fun createTestGameState(userClubBalance: Long = 1_000_000L): GameState {
        val base = DefaultDataFactory.createInitialGameState()
        val userClub = base.userClub.copy(balance = userClubBalance)
        val updatedClubs = base.clubs.map { if (it.id == userClub.id) userClub else it }
        return base.copy(clubs = updatedClubs, calendarDate = "2026-08-10")
    }

    @Test
    fun testSpendCurrencyRevealsHiddenTalentAndLiftsFogOfWar() {
        val initialBalance = 1_000_000L
        val gameState = createTestGameState(initialBalance)
        val world = WorldGenerator(seed = 42L).generateWorld()

        val region = RegionalScoutingData.getRegionById("reg_south_america")
        val tier = ScoutingPackageTier.WONDERKID_EXPEDITION
        val expectedCost = (region.instantCost * tier.costMultiplier).toLong()

        // Execute regional scouting using virtual currency
        val revealResult = RegionalScoutingEngine.scoutRegionAndRevealTalent(
            regionId = region.id,
            tier = tier,
            focusCategory = PositionCategory.FORWARD,
            userClub = gameState.userClub,
            worldDatabase = world,
            existingScoutReports = gameState.scoutReports,
            currentMatchday = gameState.currentMatchday,
            currentDate = gameState.calendarDate,
            seed = 101L
        )

        // 1. Currency calculation matches tier
        assertEquals(expectedCost, revealResult.currencySpent)

        // 2. Discovered talents list meets guaranteed package yield
        assertTrue(revealResult.discoveredPlayers.isNotEmpty())
        assertTrue(
            "Expected at least ${tier.guaranteedCountMin} talents, got ${revealResult.discoveredPlayers.size}",
            revealResult.discoveredPlayers.size >= tier.guaranteedCountMin
        )

        // 3. Fog-of-War lifted: in-depth scouting reports generated
        for (playerId in revealResult.revealedPlayerIds) {
            val report = revealResult.newScoutReports[playerId]
            assertNotNull("Scout report must be generated to lift Fog-of-War for $playerId", report)
            assertTrue("Scout report must contain identified strengths", report!!.strengths.isNotEmpty())
            assertTrue("Estimated PA range must be defined", report.estimatedPaMax >= report.estimatedPaMin)
        }

        // 4. Update GameState with deducted currency and revealed IDs
        val updatedUserClub = gameState.userClub.copy(balance = gameState.userClub.balance - revealResult.currencySpent)
        val updatedClubs = gameState.clubs.map { if (it.id == updatedUserClub.id) updatedUserClub else it }
        val updatedGameState = gameState.copy(
            clubs = updatedClubs,
            scoutReports = revealResult.newScoutReports,
            revealedTalentPlayerIds = (gameState.revealedTalentPlayerIds + revealResult.revealedPlayerIds).distinct()
        )

        // User club balance correctly deducted
        assertEquals(initialBalance - expectedCost, updatedGameState.userClub.balance)

        // 5. Transfer market integration: newly revealed players have isRevealedTalent = true
        val marketPlayers = PlayerMarketSearchEngine.buildMarketPlayerList(
            revealResult.updatedWorldDatabase,
            updatedGameState
        )
        val revealedMarketPlayers = marketPlayers.filter { it.isRevealedTalent }
        assertTrue("Revealed players must be flagged in market", revealedMarketPlayers.isNotEmpty())
        assertTrue("Revealed IDs must be contained in market list", revealedMarketPlayers.map { it.id }.containsAll(revealResult.revealedPlayerIds))

        // 6. Filter by revealed talents only
        val filterRevealed = PlayerSearchFilter(revealedTalentsOnly = true)
        val filtered = PlayerMarketSearchEngine.searchAndFilter(marketPlayers, filterRevealed)
        assertTrue("Filtered market list should not be empty", filtered.isNotEmpty())
        assertTrue("All filtered items must be revealed talents", filtered.all { it.isRevealedTalent })

        // 7. Wonderkids have high potential (>= 80 PA)
        val wonderkids = revealResult.discoveredPlayers.filter { it.potentialAbility >= 80 }
        assertTrue("Wonderkid Expedition should uncover high-potential prospects", wonderkids.isNotEmpty())
    }

    @Test
    fun testAllPackageTiersAndCosts() {
        val region = RegionalScoutingData.getRegionById("reg_west_europe")
        val baseInstantCost = region.instantCost

        val sweepCost = (baseInstantCost * ScoutingPackageTier.TALENT_SWEEP.costMultiplier).toLong()
        val expeditionCost = (baseInstantCost * ScoutingPackageTier.WONDERKID_EXPEDITION.costMultiplier).toLong()
        val eliteCost = (baseInstantCost * ScoutingPackageTier.ELITE_MASTERCLASS.costMultiplier).toLong()

        assertTrue(expeditionCost > sweepCost)
        assertTrue(eliteCost > expeditionCost)
        assertEquals(1.0, ScoutingPackageTier.TALENT_SWEEP.costMultiplier, 0.001)
        assertEquals(2.5, ScoutingPackageTier.WONDERKID_EXPEDITION.costMultiplier, 0.001)
        assertEquals(5.0, ScoutingPackageTier.ELITE_MASTERCLASS.costMultiplier, 0.001)
    }

    @Test
    fun testAllWorldwideRegionsConfigured() {
        val regions = RegionalScoutingData.allRegions
        assertEquals("Should provide 6 scouting regions", 6, regions.size)
        val expectedIds = setOf(
            "reg_uk_ireland",
            "reg_west_europe",
            "reg_south_america",
            "reg_scandinavia",
            "reg_east_europe",
            "reg_africa_north_america"
        )
        assertEquals(expectedIds, regions.map { it.id }.toSet())

        for (reg in regions) {
            assertTrue("Region ${reg.name} weekly cost must be positive", reg.weeklyCost > 0)
            assertTrue("Region ${reg.name} instant cost must be positive", reg.instantCost > 0)
            assertTrue("Region ${reg.name} nationalities must not be empty", reg.associatedNationalities.isNotEmpty())
        }
    }
}
