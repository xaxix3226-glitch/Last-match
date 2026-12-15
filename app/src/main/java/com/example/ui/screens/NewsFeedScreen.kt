package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.AppDatabase
import com.example.data.model.GameState
import com.example.data.repository.NewsRepository
import com.example.ui.components.NewsFeedComponent
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.PitchDarkBg
import com.example.ui.theme.PitchDarkSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.NewsFeedViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewsFeedScreen(
    gameState: GameState,
    onBack: () -> Unit,
    onMarkAsRead: (String) -> Unit,
    modifier: Modifier = Modifier,
    newsFeedViewModel: NewsFeedViewModel? = null
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val vm: NewsFeedViewModel = newsFeedViewModel ?: viewModel(
        factory = NewsFeedViewModel.provideFactory(
            NewsRepository(AppDatabase.getInstance(context).newsEventDao())
        )
    )

    // Sync current gameState events and user club into the Room database
    LaunchedEffect(gameState.worldEvents) {
        vm.syncEvents(gameState.worldEvents)
    }

    LaunchedEffect(gameState.userClubId) {
        vm.setUserClubId(gameState.userClubId)
    }

    val uiState by vm.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Newspaper,
                            contentDescription = "Football News Feed",
                            tint = EmeraldAccent,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Football News & World Events",
                                color = TextPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${gameState.calendarDate} • Matchday ${gameState.currentMatchday}",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("news_feed_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PitchDarkSurface)
            )
        },
        containerColor = PitchDarkBg
    ) { paddingValues ->
        NewsFeedComponent(
            newsItems = uiState.newsItems,
            selectedCategory = uiState.selectedCategory,
            onCategorySelected = { vm.selectCategory(it) },
            onMarkAsRead = { eventId ->
                vm.markAsRead(eventId)
                onMarkAsRead(eventId)
            },
            userClubId = gameState.userClubId,
            unreadCount = uiState.unreadCount,
            isLoading = uiState.isLoading,
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
        )
    }
}
