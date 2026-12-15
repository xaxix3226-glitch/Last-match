package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.NewsCategory
import com.example.data.model.WorldEvent
import com.example.data.repository.NewsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NewsFeedUiState(
    val selectedCategory: NewsCategory = NewsCategory.ALL,
    val newsItems: List<WorldEvent> = emptyList(),
    val unreadCount: Int = 0,
    val isLoading: Boolean = false,
    val userClubId: String? = null
)

class NewsFeedViewModel(
    private val newsRepository: NewsRepository
) : ViewModel() {

    private val _selectedCategory = MutableStateFlow(NewsCategory.ALL)
    val selectedCategory: StateFlow<NewsCategory> = _selectedCategory.asStateFlow()

    private val _userClubId = MutableStateFlow<String?>(null)
    private val _isLoading = MutableStateFlow(false)

    /**
     * UI state dynamically observing Room DAO query stream parameterized by category and club filter.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<NewsFeedUiState> = combine(
        _selectedCategory,
        _userClubId,
        _isLoading,
        newsRepository.getUnreadCountStream()
    ) { category, clubId, loading, unread ->
        Triple(category, Pair(clubId, loading), unread)
    }.flatMapLatest { (category, clubIdAndLoading, unread) ->
        val (clubId, loading) = clubIdAndLoading
        newsRepository.getNewsStream(category = category, userClubId = clubId).combine(
            newsRepository.getUnreadCountStream()
        ) { items, currentUnread ->
            NewsFeedUiState(
                selectedCategory = category,
                newsItems = items,
                unreadCount = currentUnread,
                isLoading = loading,
                userClubId = clubId
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = NewsFeedUiState(isLoading = false)
    )

    /**
     * Filters news feed by the specified category parameter.
     */
    fun selectCategory(category: NewsCategory) {
        _selectedCategory.value = category
    }

    /**
     * Helper to set filter using nullable category (null or ALL clears filter).
     */
    fun setCategoryFilter(category: NewsCategory?) {
        _selectedCategory.value = category ?: NewsCategory.ALL
    }

    /**
     * Filter specifically for Transfers.
     */
    fun filterByTransfers() {
        selectCategory(NewsCategory.TRANSFERS)
    }

    /**
     * Filter specifically for Injuries.
     */
    fun filterByInjuries() {
        selectCategory(NewsCategory.INJURIES)
    }

    /**
     * Filter specifically for Match Results.
     */
    fun filterByMatchResults() {
        selectCategory(NewsCategory.RESULTS)
    }

    /**
     * Filter specifically for My Club.
     */
    fun filterByMyClub() {
        selectCategory(NewsCategory.MY_CLUB)
    }

    /**
     * Filter specifically for My League.
     */
    fun filterByMyLeague() {
        selectCategory(NewsCategory.MY_LEAGUE)
    }

    /**
     * Filter specifically for World news.
     */
    fun filterByWorld() {
        selectCategory(NewsCategory.WORLD)
    }

    /**
     * Resets filter to show all news events.
     */
    fun clearFilter() {
        selectCategory(NewsCategory.ALL)
    }

    fun setUserClubId(clubId: String?) {
        _userClubId.value = clubId
    }

    fun markAsRead(eventId: String) {
        viewModelScope.launch {
            newsRepository.markAsRead(eventId)
        }
    }

    fun syncEvents(events: List<WorldEvent>) {
        if (events.isEmpty()) return
        viewModelScope.launch {
            _isLoading.value = true
            try {
                newsRepository.syncEvents(events)
            } finally {
                _isLoading.value = false
            }
        }
    }

    companion object {
        fun provideFactory(newsRepository: NewsRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return NewsFeedViewModel(newsRepository) as T
                }
            }
    }
}
