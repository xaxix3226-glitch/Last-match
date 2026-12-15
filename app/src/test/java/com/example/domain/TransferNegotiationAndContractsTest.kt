package com.example.domain

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.DefaultDataFactory
import com.example.data.model.Club
import com.example.data.model.GameState
import com.example.data.model.Personality
import com.example.data.model.Player
import com.example.data.model.Position
import com.example.data.repository.GameRepository
import com.example.data.repository.LocalSaveRepository
import com.example.domain.market.PlayerMarketValueCalculator
import com.example.domain.transfer.ClubOfferEvaluationResult
import com.example.domain.transfer.ClubOfferTerms
import com.example.domain.transfer.DealStage
import com.example.domain.transfer.OfferDecision
import com.example.domain.transfer.PersonalTerms
import com.example.domain.transfer.PersonalTermsEvaluationResult
import com.example.domain.transfer.TransferEvaluationEngine
import com.example.domain.transfer.TransferExecutionEngine
import com.example.domain.transfer.TransferHistoryRecord
import com.example.domain.transfer.TransferNegotiation
import com.example.domain.transfer.TransferType
import com.example.world.generator.WorldGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TransferNegotiationAndContractsTest {

    private fun getContext(): Context = ApplicationProvider.getApplicationContext()

    private fun createTestPlayer(
        id: String = "p_test_1",
        name: String = "Marcus Sterling",
        age: Int = 23,
        ca: Int = 82,
        pa: Int = 89,
        contractExpiry: Int = 2029,
        weeklyWage: Long = 45_000L
    ): Player {
        return Player(
            id = id,
            name = name,
            age = age,
            position = Position.ST,
            pace = 85,
            passing = 76,
            shooting = 84,
            defending = 35,
            stamina = 82,
            morale = 80,
            currentAbility = ca,
            potentialAbility = pa,
            personality = Personality.AMBITIOUS,
            contractExpiryYear = contractExpiry,
            weeklyWage = weeklyWage
        )
    }

    private fun createTestClub(
        id: String,
        name: String,
        balance: Long = 40_000_000L,
        transferBudget: Long = 25_000_000L,
        wageBudget: Long = 800_000L,
        squad: List<Player> = emptyList(),
        isUser: Boolean = false
    ): Club {
        return Club(
            id = id,
            name = name,
            shortName = name.take(3).uppercase(),
            primaryColor = 0xFF1E3A8A,
            secondaryColor = 0xFFF59E0B,
            squad = squad,
            startingLineupIds = squad.take(11).map { it.id },
            balance = balance,
            transferBudget = transferBudget,
            weeklyWageBudget = wageBudget,
            isUserControlled = isUser
        )
    }

    @Test
    fun testClubOfferEvaluation_RejectionAcceptanceAndCounter() {
        val player = createTestPlayer(ca = 84, pa = 90, contractExpiry = 2029)
        val sellingClub = createTestClub("seller_1", "Newcastle", balance = 60_000_000L, squad = listOf(player))
        val buyingClub = createTestClub("buyer_1", "Arsenal", balance = 80_000_000L, isUser = true)

        val estValue = PlayerMarketValueCalculator.calculateForPlayer(player, currentSeasonYear = 2026, isFreeAgent = false)
        assertTrue("Estimated value should be substantial for 84 CA youth", estValue > 10_000_000L)

        // 1. Derisory offer should be rejected
        val lowOffer = ClubOfferTerms(upfrontFee = 1_000_000L)
        val lowResult = TransferEvaluationEngine.evaluateClubOffer(
            player = player,
            offer = lowOffer,
            type = TransferType.PERMANENT,
            sellingClub = sellingClub,
            buyingClub = buyingClub
        )
        assertEquals("Derisory offer must be rejected", OfferDecision.REJECT, lowResult.decision)

        // 2. Market value offer on star player under long contract should be countered with premium
        val marketOffer = ClubOfferTerms(upfrontFee = estValue)
        val marketResult = TransferEvaluationEngine.evaluateClubOffer(
            player = player,
            offer = marketOffer,
            type = TransferType.PERMANENT,
            sellingClub = sellingClub,
            buyingClub = buyingClub
        )
        assertTrue("Club should either counteroffer or demand premium", marketResult.decision in listOf(OfferDecision.COUNTEROFFER, OfferDecision.ACCEPT))
        if (marketResult.decision == OfferDecision.COUNTEROFFER) {
            assertNotNull(marketResult.counterOffer)
            assertTrue(
                "Counter offer should demand higher total value",
                marketResult.counterOffer!!.totalFinancialValue >= marketOffer.totalFinancialValue
            )
        }

        // 3. Generous offer exceeding demanding threshold should be accepted
        val generousOffer = ClubOfferTerms(
            upfrontFee = (estValue * 1.6).toLong(),
            instalmentsFee = (estValue * 0.4).toLong(),
            instalmentMonths = 12,
            sellOnClausePercent = 15
        )
        val generousResult = TransferEvaluationEngine.evaluateClubOffer(
            player = player,
            offer = generousOffer,
            type = TransferType.PERMANENT,
            sellingClub = sellingClub,
            buyingClub = buyingClub
        )
        assertEquals("Substantial premium offer should be accepted", OfferDecision.ACCEPT, generousResult.decision)
    }

    @Test
    fun testPersonalTermsEvaluation_WageExpectationsAndCounter() {
        val player = createTestPlayer(weeklyWage = 30_000L, ca = 80)
        val userClub = createTestClub("user_club", "City United", wageBudget = 500_000L, isUser = true)

        // Insultingly low wage offer
        val lowTerms = PersonalTerms(weeklyWage = 10_000L, contractLengthYears = 3)
        val lowResult = TransferEvaluationEngine.evaluatePersonalTerms(
            player = player,
            terms = lowTerms,
            toClub = userClub
        )
        assertTrue("Low wage offer must be rejected or countered", lowResult.decision in listOf(OfferDecision.REJECT, OfferDecision.COUNTEROFFER))

        // Competitive wage offer with bonus
        val goodTerms = PersonalTerms(
            weeklyWage = 48_000L,
            contractLengthYears = 4,
            signingBonus = 150_000L,
            appearanceBonus = 4_000L,
            squadRole = "Key Player"
        )
        val goodResult = TransferEvaluationEngine.evaluatePersonalTerms(
            player = player,
            terms = goodTerms,
            toClub = userClub
        )
        assertEquals("Competitive personal terms should be accepted", OfferDecision.ACCEPT, goodResult.decision)
    }

    @Test
    fun testInsufficientBudgetPreventsFinalization() {
        val player = createTestPlayer()
        val seller = createTestClub("seller_club", "Selling FC", squad = listOf(player))
        val poorBuyer = createTestClub(
            id = "buyer_poor",
            name = "Struggling FC",
            balance = 2_000_000L,
            transferBudget = 1_000_000L,
            wageBudget = 200_000L,
            isUser = true
        )

        val world = WorldGenerator(seed = 99L).generateWorld()
        val baseState = GameState(
            seasonYear = 2026,
            currentMatchday = 1,
            userClubId = poorBuyer.id,
            clubs = listOf(poorBuyer, seller),
            fixtures = emptyList()
        )

        // Negotiation requires £15M upfront fee
        val neg = TransferNegotiation(
            id = "neg_expensive",
            playerId = player.id,
            playerName = player.name,
            playerAge = player.age,
            playerPosition = player.position,
            fromClubId = seller.id,
            fromClubName = seller.name,
            toClubId = poorBuyer.id,
            toClubName = poorBuyer.name,
            type = TransferType.PERMANENT,
            stage = DealStage.TERMS_ACCEPTED,
            clubOffer = ClubOfferTerms(upfrontFee = 15_000_000L),
            personalTerms = PersonalTerms(weeklyWage = 40_000L),
            statusMessage = "Terms agreed",
            dateInitiated = "2026-08-08"
        )

        val result = TransferExecutionEngine.finalizeTransfer(
            gameState = baseState,
            worldDatabase = world,
            negotiation = neg
        )

        assertFalse("Finalizing deal without sufficient transfer budget must fail", result.success)
        assertTrue("Error message must explain budget limit", result.errorMessage!!.contains("budget", ignoreCase = true))
        assertNull("No history record should be written on failure", result.completedRecord)
    }

    @Test
    fun testInsufficientWageBudgetPreventsFinalization() {
        val player = createTestPlayer()
        val seller = createTestClub("seller_club", "Selling FC", squad = listOf(player))
        // Buyer has transfer money but no wage room
        val buyer = createTestClub(
            id = "buyer_tight_wage",
            name = "Wage Cap FC",
            balance = 50_000_000L,
            transferBudget = 40_000_000L,
            wageBudget = 100_000L,
            squad = listOf(createTestPlayer(id = "p_existing", weeklyWage = 95_000L)),
            isUser = true
        )

        val world = WorldGenerator(seed = 99L).generateWorld()
        val baseState = GameState(
            seasonYear = 2026,
            currentMatchday = 1,
            userClubId = buyer.id,
            clubs = listOf(buyer, seller),
            fixtures = emptyList()
        )

        val neg = TransferNegotiation(
            id = "neg_high_wage",
            playerId = player.id,
            playerName = player.name,
            playerAge = player.age,
            playerPosition = player.position,
            fromClubId = seller.id,
            fromClubName = seller.name,
            toClubId = buyer.id,
            toClubName = buyer.name,
            type = TransferType.PERMANENT,
            stage = DealStage.TERMS_ACCEPTED,
            clubOffer = ClubOfferTerms(upfrontFee = 5_000_000L),
            personalTerms = PersonalTerms(weeklyWage = 30_000L), // Exceeds 100k cap (95k + 30k = 125k)
            statusMessage = "Terms agreed",
            dateInitiated = "2026-08-08"
        )

        val result = TransferExecutionEngine.finalizeTransfer(
            gameState = baseState,
            worldDatabase = world,
            negotiation = neg
        )

        assertFalse("Finalizing deal exceeding wage budget must fail", result.success)
        assertTrue("Error should mention wage budget", result.errorMessage!!.contains("wage", ignoreCase = true))
    }

    @Test
    fun testFreeAgentSigningExecution() {
        val freeAgent = createTestPlayer(id = "free_1", name = "Free Agent Star", contractExpiry = 2026, weeklyWage = 0L)
        val buyer = createTestClub("buyer_1", "Acquisition FC", balance = 30_000_000L, isUser = true)

        val world = WorldGenerator(seed = 100L).generateWorld()
        val baseState = GameState(
            seasonYear = 2026,
            currentMatchday = 1,
            userClubId = buyer.id,
            clubs = listOf(buyer),
            fixtures = emptyList()
        )

        val neg = TransferNegotiation(
            id = "neg_free",
            playerId = freeAgent.id,
            playerName = freeAgent.name,
            playerAge = freeAgent.age,
            playerPosition = freeAgent.position,
            fromClubId = "",
            fromClubName = "Free Agent",
            toClubId = buyer.id,
            toClubName = buyer.name,
            type = TransferType.FREE_AGENT,
            stage = DealStage.TERMS_ACCEPTED,
            clubOffer = ClubOfferTerms(upfrontFee = 0L),
            personalTerms = PersonalTerms(weeklyWage = 25_000L, contractLengthYears = 3),
            statusMessage = "Agreed terms",
            dateInitiated = "2026-08-08"
        )

        val result = TransferExecutionEngine.finalizeTransfer(
            gameState = baseState,
            worldDatabase = world,
            negotiation = neg
        )

        assertTrue("Free agent transfer should execute successfully", result.success)
        val updatedBuyer = result.updatedGameState.clubs.first { it.id == buyer.id }
        assertTrue("Player should now belong to buyer squad", updatedBuyer.squad.any { it.id == freeAgent.id })
        val signedPlayer = updatedBuyer.squad.first { it.id == freeAgent.id }
        assertEquals("Player should have new contract expiry", 2029, signedPlayer.contractExpiryYear)
        assertEquals("Player wage should be updated", 25_000L, signedPlayer.weeklyWage)
        assertEquals("Transfer fee for free agent must be 0", 0L, result.completedRecord!!.fee)
    }

    @Test
    fun testLoanExecutionWithWageContribution() {
        val player = createTestPlayer(id = "loan_target", weeklyWage = 40_000L)
        val seller = createTestClub("seller_club", "Parent Club", squad = listOf(player))
        val buyer = createTestClub("buyer_club", "Loan Destination", balance = 20_000_000L, isUser = true)

        val world = WorldGenerator(seed = 101L).generateWorld()
        val baseState = GameState(
            seasonYear = 2026,
            currentMatchday = 1,
            userClubId = buyer.id,
            clubs = listOf(buyer, seller),
            fixtures = emptyList()
        )

        val neg = TransferNegotiation(
            id = "neg_loan",
            playerId = player.id,
            playerName = player.name,
            playerAge = player.age,
            playerPosition = player.position,
            fromClubId = seller.id,
            fromClubName = seller.name,
            toClubId = buyer.id,
            toClubName = buyer.name,
            type = TransferType.LOAN,
            stage = DealStage.TERMS_ACCEPTED,
            clubOffer = ClubOfferTerms(
                upfrontFee = 0L,
                loanDurationMonths = 12,
                loanWageContributionPercent = 75
            ),
            personalTerms = PersonalTerms(weeklyWage = player.weeklyWage),
            statusMessage = "Loan terms agreed",
            dateInitiated = "2026-08-08"
        )

        val result = TransferExecutionEngine.finalizeTransfer(
            gameState = baseState,
            worldDatabase = world,
            negotiation = neg
        )

        assertTrue("Loan deal should execute successfully", result.success)
        val updatedBuyer = result.updatedGameState.clubs.first { it.id == buyer.id }
        val loanedPlayer = updatedBuyer.squad.first { it.id == player.id }
        assertTrue("Player should be marked as loaned", loanedPlayer.isLoaned)
        assertEquals("loanedFromClubId should match parent club", seller.id, loanedPlayer.loanedFromClubId)
        assertEquals("Wage contribution should be 75%", 30_000L, loanedPlayer.weeklyWage)
    }

    @Test
    fun testContractRenewalOnOwnSquadPlayer() {
        val player = createTestPlayer(id = "squad_player", weeklyWage = 15_000L, contractExpiry = 2026)
        val userClub = createTestClub("user_club", "United FC", squad = listOf(player), isUser = true)

        val world = WorldGenerator(seed = 102L).generateWorld()
        val baseState = GameState(
            seasonYear = 2026,
            currentMatchday = 1,
            userClubId = userClub.id,
            clubs = listOf(userClub),
            fixtures = emptyList()
        )

        val renewalNeg = TransferNegotiation(
            id = "neg_renewal",
            playerId = player.id,
            playerName = player.name,
            playerAge = player.age,
            playerPosition = player.position,
            fromClubId = userClub.id,
            fromClubName = userClub.name,
            toClubId = userClub.id,
            toClubName = userClub.name,
            type = TransferType.CONTRACT_RENEWAL,
            stage = DealStage.TERMS_ACCEPTED,
            clubOffer = ClubOfferTerms(upfrontFee = 0L),
            personalTerms = PersonalTerms(weeklyWage = 35_000L, contractLengthYears = 4),
            statusMessage = "Renewal agreed",
            dateInitiated = "2026-08-08"
        )

        val result = TransferExecutionEngine.finalizeTransfer(
            gameState = baseState,
            worldDatabase = world,
            negotiation = renewalNeg
        )

        assertTrue("Contract renewal should succeed", result.success)
        val updatedClub = result.updatedGameState.clubs.first { it.id == userClub.id }
        assertEquals("Squad size should remain 1", 1, updatedClub.squad.size)
        val renewedPlayer = updatedClub.squad.first()
        assertEquals("Contract expiry should be extended to 2030", 2030, renewedPlayer.contractExpiryYear)
        assertEquals("Player wage should be updated to 35k", 35_000L, renewedPlayer.weeklyWage)
    }

    @Test
    fun testDuplicateTransferPrevention() {
        val player = createTestPlayer(id = "existing_p")
        val userClub = createTestClub("user_club", "United FC", squad = listOf(player), isUser = true)
        val seller = createTestClub("seller_club", "Other FC")

        val world = WorldGenerator(seed = 103L).generateWorld()
        val baseState = GameState(
            seasonYear = 2026,
            currentMatchday = 1,
            userClubId = userClub.id,
            clubs = listOf(userClub, seller),
            fixtures = emptyList()
        )

        val neg = TransferNegotiation(
            id = "neg_dup",
            playerId = player.id,
            playerName = player.name,
            playerAge = player.age,
            playerPosition = player.position,
            fromClubId = seller.id,
            fromClubName = seller.name,
            toClubId = userClub.id,
            toClubName = userClub.name,
            type = TransferType.PERMANENT,
            stage = DealStage.TERMS_ACCEPTED,
            clubOffer = ClubOfferTerms(upfrontFee = 5_000_000L),
            personalTerms = PersonalTerms(weeklyWage = 20_000L),
            statusMessage = "Agreed",
            dateInitiated = "2026-08-08"
        )

        val result = TransferExecutionEngine.finalizeTransfer(
            gameState = baseState,
            worldDatabase = world,
            negotiation = neg
        )

        assertFalse("Cannot transfer a player who is already registered in the squad", result.success)
        assertTrue(result.errorMessage!!.contains("already registered", ignoreCase = true))
    }

    @Test
    fun testSaveAndLoadPreservesNegotiationsAndTransferHistory() {
        val saveRepo = LocalSaveRepository(getContext())
        val player = createTestPlayer(id = "neg_player_1", weeklyWage = 22_000L)
        val userClub = createTestClub("user_club", "Manager United", isUser = true)
        val seller = createTestClub("seller_club", "Foreign FC", squad = listOf(player))

        val neg = TransferNegotiation(
            id = "neg_active_123",
            playerId = player.id,
            playerName = player.name,
            playerAge = player.age,
            playerPosition = player.position,
            fromClubId = seller.id,
            fromClubName = seller.name,
            toClubId = userClub.id,
            toClubName = userClub.name,
            type = TransferType.PERMANENT,
            stage = DealStage.OFFER_COUNTERED,
            clubOffer = ClubOfferTerms(upfrontFee = 10_000_000L, sellOnClausePercent = 10),
            clubCounterOffer = ClubOfferTerms(upfrontFee = 13_500_000L, sellOnClausePercent = 15),
            statusMessage = "Counter offer received",
            dateInitiated = "2026-08-10"
        )

        val record = TransferHistoryRecord(
            id = "hist_rec_1",
            playerId = "p_hist_99",
            playerName = "David Becker",
            fromClubId = "c_old",
            fromClubName = "Old Club",
            toClubId = userClub.id,
            toClubName = userClub.name,
            fee = 8_500_000L,
            type = TransferType.PERMANENT,
            date = "2026-08-05",
            seasonYear = 2026,
            details = "Permanent transfer for £8.5M"
        )

        val stateToSave = GameState(
            seasonYear = 2026,
            currentMatchday = 2,
            userClubId = userClub.id,
            clubs = listOf(userClub, seller),
            fixtures = emptyList(),
            activeNegotiations = listOf(neg),
            transferHistory = listOf(record)
        )

        saveRepo.saveGameState(stateToSave)
        val loadedState = saveRepo.loadGameState()

        assertEquals("Active negotiations must survive save/load", 1, loadedState.activeNegotiations.size)
        val loadedNeg = loadedState.activeNegotiations.first()
        assertEquals(neg.id, loadedNeg.id)
        assertEquals(neg.playerName, loadedNeg.playerName)
        assertEquals(neg.stage, loadedNeg.stage)
        assertEquals(10_000_000L, loadedNeg.clubOffer.upfrontFee)
        assertNotNull(loadedNeg.clubCounterOffer)
        assertEquals(13_500_000L, loadedNeg.clubCounterOffer!!.upfrontFee)
        assertEquals(15, loadedNeg.clubCounterOffer!!.sellOnClausePercent)

        assertEquals("Transfer history must survive save/load", 1, loadedState.transferHistory.size)
        val loadedRecord = loadedState.transferHistory.first()
        assertEquals(record.id, loadedRecord.id)
        assertEquals(record.playerName, loadedRecord.playerName)
        assertEquals(record.fee, loadedRecord.fee)
        assertEquals(record.details, loadedRecord.details)
    }
}
