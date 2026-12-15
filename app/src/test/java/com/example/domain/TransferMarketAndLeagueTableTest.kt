package com.example.domain

import com.example.data.model.Club
import com.example.data.model.Fixture
import com.example.data.model.MatchResult
import com.example.data.model.Player
import com.example.data.model.Position
import com.example.domain.league.LeagueTableCalculator
import com.example.domain.market.PlayerMarketValueCalculator
import com.example.domain.transfer.ClubOfferTerms
import com.example.domain.transfer.TransferEvaluationEngine
import com.example.domain.transfer.TransferType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferMarketAndLeagueTableTest {

    @Test
    fun testMarketValuationCalculation() {
        val player = Player(
            id = "test_player_1",
            name = "Marcus Star",
            age = 23,
            position = Position.ST,
            pace = 88,
            passing = 80,
            shooting = 86,
            defending = 45,
            stamina = 90,
            morale = 80,
            currentAbility = 185,
            potentialAbility = 205,
            contractExpiryYear = 2029
        )

        val valuation = PlayerMarketValueCalculator.calculateForPlayer(player, currentSeasonYear = 2026, isFreeAgent = false)
        assertTrue("Valuation for young high-CA striker should be > £10M", valuation > 10_000_000L)

        // Free agent with expired contract should have 0 transfer fee valuation
        val freeAgent = player.copy(id = "free_agent_1", contractExpiryYear = 2026)
        val freeAgentValuation = PlayerMarketValueCalculator.calculateForPlayer(freeAgent, currentSeasonYear = 2026, isFreeAgent = true)
        assertEquals("Free agent transfer valuation should be £0", 0L, freeAgentValuation)
    }

    @Test
    fun testTransferBidCreationAndAffordability() {
        val sellerClub = Club(
            id = "c_seller",
            name = "Seller FC",
            shortName = "SFC",
            primaryColor = 0xFFEF0107,
            secondaryColor = 0xFFFFFFFF,
            transferBudget = 10_000_000L,
            balance = 15_000_000L
        )

        val buyerClub = Club(
            id = "c_user",
            name = "User FC",
            shortName = "UFC",
            primaryColor = 0xFF00FF87,
            secondaryColor = 0xFF0A0F1D,
            transferBudget = 25_000_000L,
            balance = 30_000_000L,
            weeklyWageBudget = 500_000L
        )

        val targetPlayer = Player(
            id = "p_target",
            name = "Bukayo Talent",
            age = 22,
            position = Position.RW,
            pace = 86,
            passing = 83,
            shooting = 82,
            defending = 50,
            stamina = 88,
            morale = 75,
            currentAbility = 180,
            potentialAbility = 200,
            contractExpiryYear = 2028
        )

        val offerTerms = ClubOfferTerms(
            upfrontFee = 20_000_000L,
            instalmentsFee = 5_000_000L,
            instalmentMonths = 12,
            performanceBonus = 2_000_000L,
            sellOnClausePercent = 15
        )

        assertTrue("Upfront fee within budget", offerTerms.upfrontFee <= buyerClub.transferBudget)
        assertTrue("Upfront fee within balance", offerTerms.upfrontFee <= buyerClub.balance)

        val eval = TransferEvaluationEngine.evaluateClubOffer(
            player = targetPlayer,
            offer = offerTerms,
            type = TransferType.PERMANENT,
            sellingClub = sellerClub,
            buyingClub = buyerClub,
            currentSeasonYear = 2026
        )

        assertNotNull("Evaluation result should be generated", eval)
        assertNotNull("Decision should be returned", eval.decision)
    }

    @Test
    fun testDynamicLeagueTableUpdatesBasedOnMatchResults() {
        val clubA = Club(id = "c1", name = "Arsenal", shortName = "ARS", primaryColor = 0xFFEF0107, secondaryColor = 0xFFFFFFFF)
        val clubB = Club(id = "c2", name = "Chelsea", shortName = "CHE", primaryColor = 0xFF034694, secondaryColor = 0xFFFFFFFF)
        val clubC = Club(id = "c3", name = "Liverpool", shortName = "LIV", primaryColor = 0xFFC8102E, secondaryColor = 0xFFFFFFFF)
        val clubs = listOf(clubA, clubB, clubC)

        // Match 1: Club A 3 - 0 Club B
        // Match 2: Club C 1 - 1 Club A
        val f1Events = listOf(
            com.example.data.model.MatchEvent(minute = 10, type = com.example.data.model.MatchEventType.GOAL, description = "Goal A1", clubId = clubA.id, isHomeTeam = true),
            com.example.data.model.MatchEvent(minute = 30, type = com.example.data.model.MatchEventType.GOAL, description = "Goal A2", clubId = clubA.id, isHomeTeam = true),
            com.example.data.model.MatchEvent(minute = 70, type = com.example.data.model.MatchEventType.GOAL, description = "Goal A3", clubId = clubA.id, isHomeTeam = true)
        )
        val f2Events = listOf(
            com.example.data.model.MatchEvent(minute = 25, type = com.example.data.model.MatchEventType.GOAL, description = "Goal C1", clubId = clubC.id, isHomeTeam = true),
            com.example.data.model.MatchEvent(minute = 65, type = com.example.data.model.MatchEventType.GOAL, description = "Goal A1", clubId = clubA.id, isHomeTeam = false)
        )

        val fixtures = listOf(
            Fixture(
                id = "f1", matchday = 1, homeClubId = clubA.id, awayClubId = clubB.id,
                result = MatchResult("f1", clubA.id, clubB.id, clubA.name, clubB.name, 3, 0, events = f1Events)
            ),
            Fixture(
                id = "f2", matchday = 2, homeClubId = clubC.id, awayClubId = clubA.id,
                result = MatchResult("f2", clubC.id, clubA.id, clubC.name, clubA.name, 1, 1, events = f2Events)
            )
        )

        val standings = LeagueTableCalculator.calculateStandings(clubs, fixtures, userClubId = clubA.id)

        // Club A: 2 played, 1 won, 1 drawn, 0 lost, 4 GF, 1 GA, +3 GD, 4 points
        val stA = standings.first { it.clubId == clubA.id }
        assertEquals(2, stA.played)
        assertEquals(1, stA.won)
        assertEquals(1, stA.drawn)
        assertEquals(0, stA.lost)
        assertEquals(4, stA.goalsFor)
        assertEquals(1, stA.goalsAgainst)
        assertEquals(3, stA.goalDifference)
        assertEquals(4, stA.points)
        assertTrue("Club A is user club", stA.isUserClub)

        // Club C: 1 played, 0 won, 1 drawn, 0 lost, 1 GF, 1 GA, 0 GD, 1 point
        val stC = standings.first { it.clubId == clubC.id }
        assertEquals(1, stC.played)
        assertEquals(0, stC.won)
        assertEquals(1, stC.drawn)
        assertEquals(0, stC.lost)
        assertEquals(1, stC.points)
        assertEquals(0, stC.goalDifference)

        // Club B: 1 played, 0 won, 0 drawn, 1 lost, 0 GF, 3 GA, -3 GD, 0 points
        val stB = standings.first { it.clubId == clubB.id }
        assertEquals(1, stB.played)
        assertEquals(1, stB.lost)
        assertEquals(0, stB.points)
        assertEquals(-3, stB.goalDifference)

        // Correct order: 1st Club A (4 pts), 2nd Club C (1 pt), 3rd Club B (0 pts)
        assertEquals("Club A 1st", clubA.id, standings[0].clubId)
        assertEquals("Club C 2nd", clubC.id, standings[1].clubId)
        assertEquals("Club B 3rd", clubB.id, standings[2].clubId)
    }
}
