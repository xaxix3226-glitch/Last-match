package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.world.generator.WorldGenerator
import com.example.world.generator.WorldValidator
import com.example.world.model.WorldDatabase
import com.example.world.model.WorldPlayer
import com.example.world.repository.WorldDatabaseRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WorldPersistenceTest {

    @Test
    fun testSaveAndReloadWorldWithoutDuplicatesOrDataLoss() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repository = WorldDatabaseRepository(context)

        // 1. Generate and save world
        val initialWorld = repository.getOrLoadWorld(seed = 10101L)
        assertNotNull(initialWorld)
        assertEquals("Initial world has 68 clubs", 68, initialWorld.totalClubsCount)
        assertEquals("Initial world has 1632 players", 1632, initialWorld.totalPlayersCount)

        // 2. Validate initial world
        val report1 = WorldValidator.validateWorld(initialWorld)
        assertTrue("Initial world must be valid", report1.isValid)

        // 3. Re-instantiate repository (simulating app restart) and load
        val newRepositoryInstance = WorldDatabaseRepository(context)
        val loadedWorld = newRepositoryInstance.getOrLoadWorld(seed = 10101L)

        // 4. Validate loaded world
        assertNotNull(loadedWorld)
        assertEquals("Loaded world club count matches", initialWorld.totalClubsCount, loadedWorld.totalClubsCount)
        assertEquals("Loaded world player count matches", initialWorld.totalPlayersCount, loadedWorld.totalPlayersCount)
        assertEquals("Loaded world competitions count matches", initialWorld.totalCompetitionsCount, loadedWorld.totalCompetitionsCount)

        val report2 = WorldValidator.validateWorld(loadedWorld)
        assertTrue("Loaded world after restart must be valid with zero errors", report2.isValid)
        assertTrue("Loaded world has no errors", report2.errors.isEmpty())

        // 5. Verify sample player details match
        val samplePlayerId = initialWorld.players.keys.first()
        val p1 = initialWorld.players[samplePlayerId]!!
        val p2 = loadedWorld.players[samplePlayerId]

        assertNotNull(p2)
        assertEquals(p1.name, p2?.name)
        assertEquals(p1.age, p2?.age)
        assertEquals(p1.overall, p2?.overall)
        assertEquals(p1.position, p2?.position)
    }
}
