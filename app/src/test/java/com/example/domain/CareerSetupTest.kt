package com.example.domain

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.GameRepository
import com.example.data.repository.LocalSaveRepository
import com.example.domain.lineup.LineupValidator
import com.example.world.data.EnglandPyramidConfig
import com.example.world.generator.WorldGenerator
import com.example.world.repository.WorldDatabaseRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class CareerSetupTest {

    @Test
    fun testStartCareerWithAnyClubFromAnyDivision() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val saveRepo = LocalSaveRepository(context)
        val worldRepo = WorldDatabaseRepository(context)
        val gameRepo = GameRepository(saveRepo)

        val world = worldRepo.getOrLoadWorld(2026L)

        // Select a Tier 3 (lowest playable division: Road to Glory) club
        val tier3Clubs = world.getClubsForCompetition(EnglandPyramidConfig.TIER_3_ID)
        assertTrue("Tier 3 must have clubs", tier3Clubs.isNotEmpty())
        val roadToGloryClub = tier3Clubs.first()

        val initializedState = gameRepo.initCareerWithWorldClub(roadToGloryClub, world, "road_to_glory")

        assertEquals("User club ID must match chosen club", roadToGloryClub.id, initializedState.userClubId)
        assertTrue("User club isUserControlled is true", initializedState.userClub.isUserControlled)
        assertEquals(roadToGloryClub.name, initializedState.userClub.name)
        assertEquals("Season must start at 2026", 2026, initializedState.seasonYear)
        assertEquals("Matchday must start at 1", 1, initializedState.currentMatchday)
        assertEquals("Selected challenge must be recorded", "road_to_glory", initializedState.selectedChallenge)

        // Validate lineup
        val validation = LineupValidator.validateLineup(initializedState.userClub)
        assertTrue("Lineup must be valid upon career start: ${validation.errors}", validation.isValid)

        // Acceptance criteria test: close app (new repository instance from disk) and reopen
        val newSaveRepo = LocalSaveRepository(context)
        assertTrue("Saved career must exist on disk", newSaveRepo.hasSavedGame())
        val reloadedState = newSaveRepo.loadGameState()

        assertEquals(roadToGloryClub.id, reloadedState.userClubId)
        assertEquals(roadToGloryClub.name, reloadedState.userClub.name)
        assertEquals(2026, reloadedState.seasonYear)
        assertEquals(1, reloadedState.currentMatchday)
    }

    @Test
    fun testPreventDuplicateWorldGeneration() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val worldRepo = WorldDatabaseRepository(context)

        val world1 = worldRepo.getOrLoadWorld(2026L)
        val world2 = worldRepo.getOrLoadWorld(2026L)

        assertEquals("Clubs count must match without duplicate generation", world1.totalClubsCount, world2.totalClubsCount)
        assertEquals("Players count must match", world1.totalPlayersCount, world2.totalPlayersCount)
    }

    @Test
    fun testSquadLineupFormationTrainingPersistenceAcrossAppRestarts() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val saveRepo = LocalSaveRepository(context)
        val worldRepo = WorldDatabaseRepository(context)
        val gameRepo = GameRepository(saveRepo)

        val world = worldRepo.getOrLoadWorld(2026L)

        // 1. Choose a club from Tier 1 (Choose Your Club challenge)
        val tier1Clubs = world.getClubsForCompetition(EnglandPyramidConfig.TIER_1_ID)
        assertTrue("Tier 1 must have clubs", tier1Clubs.isNotEmpty())
        val selectedClub = tier1Clubs.first()

        val initializedState = gameRepo.initCareerWithWorldClub(selectedClub, world, "choose_your_club")

        // 2. Inspect complete squad
        val squad = initializedState.userClub.squad
        assertTrue("Complete squad must be populated with at least 20 players", squad.size >= 20)
        squad.forEach { player ->
            assertNotNull("Player position must not be null", player.position)
            assertTrue("Player age must be realistic (>= 12)", player.age >= 12)
            assertTrue("Nationality must not be empty", player.nationality.isNotEmpty())
            assertTrue("CA must be between 30 and 99", player.overall in 30..99)
            assertTrue("PA must be at least CA", player.pa >= player.overall)
            assertTrue("Fitness (stamina) must be between 0 and 100", player.stamina in 0..100)
            assertTrue("Morale must be between 0 and 100", player.morale in 0..100)
            assertTrue("Contract expiry year must be >= 2026", player.contractExpiryYear >= 2026)
        }

        // 3. Set formation to 4-3-3
        gameRepo.updateTactics(com.example.data.model.Formation.F_4_3_3, com.example.data.model.Mentality.ATTACKING)

        // 4. Set valid starting XI for 4-3-3
        val autoLineup = LineupValidator.createAutoLineup(squad, com.example.data.model.Formation.F_4_3_3)
        assertEquals("Lineup must have exactly 11 players", 11, autoLineup.size)
        gameRepo.updateLineup(autoLineup)

        // 5. Select substitutes and captain
        val remainingSquad = squad.filter { it.id !in autoLineup }
        val chosenSubs = remainingSquad.take(7).map { it.id }
        gameRepo.updateSubstitutes(chosenSubs)

        val chosenCaptainId = autoLineup.first()
        gameRepo.updateCaptain(chosenCaptainId)

        // 6. Change training: team training + individual player training
        gameRepo.updateTeamTraining(intensity = "High", focus = "Attacking")

        val targetPlayerId = autoLineup.last()
        gameRepo.updatePlayerRoleAndTraining(
            playerId = targetPlayerId,
            role = "Inside Forward",
            trainingFocus = "Attacking",
            trainingIntensity = "Double"
        )

        // 7. Validate lineup before restart
        val currentClub = gameRepo.gameState.value.userClub
        val validation = LineupValidator.validateLineup(currentClub)
        assertTrue("Lineup must be valid: ${validation.errors}", validation.isValid)
        assertEquals("Formation must be 4-3-3", com.example.data.model.Formation.F_4_3_3, currentClub.formation)
        assertEquals("Captain must be set", chosenCaptainId, currentClub.captainPlayerId)
        assertEquals(chosenSubs, currentClub.substituteIds)
        assertEquals("High", currentClub.teamTrainingIntensity)
        assertEquals("Attacking", currentClub.teamTrainingFocus)

        // 8. Simulate App Restart by reloading from a fresh repository instance
        val freshSaveRepo = LocalSaveRepository(context)
        assertTrue("Saved game must exist", freshSaveRepo.hasSavedGame())
        val loadedState = freshSaveRepo.loadGameState()
        val reloadedClub = loadedState.userClub

        // 9. Assert that all squad, lineup, formation, captain and training settings survived restart
        assertEquals("Club ID must match", selectedClub.id, reloadedClub.id)
        assertEquals("Formation 4-3-3 must persist", com.example.data.model.Formation.F_4_3_3, reloadedClub.formation)
        assertEquals("Mentality ATTACKING must persist", com.example.data.model.Mentality.ATTACKING, reloadedClub.mentality)
        assertEquals("Starting lineup must match exactly", autoLineup, reloadedClub.startingLineupIds)
        assertEquals("Substitutes must match exactly", chosenSubs, reloadedClub.substituteIds)
        assertEquals("Captain ID must persist", chosenCaptainId, reloadedClub.captainPlayerId)
        assertEquals("Team training intensity must be High", "High", reloadedClub.teamTrainingIntensity)
        assertEquals("Team training focus must be Attacking", "Attacking", reloadedClub.teamTrainingFocus)

        val reloadedTargetPlayer = reloadedClub.squad.first { it.id == targetPlayerId }
        assertEquals("Inside Forward", reloadedTargetPlayer.role)
        assertEquals("Attacking", reloadedTargetPlayer.trainingFocus)
        assertEquals("Double", reloadedTargetPlayer.trainingIntensity)

        val reloadedValidation = LineupValidator.validateLineup(reloadedClub)
        assertTrue("Lineup after reload must remain valid: ${reloadedValidation.errors}", reloadedValidation.isValid)
    }
}
