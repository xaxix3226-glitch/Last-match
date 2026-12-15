package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.Diversity3
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Club
import com.example.ui.components.ClubBadge
import com.example.data.model.Fixture
import com.example.data.model.GameState
import com.example.data.model.LeagueStanding
import com.example.domain.lineup.LineupValidationResult
import com.example.domain.morale.DressingRoomEngine
import com.example.ui.components.ClubHeader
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

@Composable
fun HomeScreen(
    gameState: GameState,
    userStanding: LeagueStanding?,
    lineupValidation: LineupValidationResult,
    onPlayMatch: () -> Unit,
    onTransitionSeason: (() -> Unit)? = null,
    onOpenCareerSetup: (() -> Unit)? = null,
    onOpenTransferCentre: (() -> Unit)? = null,
    onOpenTransferMarket: (() -> Unit)? = null,
    onOpenNewsFeed: (() -> Unit)? = null,
    onOpenDressingRoom: (() -> Unit)? = null,
    onOpenBackroomStaff: (() -> Unit)? = null,
    onOpenTacticalPitch: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val userClub = gameState.userClub
    val nextFixture = gameState.nextUserFixture
    val isHome = nextFixture?.homeClubId == userClub.id
    val opponentId = if (isHome) nextFixture?.awayClubId else nextFixture?.homeClubId
    val opponent = gameState.clubs.firstOrNull { it.id == opponentId }

    val recentUserFixtures = gameState.fixtures
        .filter { it.isPlayed && (it.homeClubId == userClub.id || it.awayClubId == userClub.id) }
        .sortedByDescending { it.matchday }
        .take(4)

    val leaguePos = gameState.clubs.indexOfFirst { it.id == userClub.id }.let { if (it >= 0) it + 1 else 1 }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            ClubHeader(
                club = userClub,
                leaguePosition = leaguePos,
                matchday = gameState.currentMatchday
            )
        }

        // Club Dashboard & Finances Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("club_dashboard_finances_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Season Objective Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(EmeraldAccent.copy(alpha = 0.12f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "🎯", fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "OBJECTIVE",
                                color = EmeraldAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                        Text(
                            text = userClub.seasonObjective,
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "FINANCES & WAGE BUDGET",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = "Overall Balance", color = TextSecondary, fontSize = 11.sp)
                            Text(
                                text = "£${formatMoney(userClub.balance)}",
                                color = PositiveGreen,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Column {
                            Text(text = "Transfer Budget", color = TextSecondary, fontSize = 11.sp)
                            Text(
                                text = "£${formatMoney(userClub.transferBudget)}",
                                color = TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Column {
                            Text(text = "Wage Budget", color = TextSecondary, fontSize = 11.sp)
                            Text(
                                text = "£${formatMoney(userClub.weeklyWageBudget)}/wk",
                                color = TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Column {
                            Text(text = "Wage Spend", color = TextSecondary, fontSize = 11.sp)
                            Text(
                                text = "£${formatMoney(userClub.weeklyWageSpend)}/wk",
                                color = if (userClub.weeklyWageSpend <= userClub.weeklyWageBudget) PositiveGreen else NegativeRed,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = { onOpenTransferCentre?.invoke() },
                        colors = ButtonDefaults.buttonColors(containerColor = PitchDarkSurfaceVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_home_transfer_centre"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("💼", fontSize = 16.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Transfer Centre", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            val activeDeals = gameState.activeNegotiations.count { !it.isFinished }
                            if (activeDeals > 0) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(EmeraldAccent)
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text("$activeDeals Active", color = PitchDarkBg, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                }
                            } else {
                                Text("View Deals & Bids ›", color = EmeraldAccent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = { onOpenTransferMarket?.invoke() },
                        colors = ButtonDefaults.buttonColors(containerColor = PitchDarkSurfaceVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_home_transfer_market"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("🔍", fontSize = 16.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Transfer Market", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            Text("Browse Players ›", color = EmeraldAccent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(PitchDarkCardBorder)
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "SQUAD OVERVIEW",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = "Squad Size", color = TextSecondary, fontSize = 11.sp)
                            Text(
                                text = "${userClub.squad.size} Players",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Column {
                            Text(text = "Squad Quality", color = TextSecondary, fontSize = 11.sp)
                            Text(
                                text = "CA ${userClub.averageCa225}/225",
                                color = EmeraldAccent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Column {
                            Text(text = "Captain", color = TextSecondary, fontSize = 11.sp)
                            Text(
                                text = userClub.captain?.name?.take(14) ?: "Unassigned",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Column {
                            Text(text = "Formation", color = TextSecondary, fontSize = 11.sp)
                            Text(
                                text = userClub.formation.displayName,
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Season Record Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "SEASON RECORD",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        RecordStatItem(label = "PTS", value = "${userStanding?.points ?: 0}", isHighlight = true)
                        RecordStatItem(label = "PLD", value = "${userStanding?.played ?: 0}")
                        RecordStatItem(label = "WON", value = "${userStanding?.won ?: 0}")
                        RecordStatItem(label = "DRW", value = "${userStanding?.drawn ?: 0}")
                        RecordStatItem(label = "LST", value = "${userStanding?.lost ?: 0}")
                        RecordStatItem(
                            label = "GD",
                            value = (userStanding?.goalDifference ?: 0).let { if (it > 0) "+$it" else "$it" }
                        )
                    }
                }
            }
        }

        // Next Match / Fixture Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "NEXT FIXTURE",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val rivalry = if (opponent != null) {
                                gameState.clubRivalries.firstOrNull { it.involvesBoth(userClub.id, opponent.id) }
                            } else null

                            if (rivalry != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(NegativeRed.copy(alpha = 0.2f))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "🔥 ${rivalry.derbyName.uppercase()}",
                                        color = NegativeRed,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isHome) EmeraldAccent.copy(alpha = 0.2f) else PitchDarkSurfaceVariant)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (isHome) "HOME" else "AWAY",
                                    color = if (isHome) EmeraldAccent else TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (opponent != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ClubBadge(club = opponent, size = 48.dp)

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "vs ${opponent.name}",
                                    color = TextPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Avg Rating: ${opponent.averageRating} • Matchday ${gameState.currentMatchday}",
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "No scheduled opponent remaining. End of Season!",
                            color = TextSecondary,
                            fontSize = 14.sp
                        )
                    }

                    // Lineup validation warnings if any
                    if (!lineupValidation.isValid) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(NegativeRed.copy(alpha = 0.15f))
                                .border(1.dp, NegativeRed.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                .padding(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = "Warning",
                                    tint = NegativeRed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = lineupValidation.errors.firstOrNull() ?: "Lineup requires attention",
                                    color = NegativeRed,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    } else if (lineupValidation.warnings.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(WarningAmber.copy(alpha = 0.12f))
                                .border(1.dp, WarningAmber.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                .padding(8.dp)
                        ) {
                            Text(
                                text = "⚠️ ${lineupValidation.warnings.first()}",
                                color = WarningAmber,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (nextFixture != null) {
                        Button(
                            onClick = onPlayMatch,
                            enabled = lineupValidation.isValid,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("play_match_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldAccent,
                                contentColor = Color(0xFF042416),
                                disabledContainerColor = PitchDarkSurfaceVariant,
                                disabledContentColor = TextSecondary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Play Match"
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "PLAY MATCHDAY ${gameState.currentMatchday}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (onOpenTacticalPitch != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = onOpenTacticalPitch,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("home_open_tactical_pitch_button"),
                                shape = RoundedCornerShape(10.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldAccent)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DashboardCustomize,
                                    contentDescription = "Visual Pitch & Positioning",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Visual Pitch & Squad Positioning", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    } else if (onTransitionSeason != null) {
                        Button(
                            onClick = onTransitionSeason,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("transition_season_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldAccent,
                                contentColor = Color(0xFF042416)
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = "New Season"
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "COMPLETE SEASON & ADVANCE TO ${gameState.seasonYear + 1}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (onOpenCareerSetup != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onOpenCareerSetup,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_career_setup_button"),
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary)
                        ) {
                            Text("⚙️ Career Setup & Club Selection", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Dressing Room & Squad Morale Card
        item {
            val atmosphere = DressingRoomEngine.calculateAtmosphere(userClub)
            val pendingCount = gameState.pendingPlayerRequests.size
            val activePromisesCount = gameState.activePromises.count { it.status == com.example.data.model.PromiseStatus.ACTIVE }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_dressing_room_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (pendingCount > 0) NegativeRed.copy(alpha = 0.6f) else PitchDarkCardBorder
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Diversity3,
                                contentDescription = null,
                                tint = EmeraldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "DRESSING ROOM & MORALE",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }

                        if (pendingCount > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(NegativeRed)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "$pendingCount CONCERN${if (pendingCount > 1) "S" else ""}",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            Text(
                                text = "${atmosphere.harmonyScore}% Harmony",
                                color = PositiveGreen,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Atmosphere: ${atmosphere.atmosphereLabel}",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    if (activePromisesCount > 0) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "🤝 $activePromisesCount active managerial promise${if (activePromisesCount > 1) "s" else ""} being tracked.",
                            color = WarningAmber,
                            fontSize = 11.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { onOpenDressingRoom?.invoke() },
                        colors = ButtonDefaults.buttonColors(containerColor = PitchDarkSurfaceVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_home_dressing_room"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (pendingCount > 0) "Resolve Player Concerns" else "Manage Dressing Room & Promises",
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(text = "Open ›", color = EmeraldAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Backroom Staff Overview Card
        item {
            val staffCount = userClub.staff.size
            val pendingStaffAdvice = gameState.staffInteractions.count { !it.isResolved }
            val asstName = userClub.assistantManager?.let { "${it.firstName} ${it.lastName}" } ?: "Vacant"
            val medHeadName = userClub.headOfMedicalStaff?.let { "${it.firstName} ${it.lastName}" } ?: "Vacant"

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_backroom_staff_card"),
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
                            Icon(
                                imageVector = Icons.Default.Diversity3,
                                contentDescription = null,
                                tint = EmeraldAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "BACKROOM STAFF",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }

                        if (pendingStaffAdvice > 0) {
                            Box(
                                modifier = Modifier
                                    .background(EmeraldAccent.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "$pendingStaffAdvice Inquiries",
                                    color = EmeraldAccent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Assistant Manager", color = TextSecondary, fontSize = 10.sp)
                            Text(text = asstName, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Head of Medical", color = TextSecondary, fontSize = 10.sp)
                            Text(text = medHeadName, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Column(modifier = Modifier.weight(0.8f), horizontalAlignment = Alignment.End) {
                            Text(text = "Staff Wage", color = TextSecondary, fontSize = 10.sp)
                            Text(text = "£${String.format("%,d", userClub.staffWageSpend)}/wk", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { onOpenBackroomStaff?.invoke() },
                        colors = ButtonDefaults.buttonColors(containerColor = PitchDarkSurfaceVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_home_backroom_staff"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (pendingStaffAdvice > 0) "Review Staff Advice & Recruitment" else "Manage 14 Backroom Positions",
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(text = "Manage ›", color = EmeraldAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Supporter Sentiment & Board Confidence Card
        item {
            val sentiment = gameState.clubFanSentiments[userClub.id]
            val approval = sentiment?.approvalRating ?: 75
            val boardConf = sentiment?.boardConfidence ?: 80

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_fan_sentiment_card"),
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
                        Text(
                            text = "SUPPORTER & BOARD SENTIMENT",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )

                        Text(
                            text = sentiment?.sentimentLabel ?: "Delighted",
                            color = if (approval >= 65) PositiveGreen else WarningAmber,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Fan Approval", color = TextSecondary, fontSize = 11.sp)
                            Text(
                                text = "$approval%",
                                color = if (approval >= 65) PositiveGreen else WarningAmber,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            LinearProgressIndicator(
                                progress = { approval / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                                color = if (approval >= 65) PositiveGreen else WarningAmber,
                                trackColor = PitchDarkSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Board Confidence", color = TextSecondary, fontSize = 11.sp)
                            Text(
                                text = "$boardConf%",
                                color = if (boardConf >= 65) EmeraldAccent else WarningAmber,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            LinearProgressIndicator(
                                progress = { boardConf / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                                color = if (boardConf >= 65) EmeraldAccent else WarningAmber,
                                trackColor = PitchDarkSurfaceVariant
                            )
                        }
                    }

                    sentiment?.recentMatchReaction?.let { reaction ->
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = reaction,
                            color = TextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

        // Football News Feed Preview Card
        item {
            val unreadCount = gameState.worldEvents.count { !it.isRead }
            val latestNews = gameState.worldEvents.firstOrNull()

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_news_feed_card"),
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
                            Icon(
                                imageVector = Icons.Default.Newspaper,
                                contentDescription = null,
                                tint = EmeraldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "LIVING FOOTBALL WORLD NEWS",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }

                        if (unreadCount > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(EmeraldAccent)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "$unreadCount NEW",
                                    color = Color.Black,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (latestNews != null) {
                        Text(
                            text = latestNews.headline,
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 18.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = latestNews.body.take(120) + if (latestNews.body.length > 120) "..." else "",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                    } else {
                        Text(
                            text = "Season underway. Results and breaking transfers will appear here.",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { onOpenNewsFeed?.invoke() },
                        colors = ButtonDefaults.buttonColors(containerColor = PitchDarkSurfaceVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_home_news_feed"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "Browse All News Feed & Categories", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(text = "View All ›", color = EmeraldAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Recent Results Section
        item {
            Text(
                text = "RECENT RESULTS",
                color = TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        if (recentUserFixtures.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No matches played yet this season.\nTap 'Play Match' above to kick off your campaign!",
                            color = TextSecondary,
                            fontSize = 13.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(recentUserFixtures, key = { it.id }) { fix ->
                val result = fix.result
                if (result != null) {
                    val userScore = if (fix.homeClubId == userClub.id) result.homeScore else result.awayScore
                    val oppScore = if (fix.homeClubId == userClub.id) result.awayScore else result.homeScore
                    val oppClubName = if (fix.homeClubId == userClub.id) result.awayTeamName else result.homeTeamName

                    val outcomeColor = when {
                        userScore > oppScore -> PositiveGreen
                        userScore < oppScore -> NegativeRed
                        else -> WarningAmber
                    }
                    val outcomeBadge = when {
                        userScore > oppScore -> "W"
                        userScore < oppScore -> "L"
                        else -> "D"
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(outcomeColor.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = outcomeBadge,
                                    color = outcomeColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "vs $oppClubName",
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Matchday ${fix.matchday} • ${if (fix.homeClubId == userClub.id) "Home" else "Away"}",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }

                            Text(
                                text = "$userScore - $oppScore",
                                color = outcomeColor,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun RecordStatItem(label: String, value: String, isHighlight: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = if (isHighlight) EmeraldAccent else TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            color = TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

private fun formatMoney(amount: Long): String {
    return when {
        amount >= 1_000_000_000L -> "%.1fB".format(amount / 1_000_000_000.0)
        amount >= 1_000_000L -> "%.1fM".format(amount / 1_000_000.0)
        amount >= 1_000L -> "${amount / 1_000L}k"
        else -> "$amount"
    }
}
