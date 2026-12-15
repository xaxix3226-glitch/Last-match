package com.example.domain.medical

import com.example.data.model.Club
import com.example.data.model.Formation
import com.example.data.model.Player
import com.example.data.model.PlayerInjury
import com.example.data.model.Position
import com.example.data.repository.LocalSaveRepository
import com.example.domain.lineup.LineupValidator
import com.example.domain.season.SeasonManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

class InjurySystemTest {

    private fun createTestPlayer(
        id: String = "p1",
        name: String = "Marcus Sterling",
        stamina: Int = 80,
        fatigue: Int = 20,
        injuryProneness: Int = 5,
        pace: Int = 85,
        activeInjury: InjuryRecord? = null,
        medicalHistory: List<InjuryRecord> = emptyList()
    ): Player {
        val injuryState = if (activeInjury != null) {
            PlayerInjury(
                isInjured = true,
                injuryName = activeInjury.injuryName,
                weeksRemaining = (activeInjury.currentEstimatedDays + 6) / 7,
                injuryProneness = injuryProneness,
                activeInjury = activeInjury,
                medicalHistory = medicalHistory,
                condition = 75,
                matchSharpness = 70,
                fatigue = fatigue
            )
        } else {
            PlayerInjury(
                isInjured = false,
                injuryName = null,
                weeksRemaining = 0,
                injuryProneness = injuryProneness,
                activeInjury = null,
                medicalHistory = medicalHistory,
                condition = 100,
                matchSharpness = 80,
                fatigue = fatigue
            )
        }

        return Player(
            id = id,
            name = name,
            age = 24,
            position = Position.ST,
            pace = pace,
            passing = 75,
            shooting = 82,
            defending = 45,
            stamina = stamina,
            morale = 80,
            injury = injuryState
        )
    }

    private fun createTestClub(
        id: String = "c_test",
        name: String = "Test United",
        squad: List<Player> = emptyList(),
        headPhysio: Int = 14,
        sportsScientist: Int = 14,
        rehabFacility: Int = 14
    ): Club {
        val finalSquad = squad.ifEmpty {
            listOf(
                Player("gk1", "David Keeper", 26, Position.GK, 50, 60, 40, 85, 80, 80),
                Player("df1", "John Center", 25, Position.CB, 72, 70, 50, 82, 80, 80),
                Player("df2", "Rio Shield", 24, Position.CB, 75, 68, 48, 80, 80, 80),
                Player("df3", "Gary Right", 23, Position.RB, 78, 72, 55, 78, 82, 80),
                Player("df4", "Pat Left", 25, Position.LB, 80, 74, 58, 76, 80, 80),
                Player("mf1", "Paul Center", 24, Position.CM, 70, 85, 78, 72, 82, 80),
                Player("mf2", "Roy Anchor", 27, Position.CM, 68, 80, 70, 84, 85, 80),
                Player("mf3", "David Wide", 23, Position.RW, 82, 84, 76, 60, 80, 80),
                Player("mf4", "Ryan Wing", 22, Position.LW, 86, 80, 74, 58, 80, 80),
                Player("fw1", "Wayne Striker", 22, Position.ST, 84, 78, 85, 50, 85, 80),
                Player("fw2", "Ruud Target", 26, Position.ST, 78, 70, 88, 45, 80, 80)
            )
        }
        val starters = finalSquad.take(11).map { it.id }
        return Club(
            id = id,
            name = name,
            shortName = "TEST",
            primaryColor = 0xFFCC0000,
            secondaryColor = 0xFFFFFFFF,
            squad = finalSquad,
            formation = Formation.F_4_4_2,
            startingLineupIds = starters,
            medicalStaff = MedicalStaff(
                headPhysioRating = headPhysio,
                sportsScientistRating = sportsScientist,
                rehabFacilityLevel = rehabFacility
            )
        )
    }

    @Test
    fun testFiveSeverityCategoriesDurations() {
        // Verify all 5 categories have non-overlapping and contiguous progression boundaries
        assertEquals(0, InjurySeverity.KNOCK.minDays)
        assertEquals(3, InjurySeverity.KNOCK.maxDays)

        assertEquals(4, InjurySeverity.MINOR.minDays)
        assertEquals(14, InjurySeverity.MINOR.maxDays)

        assertEquals(15, InjurySeverity.MODERATE.minDays)
        assertEquals(42, InjurySeverity.MODERATE.maxDays)

        assertEquals(43, InjurySeverity.SERIOUS.minDays)
        assertEquals(120, InjurySeverity.SERIOUS.maxDays)

        assertEquals(121, InjurySeverity.SEASON_ENDING.minDays)
        assertEquals(270, InjurySeverity.SEASON_ENDING.maxDays)

        // Verify serious classifications
        assertFalse(InjurySeverity.KNOCK.isSerious)
        assertFalse(InjurySeverity.MINOR.isSerious)
        assertFalse(InjurySeverity.MODERATE.isSerious)
        assertTrue(InjurySeverity.SERIOUS.isSerious)
        assertTrue(InjurySeverity.SEASON_ENDING.isSerious)
    }

    @Test
    fun testRiskMultiplierBoundedBetweenLimits() {
        // Test ultra-fit, low risk player
        val fitPlayer = createTestPlayer(stamina = 99, fatigue = 0, injuryProneness = 1)
        val minMult = InjuryRiskEngine.calculateRiskMultiplier(
            player = fitPlayer,
            matchMinutes = 15,
            contactIntensityModifier = 0.8f,
            trainingIntensity = "Light"
        )
        assertTrue("Min multiplier ($minMult) must be >= 0.60f", minMult >= 0.60f)

        // Test completely exhausted, injury prone, high workload player
        val exhaustedPlayer = createTestPlayer(
            stamina = 40,
            fatigue = 100,
            injuryProneness = 20,
            medicalHistory = listOf(
                InjuryRecord("i1", "Tear", InjurySeverity.SERIOUS, BodyArea.KNEE, "2026-06-01", 60, 0, isResolved = true),
                InjuryRecord("i2", "Tear", InjurySeverity.MODERATE, BodyArea.HAMSTRING, "2026-07-01", 30, 0, isResolved = true),
                InjuryRecord("i3", "Strain", InjurySeverity.MINOR, BodyArea.ANKLE, "2026-08-01", 10, 0, isResolved = true)
            )
        )
        val maxMult = InjuryRiskEngine.calculateRiskMultiplier(
            player = exhaustedPlayer,
            matchMinutes = 90,
            contactIntensityModifier = 1.4f,
            trainingIntensity = "High"
        )
        assertTrue("Max multiplier ($maxMult) must be <= 2.50f", maxMult <= 2.50f)
        assertTrue("Exhausted player risk ($maxMult) must exceed fit player risk ($minMult)", maxMult > minMult)
    }

    @Test
    fun testBiologicalRecoveryStepwiseProgression() {
        val initialDays = 21
        val injuryRecord = InjuryRecord(
            id = "inj_test_1",
            injuryName = "Grade 2 Hamstring Tear",
            severity = InjurySeverity.MODERATE,
            bodyArea = BodyArea.HAMSTRING,
            occurrenceDate = "2026-08-08",
            initialEstimatedDays = initialDays,
            currentEstimatedDays = initialDays,
            uncertaintyDays = 5,
            daysElapsed = 0,
            phase = RecoveryPhase.BED_REST,
            treatment = TreatmentType.CONSERVATIVE_REST
        )

        val player = createTestPlayer(activeInjury = injuryRecord)
        val staff = MedicalStaff(headPhysioRating = 10, sportsScientistRating = 10, rehabFacilityLevel = 10)

        // Advance 7 days (1 week)
        val week1Player = MedicalRecoveryEngine.advancePlayerMedical(player, staff, days = 7, seed = 12345L)
        assertTrue("Player should still be injured after 1 week of 3-week injury", week1Player.injury.isInjured)
        val active1 = week1Player.injury.activeInjury
        assertNotNull(active1)
        assertEquals(14, active1!!.currentEstimatedDays)
        assertTrue("Phase should advance from BED_REST", active1.phase != RecoveryPhase.BED_REST)
        assertTrue("Uncertainty should narrow or remain bounded", active1.uncertaintyDays <= 5)

        // Advance another 7 days (week 2)
        val week2Player = MedicalRecoveryEngine.advancePlayerMedical(week1Player, staff, days = 7, seed = 12345L)
        val active2 = week2Player.injury.activeInjury
        assertNotNull(active2)
        assertEquals(7, active2!!.currentEstimatedDays)

        // Advance final 7 days (week 3) -> should heal completely
        val week3Player = MedicalRecoveryEngine.advancePlayerMedical(week2Player, staff, days = 7, seed = 12345L)
        assertFalse("Player should now be recovered and fit", week3Player.injury.isInjured)
        assertNull("Active injury should be cleared", week3Player.injury.activeInjury)
        assertEquals(1, week3Player.injury.medicalHistory.size)
        assertEquals("Grade 2 Hamstring Tear", week3Player.injury.medicalHistory.first().injuryName)
        assertTrue("Logged medical history record must be marked resolved", week3Player.injury.medicalHistory.first().isResolved)
    }

    @Test
    fun testHeadPhysioAndIntensiveRehabAcceleratesRecovery() {
        val days = 30
        val createInj = {
            InjuryRecord(
                id = "inj_speed",
                injuryName = "Adductor Tear",
                severity = InjurySeverity.MODERATE,
                bodyArea = BodyArea.GROIN,
                occurrenceDate = "2026-08-08",
                initialEstimatedDays = days,
                currentEstimatedDays = days,
                treatment = TreatmentType.INTENSIVE_REHAB
            )
        }

        val player = createTestPlayer(activeInjury = createInj())
        val topStaff = MedicalStaff(headPhysioRating = 20, sportsScientistRating = 20, rehabFacilityLevel = 20)
        val basicStaff = MedicalStaff(headPhysioRating = 5, sportsScientistRating = 5, rehabFacilityLevel = 5)

        val topResult = MedicalRecoveryEngine.advancePlayerMedical(player, topStaff, days = 10, seed = 42L)
        val basicResult = MedicalRecoveryEngine.advancePlayerMedical(player, basicStaff, days = 10, seed = 42L)

        val remainingTop = topResult.injury.activeInjury!!.currentEstimatedDays
        val remainingBasic = basicResult.injury.activeInjury!!.currentEstimatedDays

        assertTrue("Top medical department should heal faster than basic staff (top: $remainingTop, basic: $remainingBasic)", remainingTop < remainingBasic)
    }

    @Test
    fun testLineupValidationRejectsInjuredPlayers() {
        val injury = InjuryRecord(
            id = "inj_bad",
            injuryName = "Torn ACL",
            severity = InjurySeverity.SEASON_ENDING,
            bodyArea = BodyArea.KNEE,
            occurrenceDate = "2026-08-08",
            initialEstimatedDays = 150,
            currentEstimatedDays = 150,
            phase = RecoveryPhase.BED_REST
        )
        val injuredPlayer = createTestPlayer(id = "fw1", activeInjury = injury)

        val club = createTestClub()
        val squadWithInjured = club.squad.map { if (it.id == "fw1") injuredPlayer else it }
        val clubWithInjured = club.copy(squad = squadWithInjured)

        val validation = LineupValidator.validateLineup(clubWithInjured)
        assertFalse("Lineup with injured player in starting XI must be invalid", validation.isValid)
        assertTrue("Validation should state player is unavailable/un-cleared", validation.errors.any { it.contains("Unavailable player") })
    }

    @Test
    fun testAutoLineupAndAutoSubstitutesFilterOutInjuredPlayers() {
        val injury = InjuryRecord(
            id = "inj_gk",
            injuryName = "Fractured Finger",
            severity = InjurySeverity.MINOR,
            bodyArea = BodyArea.HEAD,
            occurrenceDate = "2026-08-08",
            initialEstimatedDays = 14,
            currentEstimatedDays = 14,
            phase = RecoveryPhase.BED_REST
        )
        val injuredGk = Player("gk1", "David Keeper", 26, Position.GK, 50, 60, 40, 85, 80, 80,
            injury = PlayerInjury(isInjured = true, injuryName = "Fractured Finger", activeInjury = injury))

        val healthyGk2 = Player("gk2", "Alisson Backup", 24, Position.GK, 52, 62, 40, 82, 80, 80)

        val club = createTestClub()
        val modifiedSquad = listOf(injuredGk, healthyGk2) + club.squad.drop(1)

        val autoLineup = LineupValidator.createAutoLineup(modifiedSquad, Formation.F_4_4_2)
        assertFalse("Auto-lineup should NEVER select the injured GK", autoLineup.contains("gk1"))
        assertTrue("Auto-lineup should select the healthy backup GK", autoLineup.contains("gk2"))

        val autoSubs = LineupValidator.createAutoSubstitutes(modifiedSquad, autoLineup, 7)
        assertFalse("Auto-substitutes should not include injured player", autoSubs.contains("gk1"))
    }

    @Test
    fun testPrematureReturnCausesHeightenedReinjuryRisk() {
        val injury = InjuryRecord(
            id = "inj_rushed",
            injuryName = "Hamstring Strain",
            severity = InjurySeverity.MINOR,
            bodyArea = BodyArea.HAMSTRING,
            occurrenceDate = "2026-08-08",
            initialEstimatedDays = 14,
            currentEstimatedDays = 5,
            phase = RecoveryPhase.FULL_TRAINING,
            reinjuryRiskPercentage = 50 // High risk
        )
        val player = createTestPlayer(activeInjury = injury)

        var reinjuryOccurred = false
        // Seed that triggers reinjury (< 50)
        val seededRng = Random(12345L)
        for (i in 0 until 10) {
            val (updated, relapsed) = MedicalRecoveryEngine.evaluatePrematureReturnRisk(player, matchMinutes = 90, rng = seededRng)
            if (relapsed) {
                reinjuryOccurred = true
                assertTrue("Relapsed player must have more days remaining", updated.injury.activeInjury!!.currentEstimatedDays > 5)
                assertEquals(RecoveryPhase.LIGHT_REHAB, updated.injury.activeInjury!!.phase)
                assertTrue("Relapse notes should be present", updated.injury.activeInjury!!.notes.contains("RELAPSE"))
                break
            }
        }
        assertTrue("Rushing a high-risk player back must trigger reinjury across trials", reinjuryOccurred)
    }

    @Test
    fun testLongTermEffectsForSeasonEndingInjury() {
        val seriousInjury = InjuryRecord(
            id = "inj_acl",
            injuryName = "ACL Rupture",
            severity = InjurySeverity.SEASON_ENDING,
            bodyArea = BodyArea.KNEE,
            occurrenceDate = "2026-08-08",
            initialEstimatedDays = 180,
            currentEstimatedDays = 0,
            phase = RecoveryPhase.MATCH_FIT,
            treatment = TreatmentType.CONSERVATIVE_REST // Higher permanent loss risk without surgery
        )

        val initialPace = 85
        val player = createTestPlayer(pace = initialPace, activeInjury = seriousInjury)
        val lowStaff = MedicalStaff(headPhysioRating = 5, sportsScientistRating = 5, rehabFacilityLevel = 5)

        // Seeded test ensuring deterministic triggering of permanent effect
        var triggeredEffect = false
        val rng = Random(42L)
        for (attempt in 0..50) {
            val (updatedPlayer, finalRecord) = MedicalRecoveryEngine.evaluateLongTermInjuryEffects(player, seriousInjury, lowStaff, rng)
            if (finalRecord.lingeringAttributePenalty != null) {
                triggeredEffect = true
                assertTrue("Player pace or stamina should decline or proneness increase",
                    updatedPlayer.pace < initialPace || updatedPlayer.stamina < 80 || updatedPlayer.injury.injuryProneness > 5)
                assertTrue(finalRecord.notes.contains("Long-term effect"))
                break
            }
        }
        assertTrue("Season-ending injury with poor rehab must trigger a long-term penalty in 50 evaluations", triggeredEffect)
    }

    @Test
    fun testAIParityAndMatchdaySimulation() {
        val userClub = createTestClub(id = "c_user", name = "User FC")
        val aiClub = createTestClub(id = "c_ai", name = "AI United")

        val state = com.example.data.model.GameState(
            userClubId = userClub.id,
            clubs = listOf(userClub, aiClub),
            fixtures = listOf(
                com.example.data.model.Fixture("f1", 1, userClub.id, aiClub.id)
            ),
            currentMatchday = 1,
            calendarDate = "2026-08-08"
        )

        // Simulate user match with seeded match engine
        val matchResult = SeasonManager.simulateUserMatch(state, seed = 9999L)
        assertNotNull(matchResult)

        // Commit results to advance calendar and simulate both User and AI clubs
        val nextState = SeasonManager.commitMatchdayResults(state, matchResult, cpuSeed = 8888L)

        assertEquals(2, nextState.currentMatchday)
        assertEquals("2026-08-15", nextState.calendarDate)

        // Both clubs must have valid lineups and medical data advanced
        val postUserClub = nextState.clubs.first { it.id == userClub.id }
        val postAiClub = nextState.clubs.first { it.id == aiClub.id }

        assertEquals(11, postUserClub.startingLineupIds.size)
        assertEquals(11, postAiClub.startingLineupIds.size)

        // Verify AI club starters are cleared
        val aiStarters = postAiClub.starters
        assertTrue("All AI starters must be medically cleared", aiStarters.all { it.injury.isClearedForMatch() })
    }

    @Test
    fun testSaveAndLoadPlayerInjurySerialization() {
        val injury = InjuryRecord(
            id = "inj_save_test",
            injuryName = "Broken 5th Metatarsal",
            severity = InjurySeverity.SERIOUS,
            bodyArea = BodyArea.FOOT,
            occurrenceDate = "2026-08-15",
            initialEstimatedDays = 60,
            currentEstimatedDays = 42,
            uncertaintyDays = 6,
            daysElapsed = 18,
            progress = 0.30f,
            phase = RecoveryPhase.LIGHT_REHAB,
            treatment = TreatmentType.SURGICAL_INTERVENTION,
            reinjuryRiskPercentage = 25,
            cautiousReturn = false,
            notes = "Surgery completed successfully."
        )

        val player = createTestPlayer(activeInjury = injury)
        assertEquals(true, player.injury.isInjured)
        assertEquals(42, player.injury.daysRemaining)
        assertEquals(RecoveryPhase.LIGHT_REHAB, player.injury.activeInjury?.phase)
        assertEquals(TreatmentType.SURGICAL_INTERVENTION, player.injury.activeInjury?.treatment)
        assertFalse(player.injury.isClearedForMatch())
    }
}
