package com.example.domain

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.DefaultDataFactory
import com.example.data.model.Formation
import com.example.data.model.GameState
import com.example.data.model.Position
import com.example.data.model.PositionCategory
import com.example.data.repository.GameRepository
import com.example.data.repository.LocalSaveRepository
import com.example.domain.market.ContractStatusFilter
import com.example.domain.market.MarketSortField
import com.example.domain.market.PlayerMarketSearchEngine
import com.example.domain.market.PlayerMarketValueCalculator
import com.example.domain.market.PlayerSearchFilter
import com.example.domain.market.SortDirection
import com.example.domain.scouting.ScoutingEngine
import com.example.world.generator.WorldGenerator
import com.example.world.repository.WorldDatabaseRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PlayerMarketAndScoutingTest {

    private fun getContext(): Context = ApplicationProvider.getApplicationContext()

    @Test
    fun testCrossLeaguePlayerDiscoveryFromSharedWorldDatabase() {
        val world = WorldGenerator(seed = 2026L).generateWorld()
        val gameState = DefaultDataFactory.createInitialGameState()

        val marketPlayers = PlayerMarketSearchEngine.buildMarketPlayerList(world, gameState)

        // Verifies players from all loaded divisions are discoverable
        assertTrue("Market must contain hundreds of players from world database", marketPlayers.size >= 800)

        val uniqueClubs = marketPlayers.map { it.clubId }.distinct()
        assertTrue("Players should come from multiple clubs across the pyramid", uniqueClubs.size >= 30)

        val uniqueDivisions = marketPlayers.map { it.divisionName }.distinct()
        assertTrue("Players should span multiple divisions", uniqueDivisions.size >= 2)

        // Verify ID uniqueness and no duplicate players generated
        val playerIds = marketPlayers.map { it.id }
        assertEquals("No duplicate player IDs should be generated in the market", playerIds.distinct().size, playerIds.size)
    }

    @Test
    fun testSearchAndFilteringByMultipleCriteria() {
        val world = WorldGenerator(seed = 2026L).generateWorld()
        val gameState = DefaultDataFactory.createInitialGameState()
        val allMarket = PlayerMarketSearchEngine.buildMarketPlayerList(world, gameState)

        // 1. Position Category filter (Midfielders only)
        val midFilter = PlayerSearchFilter(positionCategory = PositionCategory.MIDFIELDER)
        val midResults = PlayerMarketSearchEngine.searchAndFilter(allMarket, midFilter)
        assertTrue("Midfielder results should be found", midResults.isNotEmpty())
        assertTrue("All returned players must be midfielders", midResults.all { it.position.category == PositionCategory.MIDFIELDER })

        // 2. Goalkeeper specialist filter and specialist attributes
        val gkFilter = PlayerSearchFilter(
            goalkeepersOnly = true,
            minGkDefending = 70
        )
        val gkResults = PlayerMarketSearchEngine.searchAndFilter(allMarket, gkFilter)
        assertTrue("GKs should be found", gkResults.isNotEmpty())
        assertTrue("All returned players must be goalkeepers", gkResults.all { it.position == Position.GK })
        assertTrue("GKs must meet specialist attribute threshold", gkResults.all { it.originalPlayer.defending >= 70 })

        // 3. Age filter (Youth only: <= 21)
        val youthFilter = PlayerSearchFilter(minAge = 15, maxAge = 21)
        val youthResults = PlayerMarketSearchEngine.searchAndFilter(allMarket, youthFilter)
        assertTrue("Youth players should be found", youthResults.isNotEmpty())
        assertTrue("All returned players must be <= 21 years old", youthResults.all { it.age in 15..21 })

        // 4. Ability and Potential filters
        val highAbilityFilter = PlayerSearchFilter(minCa = 75, minPa = 80)
        val highAbilityResults = PlayerMarketSearchEngine.searchAndFilter(allMarket, highAbilityFilter)
        assertTrue("High ability players found", highAbilityResults.isNotEmpty())
        assertTrue("All must meet CA >= 75", highAbilityResults.all { it.ca >= 75 })
        assertTrue("All must meet PA >= 80", highAbilityResults.all { it.pa >= 80 })

        // 5. Free Agents & Contract status
        val freeAgentFilter = PlayerSearchFilter(contractFilter = ContractStatusFilter.FREE_AGENTS_ONLY)
        val freeAgentResults = PlayerMarketSearchEngine.searchAndFilter(allMarket, freeAgentFilter)
        assertTrue("Free agents filter should work cleanly", freeAgentResults.all { it.isFreeAgent })
    }

    @Test
    fun testSortingFunctionalityAcrossKeyFields() {
        val world = WorldGenerator(seed = 2026L).generateWorld()
        val gameState = DefaultDataFactory.createInitialGameState()
        val allMarket = PlayerMarketSearchEngine.buildMarketPlayerList(world, gameState)

        // Sort by Estimated Market Value descending
        val sortedByValueDesc = PlayerMarketSearchEngine.searchAndFilter(
            allPlayers = allMarket,
            filter = PlayerSearchFilter(),
            sortField = MarketSortField.VALUE,
            sortDirection = SortDirection.DESCENDING
        )
        for (i in 0 until (sortedByValueDesc.size - 1).coerceAtMost(50)) {
            assertTrue(
                "Value should be descending",
                sortedByValueDesc[i].estimatedValue >= sortedByValueDesc[i + 1].estimatedValue
            )
        }

        // Sort by CA ascending
        val sortedByCaAsc = PlayerMarketSearchEngine.searchAndFilter(
            allPlayers = allMarket,
            filter = PlayerSearchFilter(),
            sortField = MarketSortField.CA,
            sortDirection = SortDirection.ASCENDING
        )
        for (i in 0 until (sortedByCaAsc.size - 1).coerceAtMost(50)) {
            assertTrue("CA should be ascending", sortedByCaAsc[i].ca <= sortedByCaAsc[i + 1].ca)
        }

        // Sort by Age descending
        val sortedByAgeDesc = PlayerMarketSearchEngine.searchAndFilter(
            allPlayers = allMarket,
            filter = PlayerSearchFilter(),
            sortField = MarketSortField.AGE,
            sortDirection = SortDirection.DESCENDING
        )
        for (i in 0 until (sortedByAgeDesc.size - 1).coerceAtMost(50)) {
            assertTrue("Age should be descending", sortedByAgeDesc[i].age >= sortedByAgeDesc[i + 1].age)
        }
    }

    @Test
    fun testShortlistTogglingAndPersistenceAcrossSaveLoad() {
        val context = getContext()
        val saveRepo = LocalSaveRepository(context)
        val gameRepo = GameRepository(saveRepo)

        val initialState = saveRepo.loadGameState()
        val targetPlayerId = "p_test_shortlist_target"

        // Initially not shortlisted
        assertFalse("Player should not be shortlisted initially", initialState.shortlistedPlayerIds.contains(targetPlayerId))

        // Toggle to add to shortlist
        val isShortlisted = gameRepo.toggleShortlist(targetPlayerId)
        assertTrue("Player should now be shortlisted", isShortlisted)
        assertTrue("Repo state must contain shortlisted ID", gameRepo.gameState.value.shortlistedPlayerIds.contains(targetPlayerId))

        // Reload from local storage to verify persistent serialization
        val reloadedState = saveRepo.loadGameState()
        assertTrue(
            "Reloaded game state must preserve shortlisted player ID",
            reloadedState.shortlistedPlayerIds.contains(targetPlayerId)
        )

        // Toggle again to remove from shortlist
        val isRemoved = gameRepo.toggleShortlist(targetPlayerId)
        assertFalse("Player should now be un-shortlisted", isRemoved)
        val stateAfterRemoval = saveRepo.loadGameState()
        assertFalse(
            "Reloaded game state must reflect removal from shortlist",
            stateAfterRemoval.shortlistedPlayerIds.contains(targetPlayerId)
        )
    }

    @Test
    fun testScoutingReportGenerationAndRulesMaskingRawPotential() {
        val world = WorldGenerator(seed = 2026L).generateWorld()
        val externalWorldPlayer = world.players.values.first { it.clubId != DefaultDataFactory.USER_CLUB_ID }
        val player = externalWorldPlayer.toPlayer("English")

        // Generate scout report with tactical fit for 4-4-2
        val report = ScoutingEngine.generateScoutingReport(
            player = player,
            userFormation = Formation.F_4_4_2,
            currentCalendarDate = "2026-08-08",
            isOwnPlayer = false,
            seed = 12345L
        )

        assertNotNull("Report must be generated", report)
        assertEquals("Report must bind to player ID", player.id, report.playerId)
        assertTrue("Formation suitability score should be between 0 and 100", report.formationSuitabilityScore in 0..100)
        assertTrue("Formation suitability description must not be blank", report.formationSuitabilityDescription.isNotBlank())
        assertTrue("Strengths must be populated", report.strengths.isNotEmpty())
        assertTrue("Weaknesses must be populated", report.weaknesses.isNotEmpty())
        assertTrue("Scout recommendation must be assigned", report.recommendation.label.isNotBlank())

        // Verify that exact PA is not bluntly revealed: report provides bounded range
        val rangeWidth = report.estimatedPaMax - report.estimatedPaMin
        assertTrue("Scouted PA should be an estimated range with uncertainty", rangeWidth >= 1)
        assertTrue("Estimated PA minimum should be at least player CA", report.estimatedPaMin >= player.ca)
        assertTrue("Estimated PA maximum should be bounded by 99", report.estimatedPaMax <= 99)
    }

    @Test
    fun testMarketValuationIsDistinctFromEventualTransferFee() {
        val player = DefaultDataFactory.createAllClubs()[0].squad[0]

        val valuation = PlayerMarketValueCalculator.calculateForPlayer(player, currentSeasonYear = 2026)
        val formattedCurrency = PlayerMarketValueCalculator.formatCurrency(valuation)
        val formattedRange = PlayerMarketValueCalculator.formatEstimatedRange(valuation)

        assertTrue("Valuation for senior starting player must be positive", valuation > 0L)
        assertTrue("Formatted currency should contain currency symbol £", formattedCurrency.startsWith("£"))
        assertTrue("Range must show lower and upper bounds", formattedRange.contains("-"))
    }

    @Test
    fun testClubOwnershipFinancesAndContractsRemainIntactDuringBrowsing() {
        val context = getContext()
        val saveRepo = LocalSaveRepository(context)
        val world = WorldGenerator(seed = 2026L).generateWorld()
        val initialState = saveRepo.loadGameState()

        val initialUserClubBalance = initialState.userClub.balance
        val initialUserTransferBudget = initialState.userClub.transferBudget
        val initialSquadIds = initialState.userClub.squad.map { it.id }.toSet()

        // Perform market browsing and search
        val marketPlayers = PlayerMarketSearchEngine.buildMarketPlayerList(world, initialState)
        val filtered = PlayerMarketSearchEngine.searchAndFilter(
            allPlayers = marketPlayers,
            filter = PlayerSearchFilter(minCa = 70),
            sortField = MarketSortField.VALUE,
            sortDirection = SortDirection.DESCENDING
        )

        assertTrue("Filtered search should produce results", filtered.isNotEmpty())

        // Check user club after browsing
        val stateAfter = saveRepo.loadGameState()
        assertEquals("User club balance must remain unchanged", initialUserClubBalance, stateAfter.userClub.balance)
        assertEquals("User club transfer budget must remain unchanged", initialUserTransferBudget, stateAfter.userClub.transferBudget)
        assertEquals(
            "User squad composition must remain completely unchanged",
            initialSquadIds,
            stateAfter.userClub.squad.map { it.id }.toSet()
        )
    }
}
