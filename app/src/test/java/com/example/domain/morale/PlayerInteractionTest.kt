package com.example.domain.morale

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.Club
import com.example.data.model.DialogueTone
import com.example.data.model.GameState
import com.example.data.model.InteractionCategory
import com.example.data.model.Personality
import com.example.data.model.Player
import com.example.data.model.PlayerInjury
import com.example.data.model.PlayerInteractionRecord
import com.example.data.model.PlayerPromise
import com.example.data.model.PlayerRelationship
import com.example.data.model.Position
import com.example.data.model.PromiseStatus
import com.example.data.model.PromiseType
import com.example.data.repository.LocalSaveRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PlayerInteractionTest {

    private fun getContext(): Context = ApplicationProvider.getApplicationContext()

    private lateinit var testClub: Club
    private lateinit var modelProPlayer: Player
    private lateinit var ambitiousPlayer: Player
    private lateinit var casualPlayer: Player
    private lateinit var captainPlayer: Player
    private lateinit var veteranPlayer: Player

    @Before
    fun setup() {
        modelProPlayer = Player(
            id = "p_model_pro",
            name = "James Milner",
            age = 26,
            position = Position.CM,
            pace = 78,
            passing = 84,
            shooting = 75,
            defending = 82,
            stamina = 90,
            morale = 75,
            currentAbility = 82,
            potentialAbility = 85,
            personality = Personality.MODEL_PROFESSIONAL,
            weeklyWage = 60_000L,
            contractExpiryYear = 2028
        )

        ambitiousPlayer = Player(
            id = "p_ambitious",
            name = "Paul Pogba",
            age = 24,
            position = Position.AM,
            pace = 80,
            passing = 88,
            shooting = 82,
            defending = 70,
            stamina = 78,
            morale = 60,
            currentAbility = 84,
            potentialAbility = 90,
            personality = Personality.AMBITIOUS,
            weeklyWage = 70_000L,
            contractExpiryYear = 2027
        )

        casualPlayer = Player(
            id = "p_casual",
            name = "Mario Balotelli",
            age = 23,
            position = Position.ST,
            pace = 82,
            passing = 72,
            shooting = 84,
            defending = 45,
            stamina = 70,
            morale = 65,
            currentAbility = 78,
            potentialAbility = 84,
            personality = Personality.CASUAL,
            weeklyWage = 40_000L,
            contractExpiryYear = 2027
        )

        captainPlayer = Player(
            id = "p_captain",
            name = "Jordan Henderson",
            age = 31,
            position = Position.DM,
            pace = 74,
            passing = 82,
            shooting = 72,
            defending = 84,
            stamina = 88,
            morale = 80,
            currentAbility = 81,
            potentialAbility = 82,
            personality = Personality.MODEL_PROFESSIONAL
        )

        veteranPlayer = Player(
            id = "p_veteran",
            name = "Thiago Silva",
            age = 35,
            position = Position.CB,
            pace = 65,
            passing = 78,
            shooting = 50,
            defending = 88,
            stamina = 74,
            morale = 75,
            currentAbility = 80,
            potentialAbility = 80,
            personality = Personality.MODEL_PROFESSIONAL
        )

        testClub = Club(
            id = "club_test",
            name = "Test FC",
            shortName = "TFC",
            primaryColor = 0xFF1B5E20,
            secondaryColor = 0xFFFFFFFF,
            squad = listOf(modelProPlayer, ambitiousPlayer, casualPlayer, captainPlayer, veteranPlayer),
            startingLineupIds = listOf(modelProPlayer.id, captainPlayer.id, veteranPlayer.id),
            captainPlayerId = captainPlayer.id
        )
    }

    @Test
    fun testContextualTopicsGeneratedBasedOnPlayerCircumstances() {
        val rel = PlayerRelationship(playerId = modelProPlayer.id)

        // Model Pro (in form starter): check topics
        val inFormPlayer = modelProPlayer.copy(formRating = 7.8f)
        val starterTopics = PlayerInteractionEngine.getAvailableTopics(
            player = inFormPlayer,
            club = testClub,
            relationship = rel,
            currentMatchday = 1,
            seasonYear = 2026
        )

        assertTrue("In-form player should have praise topic", starterTopics.any { it.category == InteractionCategory.PRAISE_CRITICISM })

        // Veteran player (age >= 33): retirement topic must be present
        val veteranTopics = PlayerInteractionEngine.getAvailableTopics(
            player = veteranPlayer,
            club = testClub,
            relationship = rel,
            currentMatchday = 1,
            seasonYear = 2026
        )
        assertTrue("Veteran should have retirement topic", veteranTopics.any { it.category == InteractionCategory.RETIREMENT_CAREER })

        // Captain player: captaincy & leadership topic must be present
        val captainTopics = PlayerInteractionEngine.getAvailableTopics(
            player = captainPlayer,
            club = testClub,
            relationship = rel,
            currentMatchday = 1,
            seasonYear = 2026
        )
        assertTrue("Captain should have captaincy topic", captainTopics.any { it.category == InteractionCategory.CAPTAINCY_LEADERSHIP })

        // Injured player: injury & rehabilitation topic must be present
        val injuredPlayer = modelProPlayer.copy(
            injury = PlayerInjury(
                isInjured = true,
                injuryName = "Hamstring Strain",
                weeksRemaining = 3
            )
        )
        val injuredTopics = PlayerInteractionEngine.getAvailableTopics(
            player = injuredPlayer,
            club = testClub,
            relationship = rel,
            currentMatchday = 1,
            seasonYear = 2026
        )
        assertTrue("Injured player should have injuries topic", injuredTopics.any { it.category == InteractionCategory.INJURY_REHAB })
    }

    @Test
    fun testPersonalityInfluencesInteractionReactions() {
        val topics = PlayerInteractionEngine.getAvailableTopics(
            player = modelProPlayer,
            club = testClub,
            relationship = PlayerRelationship(playerId = modelProPlayer.id),
            currentMatchday = 1,
            seasonYear = 2026
        )

        val trainTopic = topics.first { it.category == InteractionCategory.TRAINING_DEVELOPMENT }
        val demandingOpt = trainTopic.options.first { it.tone == DialogueTone.DEMANDING }

        // Model Pro reaction
        val modelProRel = PlayerRelationship(playerId = modelProPlayer.id, trustScore = 60)
        val modelProRes = PlayerInteractionEngine.resolveInteraction(
            player = modelProPlayer,
            club = testClub,
            currentRelationship = modelProRel,
            topic = trainTopic,
            chosenOption = demandingOpt,
            currentMatchday = 1,
            seasonYear = 2026
        )

        // Casual reaction
        val casualRel = PlayerRelationship(playerId = casualPlayer.id, trustScore = 60)
        val casualRes = PlayerInteractionEngine.resolveInteraction(
            player = casualPlayer,
            club = testClub,
            currentRelationship = casualRel,
            topic = trainTopic,
            chosenOption = demandingOpt,
            currentMatchday = 1,
            seasonYear = 2026
        )

        assertTrue(
            "Model Professional (${modelProRes.updatedRelationship.trustScore}) should handle tough feedback better than Casual (${casualRes.updatedRelationship.trustScore})",
            modelProRes.updatedRelationship.trustScore >= casualRes.updatedRelationship.trustScore
        )
    }

    @Test
    fun testPromiseTrackingAndFulfillment() {
        val playingTimePromise = PlayerPromise(
            id = "prom_1",
            playerId = modelProPlayer.id,
            playerName = modelProPlayer.name,
            type = PromiseType.MORE_PLAYING_TIME,
            description = "Start in 3 matches",
            createdMatchday = 1,
            deadlineMatchday = 6,
            targetCount = 3,
            currentCount = 3,
            status = PromiseStatus.ACTIVE
        )

        val rel = PlayerRelationship(playerId = modelProPlayer.id, trustScore = 60)
        val result = PlayerInteractionEngine.evaluatePromises(
            promises = listOf(playingTimePromise),
            club = testClub,
            currentMatchday = 6,
            currentRelationships = mapOf(modelProPlayer.id to rel)
        )

        assertEquals(PromiseStatus.FULFILLED, result.updatedPromises.first().status)
        val updatedRel = result.updatedRelationships[modelProPlayer.id]
        assertNotNull(updatedRel)
        assertTrue("Trust should increase when promise is fulfilled", updatedRel!!.trustScore > 60)
        assertEquals(1, updatedRel.fulfilledPromisesCount)
        assertEquals(0, updatedRel.brokenPromisesCount)
    }

    @Test
    fun testPromiseBrokenDamagesTrustAndMorale() {
        val brokenPromise = PlayerPromise(
            id = "prom_broken",
            playerId = ambitiousPlayer.id,
            playerName = ambitiousPlayer.name,
            type = PromiseType.NEW_CONTRACT,
            description = "Offer new contract",
            createdMatchday = 1,
            deadlineMatchday = 5,
            status = PromiseStatus.ACTIVE
        )

        val rel = PlayerRelationship(playerId = ambitiousPlayer.id, trustScore = 65)
        val result = PlayerInteractionEngine.evaluatePromises(
            promises = listOf(brokenPromise),
            club = testClub,
            currentMatchday = 5,
            currentRelationships = mapOf(ambitiousPlayer.id to rel)
        )

        assertEquals(PromiseStatus.BROKEN, result.updatedPromises.first().status)
        val updatedRel = result.updatedRelationships[ambitiousPlayer.id]
        assertNotNull(updatedRel)
        assertTrue("Trust should decrease when promise is broken", updatedRel!!.trustScore < 65)
        assertEquals(1, updatedRel.brokenPromisesCount)
        assertTrue("Broken promise notification should be recorded", result.notifications.any { it.contains("Promise Broken", ignoreCase = true) })
    }

    @Test
    fun testPlayerInitiatedRequestsGeneration() {
        // Ambitious player is a star player but benched (not in startingLineupIds)
        val rels = mapOf(ambitiousPlayer.id to PlayerRelationship(playerId = ambitiousPlayer.id, trustScore = 45))

        val requests = PlayerInteractionEngine.checkAndGeneratePlayerRequests(
            club = testClub,
            currentMatchday = 4,
            activePromises = emptyList(),
            relationships = rels,
            existingRequests = emptyList()
        )

        assertTrue(
            "Benched star player should generate playing time or squad role request",
            requests.any { it.playerId == ambitiousPlayer.id }
        )
    }

    @Test
    fun testCaptainLeadershipBonusToDressingRoomAtmosphere() {
        // High trust captain
        val highTrustRels = mapOf(
            captainPlayer.id to PlayerRelationship(playerId = captainPlayer.id, trustScore = 85)
        )
        val atmosphereHigh = PlayerInteractionEngine.calculateDressingRoomAtmosphere(
            club = testClub,
            relationships = highTrustRels
        )

        // Low trust captain
        val lowTrustRels = mapOf(
            captainPlayer.id to PlayerRelationship(playerId = captainPlayer.id, trustScore = 30)
        )
        val atmosphereLow = PlayerInteractionEngine.calculateDressingRoomAtmosphere(
            club = testClub,
            relationships = lowTrustRels
        )

        assertTrue(
            "High trust captain should produce higher harmony (${atmosphereHigh.harmonyScore}) than low trust captain (${atmosphereLow.harmonyScore})",
            atmosphereHigh.harmonyScore > atmosphereLow.harmonyScore
        )
    }

    @Test
    fun testSavePersistenceOfRelationshipsAndInteractionHistory() {
        val rel = PlayerRelationship(
            playerId = modelProPlayer.id,
            trustScore = 78,
            relationshipLevel = 80,
            fulfilledPromisesCount = 2,
            brokenPromisesCount = 0
        )
        val record = PlayerInteractionRecord(
            id = "rec_test_1",
            playerId = modelProPlayer.id,
            playerName = modelProPlayer.name,
            matchday = 3,
            seasonYear = 2026,
            topicTitle = "Praise Recent Consistency",
            managerChoiceText = "Great work lately.",
            playerResponseText = "Thank you, gaffer.",
            outcomeSummary = "Morale and trust increased",
            relationshipDelta = 4,
            moraleDelta = 6
        )

        val gameState = GameState(
            userClubId = testClub.id,
            clubs = listOf(testClub),
            fixtures = emptyList(),
            currentMatchday = 4,
            seasonYear = 2026,
            playerRelationships = mapOf(modelProPlayer.id to rel),
            playerInteractionHistory = listOf(record)
        )

        val repo = LocalSaveRepository(getContext())
        repo.saveGameState(gameState)

        val loaded = repo.loadGameState()
        assertNotNull(loaded)
        assertTrue("Player relationships must be preserved", loaded!!.playerRelationships.containsKey(modelProPlayer.id))
        assertEquals(78, loaded.playerRelationships[modelProPlayer.id]?.trustScore)
        assertEquals(80, loaded.playerRelationships[modelProPlayer.id]?.relationshipLevel)
        assertEquals(1, loaded.playerInteractionHistory.size)
        assertEquals("rec_test_1", loaded.playerInteractionHistory.first().id)
        assertEquals("Praise Recent Consistency", loaded.playerInteractionHistory.first().topicTitle)
    }
}
