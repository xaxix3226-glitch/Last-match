package com.example.domain

import com.example.data.model.Personality
import com.example.data.model.Player
import com.example.data.model.PlayerCareerStats
import com.example.data.model.PlayerInjury
import com.example.data.model.PlayerPhysicalProfile
import com.example.data.model.Position
import com.example.domain.development.PlayerDevelopmentEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerDevelopmentEngineTest {

    @Test
    fun potentialIsHardCeilingAndNeverExceeded() {
        val player = Player(
            id = "test_1",
            name = "Wonderkid",
            age = 17,
            position = Position.ST,
            pace = 80,
            passing = 75,
            shooting = 78,
            defending = 40,
            stamina = 85,
            morale = 90,
            currentAbility = 84,
            potentialAbility = 85,
            personality = Personality.MODEL_PROFESSIONAL
        )

        val context = PlayerDevelopmentEngine.DevelopmentContext(
            trainingFacilities = 20,
            youthAcademy = 20,
            coachingQuality = 20,
            currentMatchday = 5,
            seasonYear = 2026,
            seed = 12345L
        )

        val developed = PlayerDevelopmentEngine.developPlayer(player, context)
        assertTrue("CA (${developed.ca}) must not exceed PA (${player.pa})", developed.ca <= player.pa)
    }

    @Test
    fun youthPlayerDevelopsMoreThanVeteran() {
        val youth = Player(
            id = "youth_1",
            name = "Youth Prospect",
            age = 17,
            position = Position.CM,
            pace = 70,
            passing = 72,
            shooting = 65,
            defending = 60,
            stamina = 85,
            morale = 85,
            currentAbility = 68,
            potentialAbility = 88,
            personality = Personality.DRIVEN,
            stats = PlayerCareerStats(appearances = 8)
        )

        val veteran = Player(
            id = "vet_1",
            name = "Veteran Pro",
            age = 36,
            position = Position.CM,
            pace = 60,
            passing = 78,
            shooting = 70,
            defending = 65,
            stamina = 60,
            morale = 80,
            currentAbility = 75,
            potentialAbility = 80,
            personality = Personality.BALANCED_PERSONALITY,
            stats = PlayerCareerStats(appearances = 8)
        )

        val context = PlayerDevelopmentEngine.DevelopmentContext(
            trainingFacilities = 15,
            youthAcademy = 15,
            coachingQuality = 15,
            currentMatchday = 10,
            seasonYear = 2026,
            seed = 42L
        )

        val developedYouth = PlayerDevelopmentEngine.developPlayer(youth, context)
        val developedVeteran = PlayerDevelopmentEngine.developPlayer(veteran, context)

        val youthGrowth = developedYouth.ca - youth.ca
        val vetGrowth = developedVeteran.ca - veteran.ca

        assertTrue("Youth player should develop faster than declining veteran", youthGrowth >= vetGrowth)
    }

    @Test
    fun goalkeeperCleanSheetsTracked() {
        val gk = Player(
            id = "gk_1",
            name = "Top Keeper",
            age = 26,
            position = Position.GK,
            pace = 50,
            passing = 65,
            shooting = 30,
            defending = 85,
            stamina = 80,
            morale = 85,
            stats = PlayerCareerStats(appearances = 10, cleanSheets = 5)
        )

        assertEquals(5, gk.stats.cleanSheets)
        assertEquals(Position.GK, gk.position)
    }
}
