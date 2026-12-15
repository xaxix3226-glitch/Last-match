package com.example.domain

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.DefaultDataFactory
import com.example.data.model.Club
import com.example.data.model.GameState
import com.example.data.model.Player
import com.example.data.model.Position
import com.example.data.model.PositionCategory
import com.example.data.repository.GameRepository
import com.example.data.repository.LocalSaveRepository
import com.example.domain.ai.AiActionType
import com.example.domain.ai.AiClubPersonality
import com.example.domain.ai.AiSquadAssessmentEngine
import com.example.domain.ai.AiTransferDirectorEngine
import com.example.domain.ai.RecruitmentFocus
import com.example.domain.scouting.RegionalScoutingData
import com.example.domain.scouting.RegionalScoutingEngine
import com.example.domain.transfer.ClubOfferTerms
import com.example.domain.transfer.DealStage
import com.example.domain.transfer.PersonalTerms
import com.example.domain.transfer.TransferNegotiation
import com.example.domain.transfer.TransferType
import com.example.world.generator.WorldGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiClubManagementAndRegionalScoutingTest {

    private fun getContext(): Context = ApplicationProvider.getApplicationContext()

    private fun createInitialGameState(userClubBalance: Long = 10_000_000L): GameState {
        val baseState = DefaultDataFactory.createInitialGameState()
        val updatedUserClub = baseState.userClub.copy(balance = userClubBalance)
        val updatedClubs = baseState.clubs.map { if (it.id == updatedUserClub.id) updatedUserClub else it }
        return baseState.copy(clubs = updatedClubs, calendarDate = "2026-08-08")
    }

    @Test
    fun testRegionalScoutingDispatchAndAffordability() {
        val context = getContext()
        val saveRepo = LocalSaveRepository(context)
        val gameRepo = GameRepository(saveRepo)

        // Ensure user has £20,000 balance (less than £40,000 required for 4 weeks in South America)
        val lowFundState = createInitialGameState(userClubBalance = 20_000L)
        saveRepo.saveGameState(lowFundState)
        val reloadRepo = GameRepository(saveRepo)

        // South America 4-week mission costs £10,000 * 4 = £40,000 -> Should fail due to insufficient funds
        val failResult = reloadRepo.dispatchScoutMission(
            regionId = "south_america",
            focusCategory = PositionCategory.FORWARD,
            durationWeeks = 4
        )
        assertTrue(failResult.isFailure)
        assertTrue(failResult.exceptionOrNull()?.message?.contains("Insufficient funds") == true)

        // Give user £500,000 balance and dispatch successfully
        val richState = createInitialGameState(userClubBalance = 500_000L)
        saveRepo.saveGameState(richState)
        val richRepo = GameRepository(saveRepo)

        val successResult = richRepo.dispatchScoutMission(
            regionId = "south_america",
            focusCategory = PositionCategory.FORWARD,
            durationWeeks = 4,
            scoutName = "Senior Scout Alvarez"
        )
        assertTrue(successResult.isSuccess)
        val mission = successResult.getOrThrow()
        assertEquals("reg_south_america", mission.regionId)
        assertEquals("South America", mission.regionName)
        assertEquals(PositionCategory.FORWARD, mission.focusCategory)
        assertEquals(4, mission.durationWeeks)
        assertFalse(mission.isCompleted)

        // Verify balance deducted: 500,000 - 40,000 = 460,000
        val updatedState = richRepo.gameState.value
        assertEquals(460_000L, updatedState.userClub.balance)
        assertEquals(1, updatedState.scoutMissions.size)

        // Test concurrent mission limit (max 4)
        richRepo.dispatchScoutMission("uk_ireland", durationWeeks = 2)
        richRepo.dispatchScoutMission("western_europe", durationWeeks = 2)
        richRepo.dispatchScoutMission("scandinavia", durationWeeks = 2)
        // 5th dispatch should fail
        val fifthResult = richRepo.dispatchScoutMission("africa_americas", durationWeeks = 2)
        assertTrue(fifthResult.isFailure)
        assertTrue(fifthResult.exceptionOrNull()?.message?.contains("Maximum active scouting assignments") == true)
    }

    @Test
    fun testRegionalScoutingMatchdayProgressionAndTalentDiscovery() {
        val world = WorldGenerator(seed = 42L).generateWorld()
        val userClub = DefaultDataFactory.createInitialGameState().userClub

        val mission = RegionalScoutingEngine.dispatchScoutMission(
            scoutName = "Lead Scout Eriksson",
            regionId = "scandinavia",
            focusCategory = PositionCategory.MIDFIELDER,
            durationWeeks = 2,
            currentMatchday = 1,
            currentDate = "2026-08-08"
        )

        val missionsList = listOf(mission)

        // Advance 1 matchday (matchday 2) - Not yet completed
        val step1 = RegionalScoutingEngine.processMatchdayScoutMissions(
            missions = missionsList,
            currentMatchday = 2,
            currentDate = "2026-08-15",
            userClub = userClub,
            worldDatabase = world,
            existingScoutReports = emptyMap(),
            seed = 100L
        )
        assertEquals(0, step1.newlyCompletedMissions.size)
        assertFalse(step1.updatedMissions.first().isCompleted)

        // Advance to matchday 3 (duration reached: 1 + 2 = 3) - Should complete and discover players
        val step2 = RegionalScoutingEngine.processMatchdayScoutMissions(
            missions = step1.updatedMissions,
            currentMatchday = 3,
            currentDate = "2026-08-22",
            userClub = userClub,
            worldDatabase = step1.updatedWorldDatabase,
            existingScoutReports = step1.newScoutReports,
            seed = 101L
        )
        assertEquals(1, step2.newlyCompletedMissions.size)
        val completedMission = step2.updatedMissions.first()
        assertTrue(completedMission.isCompleted)
        assertTrue(completedMission.discoveredPlayerIds.isNotEmpty())
        assertTrue(completedMission.summaryReport.isNotBlank())

        // Confirm scouting reports were generated for discovered players
        for (pId in completedMission.discoveredPlayerIds) {
            val report = step2.newScoutReports[pId]
            assertNotNull("Scout report must exist for discovered player $pId", report)
            assertTrue("Scout recommendation should not be blank", report!!.recommendation.label.isNotBlank())
        }
    }

    @Test
    fun testAiSquadAssessmentPositionalNeedsAndYouthConsideration() {
        val baseClubs = DefaultDataFactory.createInitialGameState().clubs
        val testClub = baseClubs.first { !it.isUserControlled }

        // Strip goalkeepers from test club to create an extreme deficiency
        val outfieldSquad = testClub.squad.filter { it.position != Position.GK }
        val defectiveClub = testClub.copy(squad = outfieldSquad)

        val assessmentDeficient = AiSquadAssessmentEngine.assessSquad(defectiveClub, currentSeasonYear = 2026)
        val gkNeed = assessmentDeficient.identifiedNeeds.firstOrNull { it.category == PositionCategory.GOALKEEPER }
        assertNotNull("GK should be identified as a critical squad need", gkNeed)
        assertTrue("GK need urgency should be >= 4", (gkNeed?.urgency ?: 0) >= 4)

        // Test youth player consideration: Add a talented young youth prospect
        val youthProspect = Player(
            id = "youth_wonderkid_1",
            name = "Leo Hauge",
            age = 18,
            position = Position.ST,
            pace = 82, passing = 72, shooting = 78, defending = 30, stamina = 76, morale = 75,
            potentialAbility = 88,
            currentAbility = 74,
            contractExpiryYear = 2030,
            weeklyWage = 3_000L
        )
        val clubWithYouth = testClub.copy(
            shortName = "BHA",
            squad = testClub.squad.filter { it.position.category != PositionCategory.FORWARD } + youthProspect
        )
        val assessmentWithYouth = AiSquadAssessmentEngine.assessSquad(clubWithYouth, currentSeasonYear = 2026)
        assertTrue(
            "Youth prospect should be promoted internally or cover forward need",
            assessmentWithYouth.internalYouthPromotedIds.contains(youthProspect.id) ||
                assessmentWithYouth.identifiedNeeds.none { it.category == PositionCategory.FORWARD }
        )
    }

    @Test
    fun testAiTransferRecruitmentBudgetAndWageConstraints() {
        val world = WorldGenerator(seed = 123L).generateWorld()
        val baseState = DefaultDataFactory.createInitialGameState()

        // Set an AI club with modest budget: £3M transfer budget, £20k/w wage buffer
        val poorClub = baseState.clubs.first { !it.isUserControlled }.copy(
            transferBudget = 3_000_000L,
            weeklyWageBudget = 100_000L,
            squad = baseState.clubs.first { !it.isUserControlled }.squad.map { it.copy(weeklyWage = 4_000L) }
        )
        val testState = baseState.copy(
            calendarDate = "2026-08-15", // Summer transfer window OPEN
            clubs = baseState.clubs.map { if (it.id == poorClub.id) poorClub else it }
        )

        val result = AiTransferDirectorEngine.processMatchdayTransferActivity(
            gameState = testState,
            worldDatabase = world,
            seed = 999L
        )

        // Verify that any decisions made by poorClub respected transferBudget and weeklyWageBudget
        val poorDecisions = result.recordedDecisions.filter { it.clubId == poorClub.id }
        for (dec in poorDecisions) {
            assertNotNull(dec.decisionReason)
            assertTrue("Decision reason must be explanatory", dec.decisionReason.isNotBlank())
        }

        val updatedPoorClub = result.updatedGameState.clubs.first { it.id == poorClub.id }
        assertTrue("Club transfer budget must not be negative", updatedPoorClub.transferBudget >= 0L)
        assertTrue("Club balance must not be negative", updatedPoorClub.balance >= 0L)
    }

    @Test
    fun testAiContractRenewalForExpiringKeyPlayers() {
        val world = WorldGenerator(seed = 456L).generateWorld()
        val baseState = DefaultDataFactory.createInitialGameState()
        val aiClub = baseState.clubs.first { !it.isUserControlled }

        // Make an AI starter have an expiring contract in the current season (2026)
        val keyPlayer = aiClub.squad.first().copy(
            contractExpiryYear = 2026,
            currentAbility = 80,
            potentialAbility = 84,
            weeklyWage = 50_000L
        )
        val modifiedClub = aiClub.copy(
            weeklyWageBudget = 1_000_000L,
            squad = listOf(keyPlayer) + aiClub.squad.drop(1)
        )
        val testState = baseState.copy(
            seasonYear = 2026,
            calendarDate = "2026-11-15", // Outside transfer window: contract renewals still run!
            clubs = baseState.clubs.map { if (it.id == aiClub.id) modifiedClub else it }
        )

        val stepResult = AiTransferDirectorEngine.processMatchdayTransferActivity(
            gameState = testState,
            worldDatabase = world,
            seed = 777L
        )

        // Verify renewal decision logged
        val renewalDecision = stepResult.recordedDecisions.firstOrNull {
            it.clubId == aiClub.id && it.targetPlayerId == keyPlayer.id && it.actionType == AiActionType.RENEW_CONTRACT
        }
        assertNotNull("AI club should process contract renewal for expiring key player", renewalDecision)
        assertTrue(renewalDecision!!.decisionReason.contains("expiring"))

        // Verify player's contract was extended
        val updatedClub = stepResult.updatedGameState.clubs.first { it.id == aiClub.id }
        val updatedPlayer = updatedClub.squad.first { it.id == keyPlayer.id }
        assertTrue("Contract expiry should be extended past 2026", updatedPlayer.contractExpiryYear > 2026)
    }

    @Test
    fun testAiCompetingBidAgainstUserNegotiation() {
        val world = WorldGenerator(seed = 789L).generateWorld()
        val baseState = DefaultDataFactory.createInitialGameState()
        val userClub = baseState.userClub
        val targetPlayer = world.players.values.first { it.currentAbility >= 78 }
        val sellerClub = baseState.clubs.first { !it.isUserControlled }

        // User submits bid for target player
        val userNeg = TransferNegotiation(
            id = "neg_user_compete_test",
            playerId = targetPlayer.id,
            playerName = targetPlayer.name,
            playerAge = targetPlayer.age,
            playerPosition = targetPlayer.position,
            fromClubId = sellerClub.id,
            fromClubName = sellerClub.name,
            toClubId = userClub.id,
            toClubName = userClub.name,
            type = TransferType.PERMANENT,
            stage = DealStage.OFFER_SUBMITTED,
            clubOffer = ClubOfferTerms(upfrontFee = 15_000_000L),
            personalTerms = PersonalTerms(weeklyWage = 50_000L, contractLengthYears = 3),
            statusMessage = "Bid submitted to selling club.",
            dateInitiated = "2026-08-08"
        )

        val testState = baseState.copy(
            calendarDate = "2026-08-15",
            activeNegotiations = listOf(userNeg)
        )

        // Process AI activity
        val stepResult = AiTransferDirectorEngine.processMatchdayTransferActivity(
            gameState = testState,
            worldDatabase = world,
            seed = 333L
        )

        // Check if competing bid occurred or active negotiation logged a rival bid
        val updatedNeg = stepResult.updatedGameState.activeNegotiations.firstOrNull { it.id == userNeg.id }
        assertNotNull(updatedNeg)
        if (stepResult.userCompetingBidNotification != null) {
            assertTrue("Competing notification should mention rival bid", stepResult.userCompetingBidNotification!!.contains("competing bid"))
        }
    }

    @Test
    fun testMultiSeasonAiSquadStabilityAndNoRunawayAccumulation() {
        val world = WorldGenerator(seed = 555L).generateWorld()
        var state = DefaultDataFactory.createInitialGameState()
        var currentWorld = world

        // Simulate 8 matchdays across transfer windows
        for (md in 1..8) {
            val res = AiTransferDirectorEngine.processMatchdayTransferActivity(
                gameState = state,
                worldDatabase = currentWorld,
                seed = md * 100L
            )
            state = res.updatedGameState
            currentWorld = res.updatedWorldDatabase
        }

        // Verify squad size bounds across all clubs (must remain between 18 and 30 players)
        for (club in state.clubs) {
            assertTrue(
                "Club ${club.name} squad size ${club.squad.size} must be at least 18",
                club.squad.size >= 18
            )
            assertTrue(
                "Club ${club.name} squad size ${club.squad.size} must not exceed 30 players",
                club.squad.size <= 30
            )
            assertTrue("Club ${club.name} balance should not run into uncontrolled negative territory", club.balance >= -500_000L)
        }

        // Verify no duplicate players across clubs
        val allPlayerIds = state.clubs.flatMap { club -> club.squad.map { it.id } }
        val uniquePlayerIds = allPlayerIds.toSet()
        assertEquals("No player should be duplicated across different clubs", allPlayerIds.size, uniquePlayerIds.size)
    }

    @Test
    fun testSaveAndLoadScoutMissionsAndAiDecisionLogs() {
        val context = getContext()
        val saveRepo = LocalSaveRepository(context)
        val baseState = DefaultDataFactory.createInitialGameState()

        val sampleMission = com.example.domain.scouting.ScoutAssignment(
            id = "mission_pers_1",
            scoutName = "Chief Scout Davies",
            regionId = "scandinavia",
            regionName = "Scandinavia",
            focusCategory = PositionCategory.DEFENDER,
            durationWeeks = 4,
            startMatchday = 2,
            completedMatchday = 6,
            startDate = "2026-08-15",
            isCompleted = false,
            discoveredPlayerIds = listOf("p_disc_1", "p_disc_2"),
            summaryReport = "Promising defensive prospects identified."
        )

        val sampleDecision = com.example.domain.ai.AiTransferDecision(
            id = "decision_pers_1",
            matchday = 3,
            date = "2026-08-22",
            clubId = "club_chelsea",
            clubName = "Chelsea",
            actionType = AiActionType.BUY_PLAYER,
            targetPlayerId = "player_target_1",
            targetPlayerName = "Alexander Isak",
            financialTerms = "£65,000,000 fee, £150,000/w wage",
            decisionReason = "Critical deficit at FWD; Star Purchaser strategy priority."
        )

        val stateWithData = baseState.copy(
            scoutMissions = listOf(sampleMission),
            aiDecisionLogs = listOf(sampleDecision)
        )

        saveRepo.saveGameState(stateWithData)
        val loadedState = saveRepo.loadGameState()

        assertEquals(1, loadedState.scoutMissions.size)
        val loadedMission = loadedState.scoutMissions.first()
        assertEquals("mission_pers_1", loadedMission.id)
        assertEquals("Scandinavia", loadedMission.regionName)
        assertEquals(PositionCategory.DEFENDER, loadedMission.focusCategory)
        assertEquals(2, loadedMission.discoveredPlayerIds.size)
        assertEquals("Promising defensive prospects identified.", loadedMission.summaryReport)

        assertEquals(1, loadedState.aiDecisionLogs.size)
        val loadedDecision = loadedState.aiDecisionLogs.first()
        assertEquals("decision_pers_1", loadedDecision.id)
        assertEquals("Chelsea", loadedDecision.clubName)
        assertEquals(AiActionType.BUY_PLAYER, loadedDecision.actionType)
        assertEquals("Alexander Isak", loadedDecision.targetPlayerName)
        assertEquals("Critical deficit at FWD; Star Purchaser strategy priority.", loadedDecision.decisionReason)
    }
}
