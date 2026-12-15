package com.example.domain.morale

import com.example.data.model.Club
import com.example.data.model.Formation
import com.example.data.model.MatchEvent
import com.example.data.model.MatchEventType
import com.example.data.model.MatchResult
import com.example.data.model.MoraleTier
import com.example.data.model.Player
import com.example.data.model.Position
import com.example.domain.match.PlayerMatchAttributes
import com.example.domain.medical.InjuryRiskEngine
import com.example.domain.medical.MedicalRecoveryEngine
import com.example.domain.medical.MedicalStaff
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

class PlayerMoraleAndInjurySystemTest {

    private fun createTestPlayer(
        id: String,
        name: String,
        position: Position,
        pace: Int = 80,
        passing: Int = 80,
        shooting: Int = 80,
        defending: Int = 80,
        stamina: Int = 80,
        morale: Int = 70,
        role: String = "Regular Starter"
    ): Player {
        return Player(
            id = id,
            name = name,
            age = 24,
            position = position,
            pace = pace,
            passing = passing,
            shooting = shooting,
            defending = defending,
            stamina = stamina,
            morale = morale,
            role = role
        )
    }

    @Test
    fun testMoraleTierAndInGameAttributeScaling() {
        val highMoralePlayer = createTestPlayer("p1", "Marcus Striker", Position.ST, pace = 80, shooting = 80, morale = 92)
        assertEquals(MoraleTier.SUPERB, highMoralePlayer.moraleTier)
        assertEquals(6, highMoralePlayer.moraleModifierPercent)
        assertTrue(highMoralePlayer.effectivePace > 80)
        assertTrue(highMoralePlayer.effectiveShooting > 80)
        assertEquals(85, highMoralePlayer.effectivePace) // 80 * 1.06 = 84.8 -> 85

        val lowMoralePlayer = createTestPlayer("p2", "Sad Winger", Position.LW, pace = 80, shooting = 80, morale = 25)
        assertEquals(MoraleTier.ABYSMAL, lowMoralePlayer.moraleTier)
        assertEquals(-10, lowMoralePlayer.moraleModifierPercent)
        assertTrue(lowMoralePlayer.effectivePace < 80)
        assertEquals(72, lowMoralePlayer.effectivePace) // 80 * 0.90 = 72

        // Verify PlayerMatchAttributes condition factor scales with morale
        val highMatchAttrs = PlayerMatchAttributes.from(highMoralePlayer)
        val lowMatchAttrs = PlayerMatchAttributes.from(lowMoralePlayer)
        assertTrue(highMatchAttrs.conditionFactor > lowMatchAttrs.conditionFactor)
        assertTrue(highMatchAttrs.moraleFactor > lowMatchAttrs.moraleFactor)
    }

    @Test
    fun testMoraleUpdateOnMatchWinAndLoss() {
        val starter = createTestPlayer("p1", "Starter One", Position.CM, morale = 70)
        val reserveKey = createTestPlayer("p2", "Benched Star", Position.ST, morale = 70, role = "Key Player")
        val youthReserve = createTestPlayer("p3", "Youngster", Position.CB, morale = 70, role = "Youth Prospect")

        val squad = listOf(starter, reserveKey, youthReserve)
        val club = Club(
            id = "c1",
            name = "Test FC",
            shortName = "TST",
            primaryColor = 0xFF1E40AF,
            secondaryColor = 0xFFFFFFFF,
            squad = squad,
            startingLineupIds = listOf("p1"),
            substituteIds = emptyList(),
            formation = Formation.F_4_3_3
        )

        // Case 1: Big Win (3-0)
        val winEvents = listOf(
            MatchEvent(minute = 10, type = MatchEventType.GOAL, description = "Goal 1", clubId = "c1", isHomeTeam = true, playerName = "Starter One"),
            MatchEvent(minute = 30, type = MatchEventType.GOAL, description = "Goal 2", clubId = "c1", isHomeTeam = true, playerName = "Starter One"),
            MatchEvent(minute = 75, type = MatchEventType.GOAL, description = "Goal 3", clubId = "c1", isHomeTeam = true, playerName = "Starter One")
        )
        val winResult = MatchResult(
            fixtureId = "fix_1",
            homeClubId = "c1",
            awayClubId = "c2",
            homeTeamName = "Test FC",
            awayTeamName = "Opponent FC",
            homeScore = 3,
            awayScore = 0,
            events = winEvents
        )

        val winEval = PlayerMoraleEngine.evaluateMatchdayMorale(
            club = club,
            matchResult = winResult,
            isUserHome = true,
            consecutiveWins = 3
        )

        val updatedStarter = winEval.updatedSquad.first { it.id == "p1" }
        // Big win (+9) + Starter (+4) + Goals (+12) + Win streak (+4) => high morale boost
        assertTrue("Starter should have high morale after scoring in big win", updatedStarter.morale >= 85)
        assertEquals(MoraleTier.SUPERB, updatedStarter.moraleTier)

        val updatedReserveKey = winEval.updatedSquad.first { it.id == "p2" }
        // Squad win (+2) but Key Player omitted from matchday squad (-8) => morale drops
        assertTrue("Key player omitted from squad should lose morale", updatedReserveKey.morale < 70)

        // Case 2: Heavy Loss (0-4)
        val lossEvents = listOf(
            MatchEvent(minute = 12, type = MatchEventType.GOAL, description = "Opp Goal 1", clubId = "c2", isHomeTeam = false, playerName = "Opp Striker"),
            MatchEvent(minute = 34, type = MatchEventType.GOAL, description = "Opp Goal 2", clubId = "c2", isHomeTeam = false, playerName = "Opp Striker"),
            MatchEvent(minute = 55, type = MatchEventType.GOAL, description = "Opp Goal 3", clubId = "c2", isHomeTeam = false, playerName = "Opp Striker"),
            MatchEvent(minute = 80, type = MatchEventType.GOAL, description = "Opp Goal 4", clubId = "c2", isHomeTeam = false, playerName = "Opp Striker")
        )
        val lossResult = MatchResult(
            fixtureId = "fix_2",
            homeClubId = "c1",
            awayClubId = "c2",
            homeTeamName = "Test FC",
            awayTeamName = "Opponent FC",
            homeScore = 0,
            awayScore = 4,
            events = lossEvents
        )
        val lossEval = PlayerMoraleEngine.evaluateMatchdayMorale(
            club = club,
            matchResult = lossResult,
            isUserHome = true,
            consecutiveLosses = 3
        )

        val beatenStarter = lossEval.updatedSquad.first { it.id == "p1" }
        assertTrue("Starter morale should drop substantially after heavy loss and losing streak", beatenStarter.morale < 60)
    }

    @Test
    fun testTrainingInjuryAndMedicalRecovery() {
        val player = createTestPlayer("p1", "Fit Player", Position.CB, stamina = 70)

        // Generate an injury record
        val injury = InjuryRiskEngine.generateInjuryRecord(
            player = player,
            forceKnock = false,
            calendarDate = "2026-08-15",
            rng = Random(12345L)
        )
        assertNotNull(injury)
        assertTrue(injury.currentEstimatedDays > 0)

        val injuredPlayer = player.copy(
            injury = player.injury.copy(
                isInjured = true,
                injuryName = injury.injuryName,
                weeksRemaining = (injury.currentEstimatedDays + 6) / 7,
                activeInjury = injury
            )
        )
        assertTrue(injuredPlayer.injury.isInjured)
        assertFalse(injuredPlayer.isAvailableForSelection && !injuredPlayer.hasInjuryKnock)

        // Advance medical recovery over time
        val staff = MedicalStaff(
            headPhysioRating = 16,
            sportsScientistRating = 15,
            rehabFacilityLevel = 16
        )

        val advanced = MedicalRecoveryEngine.advancePlayerMedical(
            player = injuredPlayer,
            medicalStaff = staff,
            days = 200 // Long enough to recover from moderate injury
        )

        assertTrue(advanced.injury.daysRemaining <= 0 || !advanced.injury.isInjured)
    }
}
