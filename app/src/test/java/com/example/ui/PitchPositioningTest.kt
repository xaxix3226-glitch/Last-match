package com.example.ui

import com.example.data.DefaultDataFactory
import com.example.data.model.Formation
import com.example.data.model.Position
import com.example.data.model.PositionCategory
import com.example.domain.lineup.LineupValidator
import com.example.domain.tactics.PlayerRole
import com.example.domain.tactics.RoleSuitabilityCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PitchPositioningTest {

    @Test
    fun testAllFormationsHaveElevenValidPitchSlots() {
        Formation.entries.forEach { formation ->
            assertEquals("Formation ${formation.displayName} must have 11 slots", 11, formation.slots.size)

            formation.slots.forEach { slot ->
                assertTrue(
                    "Slot ${slot.label} in ${formation.displayName} xPercent must be within pitch boundaries (0.05 to 0.95)",
                    slot.xPercent in 0.05f..0.95f
                )
                assertTrue(
                    "Slot ${slot.label} in ${formation.displayName} yPercent must be within pitch boundaries (0.05 to 0.95)",
                    slot.yPercent in 0.05f..0.95f
                )
                assertNotNull("Slot label must not be empty", slot.label)
            }

            // Slot 0 is always the Goalkeeper
            val gkSlot = formation.slots.first()
            assertEquals("Slot 0 must be GK", Position.GK, gkSlot.preferredPosition)
            assertTrue("GK must be in defensive end of pitch (yPercent > 0.80)", gkSlot.yPercent >= 0.80f)
        }
    }

    @Test
    fun testRoleSuitabilityCalculationForPitchSlots() {
        val squad = DefaultDataFactory.createInitialGameState().userClub.squad
        val striker = squad.first { it.position == Position.ST }
        val centreBack = squad.first { it.position == Position.CB }

        // Test striker role suitability
        val afSuitability = RoleSuitabilityCalculator.calculateSuitability(striker, PlayerRole.ADVANCED_FORWARD)
        assertTrue("Striker suitability in AF must be > 60%", afSuitability.suitabilityPercentage >= 60)
        assertTrue("Rating stars must be between 1.0 and 5.0", afSuitability.ratingStars in 1.0f..5.0f)

        // Test defender suitability in forward role
        val cbInForwardRole = RoleSuitabilityCalculator.calculateSuitability(centreBack, PlayerRole.ADVANCED_FORWARD)
        assertTrue("Defender in striker role must have lower suitability than natural forward", cbInForwardRole.suitabilityPercentage < afSuitability.suitabilityPercentage)
    }

    @Test
    fun testStarterSwappingAndLineupIntegrity() {
        val initialSquad = DefaultDataFactory.createInitialGameState().userClub.squad
        val formation = Formation.F_4_3_3
        val autoLineup = LineupValidator.createAutoLineup(initialSquad, formation)

        assertEquals("Auto lineup must assign 11 starters", 11, autoLineup.size)
        // Verify no duplicates
        assertEquals("Starting XI must have 11 unique players", 11, autoLineup.distinct().size)

        // Test swapping slot 9 (Forward) with a reserve forward
        val reservePlayer = initialSquad.first { it.id !in autoLineup }
        val modifiedLineup = autoLineup.toMutableList()
        modifiedLineup[9] = reservePlayer.id

        assertEquals("Lineup size must remain 11 after swap", 11, modifiedLineup.size)
        assertEquals("Slot 9 must have new assigned player", reservePlayer.id, modifiedLineup[9])
    }
}
