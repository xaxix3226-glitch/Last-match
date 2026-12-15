package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GameState
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.PitchDarkBg
import com.example.ui.theme.PitchDarkCardBorder
import com.example.ui.theme.PitchDarkSurface
import com.example.ui.theme.PitchDarkSurfaceVariant
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.world.model.Competition
import com.example.world.model.WorldClub
import com.example.world.model.WorldDatabase
import com.example.world.model.WorldPlayer

enum class CareerSetupStep {
    WELCOME,
    CHALLENGE_SELECT,
    CLUB_SELECTION,
    CLUB_CONFIRMATION
}

enum class StartingChallenge(val title: String, val subtitle: String, val description: String) {
    ROAD_TO_GLORY(
        title = "Road to Glory",
        subtitle = "Lowest Playable Division",
        description = "Take control of an underdog in the lowest tier. Rise through promotion battles to conquer the football world."
    ),
    CHOOSE_YOUR_CLUB(
        title = "Choose Your Club",
        subtitle = "Any Available Division",
        description = "Freely browse and manage any club across all tiers, from elite continental contenders to mid-table fighters."
    )
}

@Composable
fun CareerSetupScreen(
    hasSavedCareer: Boolean,
    currentGameState: GameState?,
    worldDatabase: WorldDatabase,
    onContinueCareer: () -> Unit,
    onStartCareer: (selectedClub: WorldClub, challenge: StartingChallenge) -> Unit,
    modifier: Modifier = Modifier
) {
    var currentStep by remember {
        mutableStateOf(if (hasSavedCareer) CareerSetupStep.WELCOME else CareerSetupStep.WELCOME)
    }
    var selectedChallenge by remember { mutableStateOf(StartingChallenge.CHOOSE_YOUR_CLUB) }
    var selectedDivisionId by remember { mutableStateOf<String?>(null) }
    var selectedClub by remember { mutableStateOf<WorldClub?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    // Intercept back actions cleanly
    BackHandler(enabled = currentStep != CareerSetupStep.WELCOME) {
        currentStep = when (currentStep) {
            CareerSetupStep.CLUB_CONFIRMATION -> CareerSetupStep.CLUB_SELECTION
            CareerSetupStep.CLUB_SELECTION -> CareerSetupStep.CHALLENGE_SELECT
            CareerSetupStep.CHALLENGE_SELECT -> CareerSetupStep.WELCOME
            CareerSetupStep.WELCOME -> CareerSetupStep.WELCOME
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PitchDarkBg)
            .testTag("career_setup_screen")
    ) {
        when (currentStep) {
            CareerSetupStep.WELCOME -> {
                WelcomeStep(
                    hasSavedCareer = hasSavedCareer,
                    currentGameState = currentGameState,
                    onContinue = onContinueCareer,
                    onNewCareer = { currentStep = CareerSetupStep.CHALLENGE_SELECT }
                )
            }

            CareerSetupStep.CHALLENGE_SELECT -> {
                ChallengeSelectStep(
                    onSelectChallenge = { challenge ->
                        selectedChallenge = challenge
                        // If Road to Glory, lock to lowest division (tier 3)
                        if (challenge == StartingChallenge.ROAD_TO_GLORY) {
                            val lowestTierComp = worldDatabase.competitions.values.maxByOrNull { it.tier }
                            selectedDivisionId = lowestTierComp?.id
                        } else {
                            val defaultComp = worldDatabase.competitions.values.minByOrNull { it.tier }
                            selectedDivisionId = defaultComp?.id
                        }
                        currentStep = CareerSetupStep.CLUB_SELECTION
                    },
                    onBack = { currentStep = CareerSetupStep.WELCOME }
                )
            }

            CareerSetupStep.CLUB_SELECTION -> {
                ClubSelectionStep(
                    challenge = selectedChallenge,
                    worldDatabase = worldDatabase,
                    selectedDivisionId = selectedDivisionId,
                    onSelectDivision = { selectedDivisionId = it },
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    onClubSelected = { club ->
                        selectedClub = club
                        currentStep = CareerSetupStep.CLUB_CONFIRMATION
                    },
                    onBack = { currentStep = CareerSetupStep.CHALLENGE_SELECT }
                )
            }

            CareerSetupStep.CLUB_CONFIRMATION -> {
                selectedClub?.let { club ->
                    val clubPlayers = remember(club.id) { worldDatabase.getPlayersForClub(club.id) }
                    val manager = remember(club.id) { worldDatabase.getManagerForClub(club.id) }
                    val competition = remember(club.competitionId) { worldDatabase.competitions[club.competitionId] }

                    ClubProfileConfirmationStep(
                        club = club,
                        competition = competition,
                        manager = manager,
                        squad = clubPlayers,
                        challenge = selectedChallenge,
                        onConfirm = { onStartCareer(club, selectedChallenge) },
                        onBack = { currentStep = CareerSetupStep.CLUB_SELECTION }
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeStep(
    hasSavedCareer: Boolean,
    currentGameState: GameState?,
    onContinue: () -> Unit,
    onNewCareer: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // App Hero Branding
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(EmeraldAccent.copy(alpha = 0.15f))
                .border(2.dp, EmeraldAccent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.SportsSoccer,
                contentDescription = "Football",
                tint = EmeraldAccent,
                modifier = Modifier.size(44.dp)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "PITCH BOSS",
            fontSize = 32.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TextPrimary,
            letterSpacing = 2.sp
        )

        Text(
            text = "Football Management Career Mode",
            fontSize = 14.sp,
            color = TextSecondary,
            modifier = Modifier.padding(top = 4.dp)
        )

        Spacer(modifier = Modifier.height(48.dp))

        // Continue Career Button (if saved career exists)
        if (hasSavedCareer && currentGameState != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onContinue() }
                    .testTag("continue_career_button"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                border = BorderStroke(1.5.dp, EmeraldAccent)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(EmeraldAccent.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Continue",
                            tint = EmeraldAccent,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Continue Career",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "${currentGameState.userClub.name} • Season ${currentGameState.seasonYear}",
                            fontSize = 13.sp,
                            color = EmeraldAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Matchday ${currentGameState.currentMatchday} / ${currentGameState.maxMatchdays}",
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    }

                    Icon(
                        imageVector = Icons.Default.ArrowForward,
                        contentDescription = "Go",
                        tint = EmeraldAccent
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // New Career Button
        Button(
            onClick = onNewCareer,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("new_career_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (hasSavedCareer) PitchDarkSurfaceVariant else EmeraldAccent,
                contentColor = if (hasSavedCareer) TextPrimary else PitchDarkBg
            ),
            border = if (hasSavedCareer) BorderStroke(1.dp, PitchDarkCardBorder) else null
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = "New Career",
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (hasSavedCareer) "Start New Career" else "New Career",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ChallengeSelectStep(
    onSelectChallenge: (StartingChallenge) -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
            .testTag("challenge_select_screen")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("challenge_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Text(
                text = "Choose Career Challenge",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Select how you want to begin your managerial journey.",
            fontSize = 13.sp,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Road to Glory Card
        ChallengeCard(
            challenge = StartingChallenge.ROAD_TO_GLORY,
            icon = Icons.Default.TrendingUp,
            accentColor = WarningAmber,
            tag = "challenge_card_road_to_glory",
            onClick = { onSelectChallenge(StartingChallenge.ROAD_TO_GLORY) }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Choose Your Club Card
        ChallengeCard(
            challenge = StartingChallenge.CHOOSE_YOUR_CLUB,
            icon = Icons.Default.Public,
            accentColor = EmeraldAccent,
            tag = "challenge_card_choose_your_club",
            onClick = { onSelectChallenge(StartingChallenge.CHOOSE_YOUR_CLUB) }
        )
    }
}

@Composable
private fun ChallengeCard(
    challenge: StartingChallenge,
    icon: ImageVector,
    accentColor: Color,
    tag: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag(tag),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
        border = BorderStroke(1.dp, PitchDarkCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = icon, contentDescription = null, tint = accentColor)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = challenge.title,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = challenge.subtitle,
                            fontSize = 12.sp,
                            color = accentColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Icon(Icons.Default.ArrowForward, contentDescription = null, tint = TextSecondary)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = challenge.description,
                fontSize = 13.sp,
                color = TextSecondary,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun ClubSelectionStep(
    challenge: StartingChallenge,
    worldDatabase: WorldDatabase,
    selectedDivisionId: String?,
    onSelectDivision: (String) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onClubSelected: (WorldClub) -> Unit,
    onBack: () -> Unit
) {
    val competitions = remember(worldDatabase) {
        worldDatabase.competitions.values.sortedBy { it.tier }
    }

    val isRoadToGlory = challenge == StartingChallenge.ROAD_TO_GLORY

    // Available competitions based on challenge mode
    val availableCompetitions = remember(competitions, isRoadToGlory) {
        if (isRoadToGlory) {
            val lowestTier = competitions.maxByOrNull { it.tier }?.tier ?: 3
            competitions.filter { it.tier == lowestTier }
        } else {
            competitions
        }
    }

    val currentCompId = selectedDivisionId ?: availableCompetitions.firstOrNull()?.id.orEmpty()

    // Clubs list for active division
    val divisionClubs = remember(worldDatabase, currentCompId, searchQuery) {
        val allInDivision = worldDatabase.getClubsForCompetition(currentCompId)
        if (searchQuery.isBlank()) {
            allInDivision
        } else {
            allInDivision.filter { it.name.contains(searchQuery, ignoreCase = true) || it.shortName.contains(searchQuery, ignoreCase = true) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("club_selection_screen")
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("club_selection_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isRoadToGlory) "Road to Glory" else "Choose Your Club",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = if (isRoadToGlory) "Lowest playable division clubs" else "Browse clubs across divisions",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Division Chips (data-driven)
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(availableCompetitions) { comp ->
                val isSelected = comp.id == currentCompId
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectDivision(comp.id) },
                    label = {
                        Text(
                            text = "${comp.shortName} (${comp.clubCount})",
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldAccent,
                        selectedLabelColor = PitchDarkSurface,
                        containerColor = PitchDarkSurfaceVariant,
                        labelColor = TextSecondary
                    ),
                    modifier = Modifier.testTag("division_chip_${comp.id}")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Search text field
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Search club by name...", color = TextMuted, fontSize = 13.sp) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("club_search_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = PitchDarkSurface,
                unfocusedContainerColor = PitchDarkSurface,
                focusedBorderColor = EmeraldAccent,
                unfocusedBorderColor = PitchDarkCardBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            shape = RoundedCornerShape(10.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Scrollable list of clubs
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("club_selection_list"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(
                items = divisionClubs,
                key = { it.id }
            ) { club ->
                ClubCardItem(
                    club = club,
                    worldDatabase = worldDatabase,
                    onClick = { onClubSelected(club) }
                )
            }

            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun ClubCardItem(
    club: WorldClub,
    worldDatabase: WorldDatabase,
    onClick: () -> Unit
) {
    val comp = remember(club.competitionId) { worldDatabase.competitions[club.competitionId] }
    val squad = remember(club.id) { worldDatabase.getPlayersForClub(club.id) }
    val avgOverall = remember(squad) {
        if (squad.isNotEmpty()) squad.map { it.overall }.average().toInt() else 60
    }

    val objective = remember(club.reputation, comp?.tier) {
        when {
            comp?.tier == 1 && club.reputation >= 85 -> "Fight for Championship Title"
            comp?.tier == 1 && club.reputation >= 70 -> "Qualify for Top 6"
            comp?.tier == 1 -> "Avoid Relegation"
            comp?.tier == 2 && club.reputation >= 65 -> "Achieve Automatic Promotion"
            comp?.tier == 2 -> "Mid-Table Stability"
            club.reputation >= 50 -> "Battle for Promotion"
            else -> "Avoid Relegation"
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("club_card_${club.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
        border = BorderStroke(1.dp, PitchDarkCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Club Crest / Colors
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(club.primaryColor))
                            .border(2.dp, Color(club.secondaryColor), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = club.shortName.take(3),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = club.name,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "${comp?.name ?: "Division"} • Rep: ${club.reputation}/100",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }

                // Squad Strength Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(EmeraldAccent.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "$avgOverall CA",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldAccent
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Finances & Objective Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(PitchDarkSurfaceVariant)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Transfer: £${"%,d".format(club.finances.transferBudget / 1000)}k",
                    fontSize = 11.sp,
                    color = TextSecondary
                )
                Text(
                    text = "Wage: £${"%,d".format(club.finances.weeklyWageBudget / 1000)}k/wk",
                    fontSize = 11.sp,
                    color = TextSecondary
                )
                Text(
                    text = "${squad.size} Players",
                    fontSize = 11.sp,
                    color = TextMuted
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = WarningAmber,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Objective: $objective",
                    fontSize = 11.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ClubProfileConfirmationStep(
    club: WorldClub,
    competition: Competition?,
    manager: com.example.world.model.Manager?,
    squad: List<WorldPlayer>,
    challenge: StartingChallenge,
    onConfirm: () -> Unit,
    onBack: () -> Unit
) {
    val topPlayers = remember(squad) {
        squad.sortedByDescending { it.overall }.take(3)
    }

    val avgAge = remember(squad) {
        if (squad.isNotEmpty()) "%.1f".format(squad.map { it.age }.average()) else "0"
    }

    val avgOverall = remember(squad) {
        if (squad.isNotEmpty()) squad.map { (it.overall * 2.25f).toInt() }.average().toInt() else 0
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("club_confirmation_screen")
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("confirmation_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Text(
                text = "Club Profile & Contract",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Club Header Profile Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                    border = BorderStroke(1.5.dp, Color(club.primaryColor))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Color(club.primaryColor))
                                .border(3.dp, Color(club.secondaryColor), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = club.shortName,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = club.name,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )

                        Text(
                            text = "${competition?.name ?: "Division"} • Reputation ${club.reputation}/100",
                            fontSize = 13.sp,
                            color = TextSecondary
                        )
                    }
                }
            }

            // Infrastructure & Facilities
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                    border = BorderStroke(1.dp, PitchDarkCardBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "STADIUM & INFRASTRUCTURE",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldAccent
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            FacilityStat(label = "Stadium", value = club.facilities.stadiumName)
                            FacilityStat(label = "Capacity", value = "%,d".format(club.facilities.stadiumCapacity))
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            FacilityStat(label = "Training Facilities", value = "${club.facilities.trainingFacilities} / 20")
                            FacilityStat(label = "Youth Academy", value = "${club.facilities.youthAcademy} / 20")
                        }
                    }
                }
            }

            // Financial Status
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                    border = BorderStroke(1.dp, PitchDarkCardBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "FINANCIAL SITUATION",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldAccent
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            FacilityStat(label = "Bank Balance", value = "£${"%,d".format(club.finances.balance / 1000)}k")
                            FacilityStat(label = "Transfer Budget", value = "£${"%,d".format(club.finances.transferBudget / 1000)}k")
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            FacilityStat(label = "Weekly Wage Budget", value = "£${"%,d".format(club.finances.weeklyWageBudget / 1000)}k/wk")
                            FacilityStat(label = "Current Wage Spend", value = "£${"%,d".format(club.finances.weeklyWageSpend / 1000)}k/wk")
                        }
                    }
                }
            }

            // Squad & Key Players Overview
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                    border = BorderStroke(1.dp, PitchDarkCardBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SQUAD OVERVIEW",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldAccent
                            )
                            Text(
                                text = "${squad.size} Players • Avg Age $avgAge • Avg CA $avgOverall/225",
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(text = "Key Players:", fontSize = 12.sp, color = TextSecondary, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(6.dp))

                        topPlayers.forEach { player ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = player.position.shortName,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldAccent,
                                        modifier = Modifier.width(32.dp)
                                    )
                                    Text(
                                        text = player.name,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = TextPrimary
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "CA ${(player.overall * 2.25f).toInt()}/225",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Confirm & Start Career CTA Button
        Button(
            onClick = onConfirm,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("start_career_confirm_button"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = PitchDarkBg)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Take Charge of ${club.name}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun FacilityStat(label: String, value: String) {
    Column {
        Text(text = label, fontSize = 11.sp, color = TextSecondary)
        Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
    }
}
