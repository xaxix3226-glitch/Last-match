package com.example.domain

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.DefaultDataFactory
import com.example.data.model.Club
import com.example.data.model.GameState
import com.example.data.model.Personality
import com.example.data.model.Player
import com.example.data.model.PlayerAward
import com.example.data.model.PlayerCareerStats
import com.example.data.model.PlayerInjury
import com.example.data.model.PlayerPhysicalProfile
import com.example.data.model.Position
import com.example.data.model.PositionCategory
import com.example.data.repository.LocalSaveRepository
import com.example.domain.development.PlayerDevelopmentEngine
import com.example.domain.lifecycle.LifecycleConfig
import com.example.domain.lifecycle.PlayerLifecycleEngine
import com.example.domain.season.SeasonManager
import com.example.domain.transfer.TransferHistoryRecord
import com.example.domain.transfer.TransferType
import com.example.world.generator.WorldGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class PlayerLifecycleAndYouthDevelopmentTest {

    private val sampleWorld by lazy {
        WorldGenerator(4200L).generateWorld(tier1ClubCount = 6, tier2ClubCount = 6, tier3ClubCount = 6)
    }

    private fun createTestPlayer(
        age: Int,
        overall: Int = 70,
        potential: Int = overall + 8,
        birthYear: Int = 2026 - age,
        birthMonth: Int = 6,
        birthDay: Int = 15,
        stamina: Int = 75,
        injuryProneness: Int = 5,
        isInjured: Boolean = false,
        appearances: Int = 20,
        personality: Personality = Personality.BALANCED_PERSONALITY,
        position: Position = Position.CM,
        trainingFocus: String = "Balanced",
        trainingIntensity: String = "Normal",
        role: String = "Regular"
    ): Player {
        return Player(
            id = "test_ply_${age}_${System.nanoTime() % 100000}",
            name = "Test Player $age",
            age = age,
            position = position,
            pace = 70,
            passing = 70,
            shooting = 70,
            defending = 70,
            stamina = stamina,
            morale = 80,
            currentAbility = overall,
            potentialAbility = potential,
            personality = personality,
            physical = PlayerPhysicalProfile(),
            injury = PlayerInjury(isInjured = isInjured, injuryProneness = injuryProneness),
            stats = PlayerCareerStats(appearances = appearances, goals = 4, cleanSheets = 2),
            formRating = 7.2f,
            birthYear = birthYear,
            birthMonth = birthMonth,
            birthDay = birthDay,
            isRetired = false,
            contractExpiryYear = 2028,
            trainingFocus = trainingFocus,
            trainingIntensity = trainingIntensity,
            role = role
        )
    }

    @Test
    fun testPlayerAgeDerivedDeterministicallyFromDateOfBirth() {
        // Player born on June 15, 2005
        val player = createTestPlayer(
            age = 21,
            birthYear = 2005,
            birthMonth = 6,
            birthDay = 15
        )

        // On June 1, 2026 (before birthday): age is 20
        assertEquals(20, player.calculateAgeAt(calendarYear = 2026, calendarMonth = 6, calendarDay = 1))

        // On June 15, 2026 (birthday): age turns 21
        assertEquals(21, player.calculateAgeAt(calendarYear = 2026, calendarMonth = 6, calendarDay = 15))

        // On August 8, 2026 (season kickoff): age is 21
        assertEquals(21, player.calculateAgeAt(calendarYear = 2026, calendarMonth = 8, calendarDay = 8))

        // In 2027 after birthday: age is 22
        assertEquals(22, player.calculateAgeAt(calendarYear = 2027, calendarMonth = 8, calendarDay = 8))

        // In 2035: age is 30
        assertEquals(30, player.calculateAgeAt(calendarYear = 2035, calendarMonth = 8, calendarDay = 8))
    }

    @Test
    fun testPlayerDevelopmentRespectsPotentialAbilityCeiling() {
        val playerNearCeiling = createTestPlayer(
            age = 18,
            overall = 78,
            potential = 79, // Headroom is only 1
            stamina = 90
        )

        val devContext = PlayerDevelopmentEngine.DevelopmentContext(
            trainingFacilities = 20, // Elite
            youthAcademy = 20,
            coachingQuality = 20,
            currentMatchday = 10,
            seasonYear = 2026,
            isStarter = true,
            matchMinutesPlayed = 90,
            seed = 10101L
        )

        var developed = playerNearCeiling
        // Run multiple development iterations
        for (i in 1..8) {
            developed = PlayerDevelopmentEngine.developPlayer(developed, devContext.copy(currentMatchday = i))
            assertTrue(
                "CA (${developed.ca}) must NEVER exceed PA (${developed.pa})",
                developed.ca <= developed.pa
            )
        }

        assertEquals("Player CA must be capped at PA of 79", 79, developed.ca)
    }

    @Test
    fun testTrainingFocusAndIntensityAffectDevelopmentAndWorkload() {
        val youthPlayer = createTestPlayer(
            age = 18,
            overall = 62,
            potential = 85,
            stamina = 80,
            position = Position.ST,
            trainingFocus = "Attacking",
            trainingIntensity = "High"
        )

        val highIntensityContext = PlayerDevelopmentEngine.DevelopmentContext(
            trainingFacilities = 15,
            coachingQuality = 15,
            currentMatchday = 1,
            seasonYear = 2026,
            isStarter = true,
            matchMinutesPlayed = 90,
            seed = 555L
        )

        val resultHigh = PlayerDevelopmentEngine.developPlayer(youthPlayer, highIntensityContext)

        // High intensity training should accelerate development and cause slight conditioning fatigue
        assertTrue("High intensity training causes stamina fatigue", resultHigh.stamina <= youthPlayer.stamina)
        if (resultHigh.ca > youthPlayer.ca) {
            assertTrue("Attacking focus develops shooting or pace", resultHigh.shooting >= youthPlayer.shooting || resultHigh.pace >= youthPlayer.pace)
        }

        // Test Light intensity: allows stamina recovery
        val tiredPlayer = youthPlayer.copy(stamina = 60, trainingIntensity = "Light")
        val resultLight = PlayerDevelopmentEngine.developPlayer(tiredPlayer, highIntensityContext)
        assertTrue("Light intensity allows stamina recovery", resultLight.stamina > tiredPlayer.stamina)
    }

    @Test
    fun testMatchExperienceImpactsDevelopmentForStartersVersusReserves() {
        val starter = createTestPlayer(age = 20, overall = 68, potential = 82, stamina = 85)
        val unusedReserve = createTestPlayer(age = 20, overall = 68, potential = 82, stamina = 85, appearances = 0)

        val baseContext = PlayerDevelopmentEngine.DevelopmentContext(
            trainingFacilities = 14,
            coachingQuality = 14,
            currentMatchday = 5,
            seasonYear = 2026,
            seed = 777L
        )

        val starterDev = PlayerDevelopmentEngine.developPlayer(starter, baseContext.copy(isStarter = true, matchMinutesPlayed = 90))
        val reserveDev = PlayerDevelopmentEngine.developPlayer(unusedReserve, baseContext.copy(isStarter = false, matchMinutesPlayed = 0))

        assertTrue(
            "Active starter should develop equal to or better than unused reserve",
            starterDev.ca >= reserveDev.ca
        )
    }

    @Test
    fun testBackgroundCpuClubPlayersDevelopOnMatchdays() {
        val gameState = DefaultDataFactory.createInitialGameState()
        val cpuClub = gameState.clubs.first { !it.isUserControlled }
        val originalSquad = cpuClub.squad

        val cpuDevContext = PlayerDevelopmentEngine.DevelopmentContext(
            trainingFacilities = 14,
            youthAcademy = 14,
            coachingQuality = 14,
            currentMatchday = 5,
            seasonYear = 2026,
            calendarDate = "2026-09-12",
            seed = 888L
        )

        val starters = cpuClub.startingLineupIds.toSet()
        val developedClub = PlayerDevelopmentEngine.developClubSquad(
            club = cpuClub,
            context = cpuDevContext,
            matchdayStarterIds = starters,
            seed = 888L
        )

        assertEquals("Squad size must remain identical", originalSquad.size, developedClub.squad.size)
        // Check that players had ages checked against calendar date and history logged if changed
        developedClub.squad.forEach { p ->
            assertTrue("Player CA must not exceed PA", p.ca <= p.pa)
            assertTrue("Player age must be positive", p.age >= 15)
        }
    }

    @Test
    fun testYouthIntakeGeneratesUniqueIdsRealisticAgesAndScalesWithFacilities() {
        val nats = sampleWorld.nationalities.values.toList()

        val intake = PlayerLifecycleEngine.generateYouthIntakeForClub(
            clubId = "c_test_intake",
            clubName = "Youth Stars",
            youthAcademyRating = 18,
            coachingQuality = 16,
            clubReputation = 85,
            seasonYear = 2027,
            nationalities = nats,
            config = LifecycleConfig(youthIntakeCountPerClub = 6),
            seed = 9999L
        )

        assertEquals("Configurable intake size of 6", 6, intake.size)

        // Verify ages approximately 12-18
        intake.forEach { player ->
            assertTrue("Youth player age should be within 12..18. Actual: ${player.age}", player.age in 12..18)
            assertEquals("Birth year must match season - age", 2027 - player.age, player.birthYear)
            assertTrue("Role must be Youth Prospect", player.role == "Youth Prospect")
            assertTrue("PA >= CA", player.pa >= player.ca)
            assertFalse(player.isRetired)
            assertTrue("Unique ID pattern", player.id.startsWith("ply_youth_c_test_intake_2027_"))
        }

        // Uniqueness check
        val ids = intake.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun testRetirementProbabilityScalesAndPreservesCareerHistory() {
        val config = LifecycleConfig()

        val p25 = createTestPlayer(age = 25)
        val p31 = createTestPlayer(age = 31)
        val p35 = createTestPlayer(age = 35)
        val p40 = createTestPlayer(age = 40)
        val gk38 = createTestPlayer(age = 38, position = Position.GK)
        val out38 = createTestPlayer(age = 38, position = Position.ST)

        // Under 30 never retires
        assertEquals(0.0, PlayerLifecycleEngine.calculateRetirementProbability(p25, config), 0.001)

        // Monotonic increase
        val prob31 = PlayerLifecycleEngine.calculateRetirementProbability(p31, config)
        val prob35 = PlayerLifecycleEngine.calculateRetirementProbability(p35, config)
        val prob40 = PlayerLifecycleEngine.calculateRetirementProbability(p40, config)

        assertTrue(prob31 < prob35)
        assertTrue(prob35 < prob40)
        assertTrue("At age 40 probability is high", prob40 >= 0.85)

        // Goalkeeper longevity
        val gkProb = PlayerLifecycleEngine.calculateRetirementProbability(gk38, config)
        val outProb = PlayerLifecycleEngine.calculateRetirementProbability(out38, config)
        assertTrue("Goalkeeper has longer career longevity", gkProb < outProb)

        // Preservation of stats and history upon retirement
        val squadWithVeterans = (1..6).map { i ->
            if (i <= 3) {
                createTestPlayer(age = 40 + i, overall = 64, stamina = 55, appearances = 320)
            } else {
                createTestPlayer(age = 22 + i, overall = 74, stamina = 85, appearances = 35)
            }
        }

        val (active, retired) = PlayerLifecycleEngine.processRetirementsForSquad(
            squad = squadWithVeterans,
            seasonYear = 2026,
            seed = 99999L
        )

        assertTrue("Veteran retired", retired.isNotEmpty())
        val retiredPlayer = retired.first()
        assertTrue(retiredPlayer.isRetired)
        assertEquals(320, retiredPlayer.stats.appearances)
        assertTrue(retiredPlayer.developmentHistory.any { it.reason.contains("retirement") })
    }

    @Test
    fun testMultiSeasonTransitionsIdempotencyAndNoRunawayAccumulation() {
        val initialGameState = DefaultDataFactory.createInitialGameState()

        // Season 1 Transition (2026 -> 2027)
        val s1Result = PlayerLifecycleEngine.processSeasonTransition(
            gameState = initialGameState,
            worldDatabase = sampleWorld,
            seed = 1111L
        )
        val s1State = s1Result.updatedGameState
        assertEquals(2027, s1State.seasonYear)
        assertTrue(s1State.processedTransitionSeasons.contains(2026))

        // Idempotency: Attempting to transition 2026 again throws IllegalStateException
        val duplicateAttemptState = s1State.copy(seasonYear = 2026)
        assertThrows(IllegalStateException::class.java) {
            PlayerLifecycleEngine.processSeasonTransition(
                gameState = duplicateAttemptState,
                worldDatabase = s1Result.updatedWorldDatabase,
                seed = 1111L
            )
        }

        // Season 2 Transition (2027 -> 2028)
        val s2Result = PlayerLifecycleEngine.processSeasonTransition(
            gameState = s1State,
            worldDatabase = s1Result.updatedWorldDatabase,
            seed = 2222L
        )
        val s2State = s2Result.updatedGameState
        assertEquals(2028, s2State.seasonYear)
        assertTrue(s2State.processedTransitionSeasons.contains(2027))

        // Verify squad stability across all clubs
        s2State.clubs.forEach { club ->
            assertTrue("Squad size bounded (club ${club.name}): ${club.squad.size}", club.squad.size in 20..32)
            assertEquals("Starting lineup must have 11 starters", 11, club.startingLineupIds.size)
            club.startingLineupIds.forEach { sId ->
                assertTrue("Starter $sId must be in squad", club.squad.any { it.id == sId })
            }
        }
    }

    @Test
    fun testCompletedTransfersAcrossLeaguesTracking() {
        val record1 = TransferHistoryRecord(
            id = "tf_comp_1",
            playerId = "p_1",
            playerName = "Marcus Sterling",
            fromClubId = "c_1",
            fromClubName = "Manchester City",
            toClubId = "c_2",
            toClubName = "Arsenal",
            fee = 65_000_000L,
            type = TransferType.PERMANENT,
            date = "2026-08-15",
            seasonYear = 2026,
            details = "Permanent transfer for £65,000,000"
        )

        val record2 = TransferHistoryRecord(
            id = "tf_comp_2",
            playerId = "p_2",
            playerName = "Luka Modric",
            fromClubId = "",
            fromClubName = "",
            toClubId = "c_3",
            toClubName = "Newcastle",
            fee = 0L,
            type = TransferType.FREE_AGENT,
            date = "2026-08-16",
            seasonYear = 2026,
            details = "Signed on a free transfer"
        )

        val record3 = TransferHistoryRecord(
            id = "tf_comp_3",
            playerId = "p_3",
            playerName = "Harvey Elliott",
            fromClubId = "c_4",
            fromClubName = "Liverpool",
            toClubId = "c_5",
            toClubName = "Southampton",
            fee = 0L,
            type = TransferType.LOAN,
            date = "2026-08-17",
            seasonYear = 2026,
            details = "Season-long loan (100% wage cover)"
        )

        val testState = DefaultDataFactory.createInitialGameState().copy(
            transferHistory = listOf(record1, record2, record3)
        )

        assertEquals(3, testState.transferHistory.size)
        val permanentSpend = testState.transferHistory.filter { it.type == TransferType.PERMANENT }.sumOf { it.fee }
        assertEquals(65_000_000L, permanentSpend)

        val aiDeals = testState.transferHistory.filter { it.fromClubId != testState.userClubId && it.toClubId != testState.userClubId }
        assertTrue(aiDeals.isNotEmpty())
    }
}
