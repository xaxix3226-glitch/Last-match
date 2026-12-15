package com.example.domain

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.PlayerEntity
import com.example.data.model.Club
import com.example.data.model.Formation
import com.example.data.model.MatchEvent
import com.example.data.model.MatchEventType
import com.example.data.model.MatchResult
import com.example.data.model.MatchStats
import com.example.data.model.Mentality
import com.example.data.model.Player
import com.example.data.model.Position
import com.example.domain.service.PlayerFatigueService
import com.example.domain.tactics.PlayerRole
import com.example.domain.tactics.RoleSuitabilityCalculator
import com.example.domain.tactics.TeamTactics
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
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
class PlayerFatigueServiceTest {

    private lateinit var database: AppDatabase
    private lateinit var fatigueService: PlayerFatigueService

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        fatigueService = PlayerFatigueService(database.playerDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun createTestPlayer(id: String, name: String, position: Position, stamina: Int, ca: Int = 75): Player {
        return Player(
            id = id,
            name = name,
            age = 24,
            position = position,
            pace = 75,
            passing = 75,
            shooting = 75,
            defending = 75,
            stamina = stamina,
            morale = 75,
            currentAbility = ca,
            potentialAbility = 85,
            weeklyWage = 30000L
        )
    }

    private fun createTestClub(id: String, name: String, players: List<Player>): Club {
        return Club(
            id = id,
            name = name,
            shortName = name.take(3).uppercase(),
            primaryColor = 0xFF1E3A8AL,
            secondaryColor = 0xFFFFFFFFL,
            reputation = 80,
            formation = Formation.F_4_4_2,
            mentality = Mentality.BALANCED,
            tactics = TeamTactics(pressingIntensity = "High Press", tempo = "Standard"),
            squad = players,
            startingLineupIds = players.take(11).map { it.id },
            substituteIds = players.drop(11).take(5).map { it.id },
            balance = 50_000_000L,
            transferBudget = 30_000_000L,
            weeklyWageBudget = 500_000L
        )
    }

    @Test
    fun testPlayerEntityWithStaminaAndFatigue() = runTest {
        val player = createTestPlayer("p_1", "Marcus Rashford", Position.ST, stamina = 88)
        val entity = PlayerEntity.fromPlayer(player, "club_1", currentFatigue = 15.0f)

        assertEquals("p_1", entity.id)
        assertEquals(88, entity.stamina)
        assertEquals(15.0f, entity.fatigue, 0.01f)
        assertEquals(85, entity.conditionPercentage)
        assertEquals(false, entity.isExhausted)

        database.playerDao().insertPlayer(entity)
        val fetched = database.playerDao().getPlayerById("p_1")
        assertNotNull(fetched)
        assertEquals(88, fetched?.stamina)
        assertEquals(15.0f, fetched?.fatigue ?: 0f, 0.01f)
    }

    @Test
    fun testStaminaImpactOnMatchFatigueCalculation() {
        // Higher stamina should accumulate significantly less fatigue
        val highStaminaFatigue = fatigueService.calculateMatchFatigue(
            minutesPlayed = 90,
            stamina = 95,
            pressingIntensity = "Mid Block",
            tempo = "Standard"
        )

        val lowStaminaFatigue = fatigueService.calculateMatchFatigue(
            minutesPlayed = 90,
            stamina = 45,
            pressingIntensity = "Mid Block",
            tempo = "Standard"
        )

        assertTrue(
            "High stamina player ($highStaminaFatigue) must accumulate less fatigue than low stamina player ($lowStaminaFatigue)",
            highStaminaFatigue < lowStaminaFatigue
        )

        // Gegenpress tactical instruction should increase fatigue compared to Low Block
        val gegenpressFatigue = fatigueService.calculateMatchFatigue(
            minutesPlayed = 90,
            stamina = 70,
            pressingIntensity = "Gegenpress",
            tempo = "Standard"
        )
        val lowBlockFatigue = fatigueService.calculateMatchFatigue(
            minutesPlayed = 90,
            stamina = 70,
            pressingIntensity = "Low Block",
            tempo = "Standard"
        )

        assertTrue(
            "Gegenpress ($gegenpressFatigue) must cause more fatigue than Low Block ($lowBlockFatigue)",
            gegenpressFatigue > lowBlockFatigue
        )
    }

    @Test
    fun testTrackMatchFatigueAfterSimulatedMatch() = runTest {
        val homePlayers = (1..15).map { idx ->
            createTestPlayer("home_$idx", "Home Player $idx", if (idx == 1) Position.GK else Position.CM, stamina = 70 + (idx % 20))
        }
        val awayPlayers = (1..15).map { idx ->
            createTestPlayer("away_$idx", "Away Player $idx", if (idx == 1) Position.GK else Position.CM, stamina = 75)
        }

        val homeClub = createTestClub("home_club", "Home City", homePlayers)
        val awayClub = createTestClub("away_club", "Away United", awayPlayers)

        val matchResult = MatchResult(
            fixtureId = "fix_1",
            homeClubId = homeClub.id,
            awayClubId = awayClub.id,
            homeTeamName = homeClub.name,
            awayTeamName = awayClub.name,
            homeScore = 0,
            awayScore = 0,
            events = listOf(
                MatchEvent(
                    minute = 65,
                    type = MatchEventType.SUBSTITUTION,
                    description = "Substitution",
                    clubId = homeClub.id,
                    isHomeTeam = true,
                    playerName = "Home Player 10",
                    assistPlayerName = "Home Player 12"
                )
            ),
            stats = MatchStats(homePossession = 54, awayPossession = 46)
        )

        val reports = fatigueService.trackMatchFatigue(matchResult, homeClub, awayClub)
        assertTrue(reports.isNotEmpty())

        // Substituted player home_10 should have played 65 minutes
        val subbedOutReport = reports.find { it.playerId == "home_10" }
        assertNotNull(subbedOutReport)
        assertEquals(65, subbedOutReport?.minutesPlayed)

        // Incoming substitute home_12 should have played 25 minutes (90 - 65)
        val subbedInReport = reports.find { it.playerId == "home_12" }
        assertNotNull(subbedInReport)
        assertEquals(25, subbedInReport?.minutesPlayed)

        // Verify database updated with tracked fatigue
        val dbPlayer = database.playerDao().getPlayerById("home_1")
        assertNotNull(dbPlayer)
        assertTrue(dbPlayer!!.fatigue > 0f)
        assertEquals(90, dbPlayer.minutesPlayedLastMatch)
    }

    @Test
    fun testApplyRestRecovery() = runTest {
        val player = createTestPlayer("rec_1", "Kevin De Bruyne", Position.CM, stamina = 80)
        val entity = PlayerEntity.fromPlayer(player, "mancity", currentFatigue = 40.0f)
        database.playerDao().insertPlayer(entity)

        // Apply 3 days of recovery (3 * 8 = 24 points)
        val recoveredPoints = fatigueService.applyRecovery("mancity", daysOfRest = 3)
        assertEquals(24.0f, recoveredPoints, 0.01f)

        val afterRecovery = database.playerDao().getPlayerById("rec_1")
        assertNotNull(afterRecovery)
        assertEquals(16.0f, afterRecovery!!.fatigue, 0.1f)
        assertEquals(84, afterRecovery.conditionPercentage)
    }

    @Test
    fun testRoleSuitabilityCalculation() {
        val striker = createTestPlayer("st_1", "Erling Haaland", Position.ST, stamina = 90, ca = 92)
        val afSuitability = RoleSuitabilityCalculator.calculateSuitability(striker, PlayerRole.ADVANCED_FORWARD)

        assertTrue(afSuitability.suitabilityPercentage >= 70)
        assertTrue(afSuitability.ratingStars >= 3.5f)
        assertEquals(PlayerRole.ADVANCED_FORWARD, afSuitability.role)
    }
}
