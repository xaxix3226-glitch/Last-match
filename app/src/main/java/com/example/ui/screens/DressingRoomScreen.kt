package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diversity3
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Club
import com.example.data.model.GameState
import com.example.data.model.ManagerResponseOption
import com.example.data.model.Player
import com.example.data.model.PlayerHappiness
import com.example.data.model.PlayerPromise
import com.example.data.model.PlayerRequest
import com.example.data.model.PromiseStatus
import com.example.domain.morale.DressingRoomEngine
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DressingRoomScreen(
    gameState: GameState,
    onBack: () -> Unit,
    onRespondToRequest: (String, String) -> Unit,
    onDismissRequest: (String) -> Unit,
    onHoldMeeting: (String) -> Unit,
    onPlayerClick: (Player) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val userClub = gameState.userClub
    val atmosphere = remember(userClub) { DressingRoomEngine.calculateAtmosphere(userClub) }
    var selectedRequest by remember { mutableStateOf<PlayerRequest?>(null) }
    var showMeetingDialog by remember { mutableStateOf(false) }

    val starterIds = remember(userClub) { userClub.startingLineupIds.toSet() }
    val squadHappiness = remember(userClub, gameState.activePromises) {
        userClub.squad.map { player ->
            player to DressingRoomEngine.calculatePlayerHappiness(
                player = player,
                club = userClub,
                isStarter = player.id in starterIds,
                teamFormRating = player.formRating,
                activePromises = gameState.activePromises
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Diversity3,
                            contentDescription = "Dressing Room & Morale",
                            tint = EmeraldAccent,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Dressing Room & Dynamics",
                                color = TextPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${userClub.name} • Atmosphere: ${atmosphere.atmosphereLabel}",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("dressing_room_back_button")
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
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { Spacer(modifier = Modifier.height(8.dp)) }

            // 1. Dressing Room Atmosphere Card
            item {
                AtmosphereCard(
                    atmosphere = atmosphere,
                    onOpenMeeting = { showMeetingDialog = true }
                )
            }

            // 2. Active Promises Card (if any)
            if (gameState.activePromises.isNotEmpty()) {
                item {
                    PromisesCard(
                        promises = gameState.activePromises,
                        currentMatchday = gameState.currentMatchday
                    )
                }
            }

            // 3. Pending Player Requests Card (if any)
            if (gameState.pendingPlayerRequests.isNotEmpty()) {
                item {
                    PendingRequestsCard(
                        requests = gameState.pendingPlayerRequests,
                        onSelectRequest = { selectedRequest = it }
                    )
                }
            }

            // 4. Squad Morale & Happiness Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "SQUAD MORALE & ROLE SATISFACTION",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "${userClub.squad.size} Players",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            // Squad list items
            items(squadHappiness, key = { it.first.id }) { (player, happiness) ->
                PlayerHappinessRow(
                    player = player,
                    happiness = happiness,
                    isStarter = player.id in starterIds,
                    onClick = { onPlayerClick(player) }
                )
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    // Interactive Player Conversation Dialog
    if (selectedRequest != null) {
        val req = selectedRequest!!
        AlertDialog(
            onDismissRequest = { selectedRequest = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Forum,
                        contentDescription = null,
                        tint = EmeraldAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = req.subject, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${req.playerName} (${req.playerPosition}, CA ${(req.playerOverall * 2.25f).toInt().coerceIn(1, 225)}/225) has requested a private meeting:",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(PitchDarkSurfaceVariant)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "\"${req.message}\"",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                        )
                    }

                    Text(
                        text = "Choose your managerial response:",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )

                    req.availableResponses.forEach { opt ->
                        OutlinedButton(
                            onClick = {
                                onRespondToRequest(req.id, opt.id)
                                selectedRequest = null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("response_option_${opt.id}"),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = PitchDarkSurface,
                                contentColor = TextPrimary
                            ),
                            border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
                                Text(text = opt.text, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(text = opt.outcomeDescription, color = TextSecondary, fontSize = 10.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedRequest = null }) {
                    Text(text = "Close", color = TextSecondary)
                }
            },
            containerColor = PitchDarkSurface
        )
    }

    // Team Meeting Dialog
    if (showMeetingDialog) {
        AlertDialog(
            onDismissRequest = { showMeetingDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Campaign,
                        contentDescription = null,
                        tint = EmeraldAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Hold Team Meeting", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Address the entire squad to boost morale and reinforce objectives for the campaign:",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )

                    listOf(
                        Triple("praise", "Praise Recent Team Form", "Commend squad effort and build confidence (+6% Morale)"),
                        Triple("rally", "Rally Squad for Upcoming Challenge", "Unite the dressing room around ambition (+8% Morale)"),
                        Triple("demand", "Demand Relentless Focus & Standards", "Remind players of expectations (+4% Morale)")
                    ).forEach { (type, label, desc) ->
                        Button(
                            onClick = {
                                onHoldMeeting(type)
                                showMeetingDialog = false
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("team_meeting_$type"),
                            colors = ButtonDefaults.buttonColors(containerColor = PitchDarkSurfaceVariant)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
                                Text(text = label, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text(text = desc, color = TextSecondary, fontSize = 10.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMeetingDialog = false }) {
                    Text(text = "Cancel", color = TextSecondary)
                }
            },
            containerColor = PitchDarkSurface
        )
    }
}

@Composable
private fun AtmosphereCard(
    atmosphere: com.example.data.model.DressingRoomAtmosphere,
    onOpenMeeting: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("atmosphere_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(EmeraldAccent.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "🏟️", fontSize = 18.sp)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "TEAM HARMONY: ${atmosphere.harmonyScore}%",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = atmosphere.atmosphereLabel,
                            color = if (atmosphere.harmonyScore >= 70) PositiveGreen else WarningAmber,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Button(
                    onClick = onOpenMeeting,
                    modifier = Modifier.testTag("hold_team_meeting_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent)
                ) {
                    Text(text = "Team Meeting", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LinearProgressIndicator(
                progress = { atmosphere.harmonyScore / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (atmosphere.harmonyScore >= 70) PositiveGreen else WarningAmber,
                trackColor = PitchDarkSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Leaders & Influential Players
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "👑 TEAM LEADERS", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (atmosphere.teamLeaders.isNotEmpty()) atmosphere.teamLeaders.joinToString(", ") else "None",
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "⭐ INFLUENTIAL", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (atmosphere.influentialPlayers.isNotEmpty()) atmosphere.influentialPlayers.joinToString(", ") else "None",
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun PromisesCard(
    promises: List<PlayerPromise>,
    currentMatchday: Int
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("promises_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Default.Handshake, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "MANAGERIAL PROMISES (${promises.size})",
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            promises.forEach { promise ->
                val (statusColor, statusText) = when (promise.status) {
                    PromiseStatus.FULFILLED -> Pair(PositiveGreen, "Fulfilled")
                    PromiseStatus.BROKEN -> Pair(NegativeRed, "Broken")
                    PromiseStatus.ACTIVE -> Pair(WarningAmber, "Active (Due MD ${promise.deadlineMatchday})")
                    PromiseStatus.RENEGOTIATED -> Pair(EmeraldAccent, "Renegotiated")
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(PitchDarkSurfaceVariant)
                        .padding(10.dp)
                ) {
                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(text = promise.playerName, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(text = statusText, color = statusColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = promise.description, color = TextSecondary, fontSize = 11.sp)
                        if (promise.targetCount > 0) {
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { (promise.currentCount.toFloat() / promise.targetCount.toFloat()).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                                color = statusColor,
                                trackColor = PitchDarkSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingRequestsCard(
    requests: List<PlayerRequest>,
    onSelectRequest: (PlayerRequest) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pending_requests_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, NegativeRed.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = NegativeRed, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "ACTION REQUIRED: SQUAD REQUESTS (${requests.size})",
                    color = NegativeRed,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            requests.forEach { req ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(PitchDarkSurfaceVariant)
                        .clickable { onSelectRequest(req) }
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = req.playerName, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(text = req.subject, color = WarningAmber, fontSize = 11.sp)
                        }
                        Button(
                            onClick = { onSelectRequest(req) },
                            colors = ButtonDefaults.buttonColors(containerColor = NegativeRed),
                            modifier = Modifier.testTag("respond_button_${req.id}")
                        ) {
                            Text(text = "Discuss", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerHappinessRow(
    player: Player,
    happiness: PlayerHappiness,
    isStarter: Boolean,
    onClick: () -> Unit
) {
    val (statusColor, statusBg) = when (happiness.moraleLabel) {
        "Superb", "Good" -> Pair(PositiveGreen, PositiveGreen.copy(alpha = 0.15f))
        "Content" -> Pair(TextSecondary, PitchDarkSurfaceVariant)
        "Dissatisfied" -> Pair(WarningAmber, WarningAmber.copy(alpha = 0.15f))
        else -> Pair(NegativeRed, NegativeRed.copy(alpha = 0.15f))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .testTag("morale_row_${player.id}"),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(if (isStarter) EmeraldAccent.copy(alpha = 0.2f) else PitchDarkSurfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = player.position.name,
                            color = if (isStarter) EmeraldAccent else TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(text = player.name, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Role: ${player.role} • ${player.caFullFormatted}",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(statusBg)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${happiness.overallMorale}% (${happiness.moraleLabel})",
                        color = statusColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (happiness.primaryConcern != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = happiness.primaryConcern, color = WarningAmber, fontSize = 11.sp)
                }
            }
        }
    }
}
