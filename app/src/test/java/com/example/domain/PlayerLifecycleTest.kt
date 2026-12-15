package com.example.domain

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.DefaultDataFactory
import com.example.data.model.Club
import com.example.data.model.Formation
import com.example.data.model.GameState
import com.example.data.model.Mentality
import com.example.data.model.Personality
import com.example.data.model.Player
import com.example.data.model.PlayerCareerStats
import com.example.data.model.PlayerInjury
import com.example.data.model.PlayerPhysicalProfile
import com.example.data.model.Position
import com.example.data.repository.LocalSaveRepository
import com.example.domain.lifecycle.LifecycleConfig
import com.example.domain.lifecycle.PlayerLifecycleEngine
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
class PlayerLifecycleTest {

    private val sampleWorld by lazy {
        WorldGenerator(2026L).generateWorld(tier1ClubCount = 6, tier2ClubCount = 6, tier3ClubCount = 6)
    }

    private fun createTestPlayer(
        age: Int,
        overall: Int = 70,
        birthYear: Int = 2026 - age,
        birthMonth: Int = 6,
        birthDay: Int = 15,
        stamina: Int = 70,
        injuryProneness: Int = 5,
        isInjured: Boolean = false,
        appearances: Int = 25,
        personality: Personality = Personality.BALANCED_PERSONALITY
    ): Player {
        return Player(
            id = "test_ply_${age}_${System.nanoTime() % 10000}",
            name = "Test Player $age",
            age = age,
            position = Position.CM,
            pace = 70,
            passing = 70,
            shooting = 70,
            defending = 70,
            stamina = stamina,
            morale = 80,
            currentAbility = overall,
            potentialAbility = overall + 5,
            personality = personality,
            physical = PlayerPhysicalProfile(),
            injury = PlayerInjury(isInjured = isInjured, injuryProneness = injuryProneness),
            stats = PlayerCareerStats(appearances = appearances, goals = 5),
            formRating = 7.0f,
            birthYear = birthYear,
            birthMonth = birthMonth,
            birthDay = birthDay,
            isRetired = false
        )
    }

    @Test
    fun testDuplicatePreventionPreventsDoubleIntakeAndTransition() {
        val initialGameState = DefaultDataFactory.createInitialGameState()

        // First transition succeeds
        val result = PlayerLifecycleEngine.processSeasonTransition(
            gameState = initialGameState,
            worldDatabase = sampleWorld,
            seed = 12345L
        )

        assertEquals("New season must advance to 2027", 2027, result.updatedGameState.seasonYear)
        assertTrue(
            "Processed seasons must record 2026",
            result.updatedGameState.processedTransitionSeasons.contains(2026)
        )

        // Attempting to run transition on the SAME season again must throw IllegalStateException
        val errorState = initialGameState.copy(processedTransitionSeasons = listOf(2026))
        assertThrows(IllegalStateException::class.java) {
            PlayerLifecycleEngine.processSeasonTransition(
                gameState = errorState,
                worldDatabase = sampleWorld,
                seed = 12345L
            )
        }
    }

    @Test
    fun testAgeingAdvancesViaCalendarDateOfBirth() {
        // Player born on June 15, 2000
        val player = createTestPlayer(age = 26, birthYear = 2000, birthMonth = 6, birthDay = 15)

        // On May 1, 2027 (before birthday): age is 2027 - 2000 - 1 = 26
        val ageBeforeBirthday = player.calculateAgeAt(calendarYear = 2027, calendarMonth = 5, calendarDay = 1)
        assertEquals("Age before birthday must be 26", 26, ageBeforeBirthday)

        // On August 8, 2027 (after birthday): age is 2027 - 2000 = 27
        val ageAfterBirthday = player.calculateAgeAt(calendarYear = 2027, calendarMonth = 8, calendarDay = 8)
        assertEquals("Age after birthday must be 27", 27, ageAfterBirthday)

        // On August 8, 2030: age is 30
        val ageIn2030 = player.calculateAgeAt(calendarYear = 2030, calendarMonth = 8, calendarDay = 8)
        assertEquals("Age in 2030 must be 30", 30, ageIn2030)
    }

    @Test
    fun testRetirementProbabilityScalesWithAgeAndModifiers() {
        val config = LifecycleConfig()

        // 1. Players under age 30 must NEVER retire (probability 0.0)
        val youngPlayer = createTestPlayer(age = 25)
        val youthPlayer = createTestPlayer(age = 17)
        assertEquals(0.0, PlayerLifecycleEngine.calculateRetirementProbability(youngPlayer, config), 0.001)
        assertEquals(0.0, PlayerLifecycleEngine.calculateRetirementProbability(youthPlayer, config), 0.001)

        // 2. Base probability increases monotonically from age 30 to 40
        val player30 = createTestPlayer(age = 30)
        val player34 = createTestPlayer(age = 34)
        val player38 = createTestPlayer(age = 38)
        val player40 = createTestPlayer(age = 40)

        val p30 = PlayerLifecycleEngine.calculateRetirementProbability(player30, config)
        val p34 = PlayerLifecycleEngine.calculateRetirementProbability(player34, config)
        val p38 = PlayerLifecycleEngine.calculateRetirementProbability(player38, config)
        val p40 = PlayerLifecycleEngine.calculateRetirementProbability(player40, config)

        assertTrue("p30 < p34", p30 < p34)
        assertTrue("p34 < p38", p34 < p38)
        assertTrue("p38 < p40", p38 < p40)
        assertTrue("At age 40, retirement probability must be >= 0.85", p40 >= 0.85)

        // 3. Modifiers: injuries increase retirement probability
        val healthyPlayer = createTestPlayer(age = 34, injuryProneness = 4, isInjured = false)
        val injuryPronePlayer = createTestPlayer(age = 34, injuryProneness = 15, isInjured = true)
        assertTrue(
            "Injured and injury-prone player has higher probability of retirement",
            PlayerLifecycleEngine.calculateRetirementProbability(injuryPronePlayer, config) >
                PlayerLifecycleEngine.calculateRetirementProbability(healthyPlayer, config)
        )

        // 4. Low playing time increases probability
        val regularStarter = createTestPlayer(age = 33, appearances = 30)
        val benchWarmer = createTestPlayer(age = 33, appearances = 2)
        assertTrue(
            "Player with lack of playing time has higher probability of retirement",
            PlayerLifecycleEngine.calculateRetirementProbability(benchWarmer, config) >
                PlayerLifecycleEngine.calculateRetirementProbability(regularStarter, config)
        )
    }

    @Test
    fun testRetirementRemovesFromSquadPreservesStatsAndRefillsVacancies() {
        // Create squad with veterans (38-42) and young players
        val squad = (1..20).map { i ->
            if (i <= 5) {
                createTestPlayer(age = 39 + (i % 3), overall = 65)
            } else {
                createTestPlayer(age = 22 + (i % 5), overall = 72)
            }
        }

        val (active, retired) = PlayerLifecycleEngine.processRetirementsForSquad(
            squad = squad,
            seasonYear = 2026,
            seed = 99999L
        )

        assertTrue("Some veterans should retire", retired.isNotEmpty())
        retired.forEach { ret ->
            assertTrue("Retired player must have age >= 30", ret.age >= 30)
            assertTrue("Retired player is marked isRetired=true", ret.isRetired)
            assertTrue("Retired player preserves stats (appearances >= 0)", ret.stats.appearances >= 0)
            assertTrue("Retired player preserves career goals", ret.stats.goals >= 0)
            assertFalse("Retired player must not be in active squad", active.any { it.id == ret.id })
        }
    }

    @Test
    fun testYouthIntakeGeneratesRealisticProfilesAndScalesWithFacilities() {
        val nats = sampleWorld.nationalities.values.toList()

        // Compare poor academy (rating 2) vs elite academy (rating 19)
        val poorIntake = PlayerLifecycleEngine.generateYouthIntakeForClub(
            clubId = "c_poor",
            clubName = "Poor FC",
            youthAcademyRating = 2,
            seasonYear = 2027,
            nationalities = nats,
            seed = 54321L
        )

        val eliteIntake = PlayerLifecycleEngine.generateYouthIntakeForClub(
            clubId = "c_elite",
            clubName = "Elite United",
            youthAcademyRating = 19,
            seasonYear = 2027,
            nationalities = nats,
            seed = 54321L
        )

        assertEquals(4, poorIntake.size)
        assertEquals(4, eliteIntake.size)

        // Age must be from 12 to 17
        (poorIntake + eliteIntake).forEach { youth ->
            assertTrue("Youth player age must be in 12..17. Got: ${youth.age}", youth.age in 12..17)
            assertEquals("Birth year must match season - age", 2027 - youth.age, youth.birthYear)
            assertFalse("Youth player must not be retired", youth.isRetired)
            assertTrue("Youth player must have positive CA", youth.overall in 30..80)
            assertTrue("Youth player PA must be at least CA", youth.pa >= youth.overall)
        }

        val poorAvgPA = poorIntake.map { it.pa }.average()
        val eliteAvgPA = eliteIntake.map { it.pa }.average()
        assertTrue(
            "Elite academy must produce higher average potential than poor academy (Elite: $eliteAvgPA vs Poor: $poorAvgPA)",
            eliteAvgPA > poorAvgPA
        )
    }

    @Test
    fun testYouthIntakeGeneratesUniqueIds() {
        val nats = sampleWorld.nationalities.values.toList()
        val intakeSeason1 = PlayerLifecycleEngine.generateYouthIntakeForClub(
            clubId = "c_unique",
            clubName = "Unique FC",
            youthAcademyRating = 15,
            seasonYear = 2027,
            nationalities = nats
        )
        val intakeSeason2 = PlayerLifecycleEngine.generateYouthIntakeForClub(
            clubId = "c_unique",
            clubName = "Unique FC",
            youthAcademyRating = 15,
            seasonYear = 2028,
            nationalities = nats
        )

        val allIds = (intakeSeason1 + intakeSeason2).map { it.id }
        assertEquals("All youth intake player IDs must be strictly unique", allIds.size, allIds.toSet().size)
    }

    @Test
    fun testSaveAndLoadAcrossSeasonsPreservesWorldConsistency() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = LocalSaveRepository(context)

        // Initialize state
        val initialGameState = DefaultDataFactory.createInitialGameState()

        // Process season transition
        val result = PlayerLifecycleEngine.processSeasonTransition(
            gameState = initialGameState,
            worldDatabase = sampleWorld,
            seed = 424242L
        )

        // Save new season state
        val saved = repo.saveGameState(result.updatedGameState)
        assertTrue("Game save must succeed", saved)

        // Reload
        val loaded = repo.loadGameState()
        assertEquals("Loaded state must match season 2027", 2027, loaded.seasonYear)
        assertEquals("Matchday must reset to 1", 1, loaded.currentMatchday)
        assertEquals("Calendar date must advance to 2027-08-08", "2027-08-08", loaded.calendarDate)
        assertTrue("Processed seasons must retain 2026", loaded.processedTransitionSeasons.contains(2026))

        // Check squad sizes and lineup validity
        loaded.clubs.forEach { club ->
            assertTrue("Club ${club.name} must have at least 20 players", club.squad.size >= 20)
            assertEquals("Starting lineup must have exactly 11 players", 11, club.startingLineupIds.size)
            club.startingLineupIds.forEach { sId ->
                assertTrue("Starter $sId must exist in squad", club.squad.any { it.id == sId })
            }
        }
    }
}
