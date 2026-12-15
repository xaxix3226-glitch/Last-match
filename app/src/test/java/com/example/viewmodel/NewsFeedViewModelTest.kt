package com.example.viewmodel

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.model.NewsCategory
import com.example.data.model.WorldEvent
import com.example.data.model.WorldEventType
import com.example.data.repository.NewsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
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

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NewsFeedViewModelTest {

    private lateinit var database: AppDatabase
    private lateinit var newsRepository: NewsRepository
    private lateinit var viewModel: NewsFeedViewModel

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        newsRepository = NewsRepository(database.newsEventDao())
        viewModel = NewsFeedViewModel(newsRepository)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun testRoomDaoFilterParameters() = runTest {
        val testEvents = listOf(
            WorldEvent(
                id = "dao_transfer_1",
                date = "2026-08-15",
                seasonYear = 2026,
                matchday = 1,
                type = WorldEventType.TRANSFER,
                category = NewsCategory.TRANSFERS,
                headline = "Winger signs on transfer deadline day",
                body = "Permanent move completed.",
                primaryClubId = "club_city",
                importance = 3,
                isRead = false
            ),
            WorldEvent(
                id = "dao_injury_1",
                date = "2026-08-16",
                seasonYear = 2026,
                matchday = 1,
                type = WorldEventType.INJURY,
                category = NewsCategory.INJURIES,
                headline = "Defender suffers ankle ligament injury",
                body = "Expected recovery time 6 weeks.",
                primaryClubId = "club_city",
                importance = 2,
                isRead = false
            ),
            WorldEvent(
                id = "dao_result_1",
                date = "2026-08-17",
                seasonYear = 2026,
                matchday = 1,
                type = WorldEventType.MATCH_RESULT,
                category = NewsCategory.RESULTS,
                headline = "City 3 - 0 United in Manchester Derby",
                body = "Dominant performance by the home team.",
                primaryClubId = "club_city",
                secondaryClubId = "club_utd",
                importance = 4,
                isRead = false
            )
        )

        newsRepository.syncEvents(testEvents)

        val dao = database.newsEventDao()

        // Test DAO with null filter parameter (returns all)
        val allFromDao = dao.getNewsByCategory(null).first()
        assertEquals(3, allFromDao.size)

        // Test DAO with 'ALL' filter parameter (returns all)
        val allWithFilter = dao.getNewsByCategory("ALL").first()
        assertEquals(3, allWithFilter.size)

        // Test DAO with Transfers filter parameter
        val transferResults = dao.getNewsFilteredByCategory("TRANSFERS").first()
        assertEquals(1, transferResults.size)
        assertEquals("dao_transfer_1", transferResults.first().id)

        // Test DAO with Injuries filter parameter
        val injuryResults = dao.getNewsFilteredByCategory("INJURIES").first()
        assertEquals(1, injuryResults.size)
        assertEquals("dao_injury_1", injuryResults.first().id)

        // Test DAO with Results filter parameter
        val matchResults = dao.getNewsFilteredByCategory("RESULTS").first()
        assertEquals(1, matchResults.size)
        assertEquals("dao_result_1", matchResults.first().id)
    }

    @Test
    fun testViewModelCategoryFilteringMethods() = runTest {
        val testEvents = listOf(
            WorldEvent(
                id = "vm_transfer_1",
                date = "2026-08-15",
                seasonYear = 2026,
                matchday = 1,
                type = WorldEventType.TRANSFER,
                category = NewsCategory.TRANSFERS,
                headline = "Transfer deal finalized",
                body = "Deal confirmed.",
                primaryClubId = "club_arsenal",
                importance = 3,
                isRead = false
            ),
            WorldEvent(
                id = "vm_injury_1",
                date = "2026-08-16",
                seasonYear = 2026,
                matchday = 1,
                type = WorldEventType.INJURY,
                category = NewsCategory.INJURIES,
                headline = "Striker injured in training",
                body = "Knee sprain confirmed.",
                primaryClubId = "club_chelsea",
                importance = 2,
                isRead = false
            ),
            WorldEvent(
                id = "vm_result_1",
                date = "2026-08-17",
                seasonYear = 2026,
                matchday = 1,
                type = WorldEventType.MATCH_RESULT,
                category = NewsCategory.RESULTS,
                headline = "Arsenal 2 - 0 Liverpool",
                body = "Clean sheet and 3 points.",
                primaryClubId = "club_arsenal",
                secondaryClubId = "club_liverpool",
                importance = 3,
                isRead = false
            )
        )

        viewModel.syncEvents(testEvents)
        advanceUntilIdle()

        // Filter by Transfers
        viewModel.filterByTransfers()
        advanceUntilIdle()
        assertEquals(NewsCategory.TRANSFERS, viewModel.selectedCategory.value)
        val transferItems = newsRepository.getNewsByCategoryStream(NewsCategory.TRANSFERS).first()
        assertEquals(1, transferItems.size)
        assertEquals("vm_transfer_1", transferItems.first().id)

        // Filter by Injuries
        viewModel.filterByInjuries()
        advanceUntilIdle()
        assertEquals(NewsCategory.INJURIES, viewModel.selectedCategory.value)
        val injuryItems = newsRepository.getNewsByCategoryStream(NewsCategory.INJURIES).first()
        assertEquals(1, injuryItems.size)
        assertEquals("vm_injury_1", injuryItems.first().id)

        // Filter by Match Results
        viewModel.filterByMatchResults()
        advanceUntilIdle()
        assertEquals(NewsCategory.RESULTS, viewModel.selectedCategory.value)
        val resultItems = newsRepository.getNewsByCategoryStream(NewsCategory.RESULTS).first()
        assertEquals(1, resultItems.size)
        assertEquals("vm_result_1", resultItems.first().id)

        // Reset filter
        viewModel.clearFilter()
        advanceUntilIdle()
        assertEquals(NewsCategory.ALL, viewModel.selectedCategory.value)
        val allItems = newsRepository.getNewsByCategoryStream(NewsCategory.ALL).first()
        assertEquals(3, allItems.size)
    }

    @Test
    fun testMarkAsReadInRoom() = runTest {
        val event = WorldEvent(
            id = "news_unread_1",
            date = "2026-08-15",
            seasonYear = 2026,
            matchday = 1,
            type = WorldEventType.AWARD,
            category = NewsCategory.WORLD,
            headline = "Manager of the Month",
            body = "Award announced.",
            importance = 2,
            isRead = false
        )

        newsRepository.insertEvent(event)
        assertEquals(1, newsRepository.getUnreadCountStream().first())

        // Mark as read
        newsRepository.markAsRead("news_unread_1")
        assertEquals(0, newsRepository.getUnreadCountStream().first())

        val updatedEntity = database.newsEventDao().getNewsById("news_unread_1")
        assertNotNull(updatedEntity)
        assertTrue(updatedEntity?.isRead == true)
    }
}
