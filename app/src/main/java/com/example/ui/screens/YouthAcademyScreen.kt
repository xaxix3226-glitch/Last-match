package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Club
import com.example.data.model.GameState
import com.example.data.model.Player
import com.example.data.model.PositionCategory
import com.example.domain.academy.AnnualIntakeReport
import com.example.domain.academy.YouthAcademyEngine
import com.example.domain.academy.YouthProspect
import com.example.domain.scouting.GeminiScoutService
import com.example.domain.scouting.ScoutedGeminiPlayerResult
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NegativeRed
import com.example.ui.theme.PitchDarkBg
import com.example.ui.theme.PitchDarkCardBorder
import com.example.ui.theme.PitchDarkSurface
import com.example.ui.theme.PitchDarkSurfaceVariant
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.world.model.WorldDatabase
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YouthAcademyScreen(
    userClub: Club,
    gameState: GameState,
    worldDatabase: WorldDatabase,
    onBack: () -> Unit,
    onPromoteToSenior: (Player) -> Unit,
    onReleasePlayer: (String) -> Unit,
    onSignScoutedPlayer: (Player) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val coroutineScope = rememberCoroutineScope()
    var selectedTab by remember { mutableStateOf(0) } // 0: Intake Review, 1: Youth Squad, 2: Gemini AI Scout

    // Generate annual intake if not already in session
    var intakeReport by remember {
        mutableStateOf<AnnualIntakeReport?>(null)
    }

    LaunchedEffect(gameState.seasonYear, userClub.id) {
        intakeReport = YouthAcademyEngine.generateAnnualIntake(
            club = userClub,
            worldDatabase = worldDatabase,
            seasonYear = gameState.seasonYear
        )
    }

    val youthSquad = remember(userClub.squad) {
        userClub.squad.filter { it.age in 12..18 }
    }

    // Gemini Scout State
    val geminiScoutService = remember { GeminiScoutService() }
    var scoutBudget by remember { mutableStateOf(2_500_000L) }
    var scoutPositionCategory by remember { mutableStateOf<PositionCategory?>(null) }
    var isScoutingAi by remember { mutableStateOf(false) }
    var scoutedResult by remember { mutableStateOf<ScoutedGeminiPlayerResult?>(null) }
    var scoutErrorMessage by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = "Youth Academy",
                            tint = EmeraldAccent,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Youth Academy & Development",
                                color = TextPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${userClub.name} • Season ${gameState.seasonYear}",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("academy_back_button")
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
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(PitchDarkBg)
        ) {
            // Academy Infrastructure Overview Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = null,
                                tint = EmeraldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "ACADEMY INFRASTRUCTURE",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(EmeraldAccent.copy(alpha = 0.15f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Category 1 Status",
                                color = EmeraldAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = "Youth Coaching", color = TextSecondary, fontSize = 10.sp)
                            Text(text = "16/20 (Superb)", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Column {
                            Text(text = "Youth Facilities", color = TextSecondary, fontSize = 10.sp)
                            Text(text = "15/20 (Advanced)", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Column {
                            Text(text = "Recruitment Reach", color = TextSecondary, fontSize = 10.sp)
                            Text(text = "17/20 (Nationwide)", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Tab Navigation Row
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = PitchDarkSurface,
                contentColor = EmeraldAccent,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = EmeraldAccent
                    )
                }
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            text = "Annual Intake (${intakeReport?.prospects?.size ?: 0})",
                            fontSize = 12.sp,
                            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    modifier = Modifier.testTag("tab_annual_intake")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            text = "Youth Squad (${youthSquad.size})",
                            fontSize = 12.sp,
                            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    modifier = Modifier.testTag("tab_youth_squad")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = if (selectedTab == 2) EmeraldAccent else TextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Gemini Scout",
                                fontSize = 12.sp,
                                fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    },
                    modifier = Modifier.testTag("tab_gemini_scout")
                )
            }

            // Main Content Area based on Selected Tab
            when (selectedTab) {
                0 -> {
                    // Annual Intake Review
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            intakeReport?.let { report ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (report.goldenGeneration) EmeraldAccent.copy(alpha = 0.15f) else PitchDarkSurfaceVariant
                                    ),
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        if (report.goldenGeneration) EmeraldAccent else PitchDarkCardBorder
                                    )
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = if (report.goldenGeneration) "⭐ GOLDEN GENERATION INTAKE" else "ACADEMY DIRECTOR'S REPORT",
                                            color = if (report.goldenGeneration) EmeraldAccent else TextSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = report.academyDirectorSummary,
                                            color = TextPrimary,
                                            fontSize = 12.sp,
                                            lineHeight = 16.sp
                                        )
                                    }
                                }
                            }
                        }

                        items(intakeReport?.prospects.orEmpty(), key = { it.id }) { prospect ->
                            YouthProspectCard(
                                prospect = prospect,
                                onSign = {
                                    onPromoteToSenior(prospect.player)
                                    // Remove from intake report local list
                                    intakeReport = intakeReport?.copy(
                                        prospects = intakeReport?.prospects?.filter { it.id != prospect.id }.orEmpty()
                                    )
                                },
                                onReject = {
                                    intakeReport = intakeReport?.copy(
                                        prospects = intakeReport?.prospects?.filter { it.id != prospect.id }.orEmpty()
                                    )
                                }
                            )
                        }
                    }
                }

                1 -> {
                    // Youth Squad (Aged 12-18 at club)
                    if (youthSquad.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.Groups,
                                    contentDescription = null,
                                    tint = TextSecondary.copy(alpha = 0.5f),
                                    modifier = Modifier.size(54.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "No Youth Squad Players",
                                    color = TextPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Promote prospects from the Annual Intake or recruit via Gemini AI Scout to build your youth ranks.",
                                    color = TextSecondary,
                                    fontSize = 13.sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(youthSquad, key = { it.id }) { player ->
                                YouthPlayerRosterCard(
                                    player = player,
                                    onPromote = { onPromoteToSenior(player) },
                                    onRelease = { onReleasePlayer(player.id) }
                                )
                            }
                        }
                    }
                }

                2 -> {
                    // Gemini AI Talent Scout View
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                                border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = EmeraldAccent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "GEMINI AI TALENT SCOUT",
                                            color = TextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.5.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Deploy AI scouts to discover talent profiles, skill attributes, and projected potential ranges calibrated to your transfer budget.",
                                        color = TextSecondary,
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp
                                    )

                                    Spacer(modifier = Modifier.height(14.dp))

                                    // Budget selector chips
                                    Text(
                                        text = "SCOUTING BUDGET ALLOCATION",
                                        color = TextSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf(500_000L, 2_000_000L, 5_000_000L, 15_000_000L).forEach { bgt ->
                                            val isSelected = scoutBudget == bgt
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = { scoutBudget = bgt },
                                                label = {
                                                    Text(
                                                        text = "£${bgt / 1_000_000.0}M",
                                                        fontSize = 11.sp,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = EmeraldAccent,
                                                    selectedLabelColor = PitchDarkSurface,
                                                    containerColor = PitchDarkSurfaceVariant,
                                                    labelColor = TextSecondary
                                                ),
                                                modifier = Modifier.testTag("budget_chip_${bgt}")
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Position Focus chips
                                    Text(
                                        text = "POSITION PREFERENCE",
                                        color = TextSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf(
                                            Pair("Any Position", null),
                                            Pair("Forward", PositionCategory.FORWARD),
                                            Pair("Midfield", PositionCategory.MIDFIELDER),
                                            Pair("Defense", PositionCategory.DEFENDER),
                                            Pair("Goalkeeper", PositionCategory.GOALKEEPER)
                                        ).forEach { (label, category) ->
                                            val isSelected = scoutPositionCategory == category
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = { scoutPositionCategory = category },
                                                label = {
                                                    Text(
                                                        text = label,
                                                        fontSize = 11.sp,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = EmeraldAccent,
                                                    selectedLabelColor = PitchDarkSurface,
                                                    containerColor = PitchDarkSurfaceVariant,
                                                    labelColor = TextSecondary
                                                )
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))

                                    // Action Button
                                    Button(
                                        onClick = {
                                            isScoutingAi = true
                                            scoutErrorMessage = null
                                            coroutineScope.launch {
                                                try {
                                                    val res = geminiScoutService.scoutPlayer(
                                                        budget = scoutBudget,
                                                        positionCategory = scoutPositionCategory,
                                                        clubReputation = userClub.reputation
                                                    )
                                                    scoutedResult = res
                                                } catch (e: Exception) {
                                                    scoutErrorMessage = e.message ?: "Scouting call failed"
                                                } finally {
                                                    isScoutingAi = false
                                                }
                                            }
                                        },
                                        enabled = !isScoutingAi,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("scout_gemini_button"),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = PitchDarkSurface)
                                    ) {
                                        if (isScoutingAi) {
                                            CircularProgressIndicator(
                                                color = PitchDarkSurface,
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(text = "Scouting with Gemini API...", fontSize = 13.sp)
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.AutoAwesome,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Search Prospect with Gemini API",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Scout Result Card
                        scoutedResult?.let { res ->
                            item {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("scouted_player_result_card"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.6f))
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(
                                                    text = res.player.name,
                                                    color = TextPrimary,
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "${res.player.position} • Age ${res.player.age} (${res.player.nationality})",
                                                    color = TextSecondary,
                                                    fontSize = 12.sp
                                                )
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(EmeraldAccent.copy(alpha = 0.15f))
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = if (res.isAiGenerated) "Gemini Generated" else "Scouted Prospect",
                                                    color = EmeraldAccent,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))

                                        // Ability & Estimated Potential Range (Requirement 4: exact PA kept hidden)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(PitchDarkSurfaceVariant)
                                                .padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column {
                                                Text(text = "CURRENT ABILITY", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                Text(text = "${res.player.ca225}/225", color = EmeraldAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                            }
                                            Column {
                                                Text(text = "ESTIMATED POTENTIAL", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                Text(text = res.scoutingReport.potentialRangeDisplay, color = PositiveGreen, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                            }
                                            Column {
                                                Text(text = "STAMINA", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                Text(text = "${res.player.stamina}/100", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(8.dp))

                                        // Key Attributes (0-20 scale)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(text = "PAC ${(res.player.pace * 0.20f).toInt()}", color = TextSecondary, fontSize = 11.sp)
                                            Text(text = "PAS ${(res.player.passing * 0.20f).toInt()}", color = TextSecondary, fontSize = 11.sp)
                                            Text(text = "SHO ${(res.player.shooting * 0.20f).toInt()}", color = TextSecondary, fontSize = 11.sp)
                                            Text(text = "DEF ${(res.player.defending * 0.20f).toInt()}", color = TextSecondary, fontSize = 11.sp)
                                            Text(text = "STM ${(res.player.stamina * 0.20f).toInt()}", color = TextSecondary, fontSize = 11.sp)
                                        }

                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = res.scoutingReport.scoutComment,
                                            color = TextSecondary,
                                            fontSize = 11.sp,
                                            lineHeight = 15.sp
                                        )

                                        Spacer(modifier = Modifier.height(12.dp))

                                        Button(
                                            onClick = {
                                                onSignScoutedPlayer(res.player)
                                                scoutedResult = null
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("sign_scouted_player_button"),
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = PitchDarkSurface)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PersonAdd,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Sign Player to Squad (${res.scoutingReport.estimatedValueFormatted})",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun YouthProspectCard(
    prospect: YouthProspect,
    onSign: () -> Unit,
    onReject: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("prospect_card_${prospect.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(EmeraldAccent.copy(alpha = 0.15f))
                            .border(1.dp, EmeraldAccent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = prospect.position.name,
                            color = EmeraldAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = prospect.name,
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Age ${prospect.age} • ${prospect.player.nationality}",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = Color(0xFFFFD700),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "%.1f".format(prospect.scoutRatingStars),
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Ability & Potential Range Row (0-225 scale, exact PA hidden)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(PitchDarkSurfaceVariant)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(text = "ABILITY (0-225)", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(text = "${prospect.player.ca225}", color = EmeraldAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Column {
                    Text(text = "POTENTIAL RANGE", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(text = prospect.estimatedPotentialDisplay, color = PositiveGreen, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Column {
                    Text(text = "STAMINA", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(text = "${prospect.player.stamina}", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Column {
                    Text(text = "ASSESSMENT", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(text = prospect.potentialLabel, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = prospect.scoutNotes,
                color = TextSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSign,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sign_youth_${prospect.id}"),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = PitchDarkSurface)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "Sign & Promote", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onReject,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("reject_youth_${prospect.id}"),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NegativeRed),
                    border = androidx.compose.foundation.BorderStroke(1.dp, NegativeRed.copy(alpha = 0.5f))
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "Release", fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun YouthPlayerRosterCard(
    player: Player,
    onPromote: () -> Unit,
    onRelease: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("youth_roster_card_${player.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = player.name,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${player.position} • Age ${player.age} • Stamina ${player.stamina}",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }

                // Estimated potential range (0-225 scale, never exact PA)
                val estMin = (player.pa225 - 8).coerceIn(player.ca225, 220)
                val estMax = (player.pa225 + 8).coerceIn(estMin + 6, 225)
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "CA ${player.ca225} • POT $estMin–$estMax",
                        color = PositiveGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Contract: ${player.contractExpiryYear}",
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onRelease,
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NegativeRed),
                    border = androidx.compose.foundation.BorderStroke(1.dp, NegativeRed.copy(alpha = 0.4f)),
                    modifier = Modifier.testTag("release_youth_player_${player.id}")
                ) {
                    Text(text = "Release", fontSize = 11.sp)
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = onPromote,
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = PitchDarkSurface),
                    modifier = Modifier.testTag("promote_youth_player_${player.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.TrendingUp,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Promote to Senior XI", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
