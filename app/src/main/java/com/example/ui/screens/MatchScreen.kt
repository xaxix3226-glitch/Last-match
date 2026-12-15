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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MatchEventType
import com.example.data.model.MatchResult
import com.example.data.model.Mentality
import com.example.domain.match.LiveMatchSession
import com.example.domain.tactics.TeamTactics
import com.example.ui.components.MatchEventRow
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NegativeRed
import com.example.ui.theme.PitchDarkCardBorder
import com.example.ui.theme.PitchDarkSurface
import com.example.ui.theme.PitchDarkSurfaceVariant
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber

@Composable
fun MatchScreen(
    matchResult: MatchResult?,
    userClubId: String,
    liveSession: LiveMatchSession? = null,
    onStepMinute: (Int) -> Unit = {},
    onSimulateFullTime: () -> Unit = {},
    onChangeMentality: (Mentality) -> Unit = {},
    onChangeTactics: (TeamTactics) -> Unit = {},
    onMakeSubstitution: (playerOutId: String, playerInId: String) -> Boolean = { _, _ -> false },
    onCommitAndContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSubDialog by remember { mutableStateOf(false) }
    var showTacticsDialog by remember { mutableStateOf(false) }

    val isFullTime = liveSession?.isFulltime ?: (matchResult != null && matchResult.events.any { it.type == MatchEventType.FULLTIME })

    BackHandler {
        if (isFullTime) {
            onCommitAndContinue()
        }
    }

    if (matchResult == null && liveSession == null) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No active match in progress.",
                color = TextSecondary,
                fontSize = 14.sp
            )
        }
        return
    }

    val displayResult = matchResult ?: liveSession!!.toMatchResult()
    val isUserHome = displayResult.homeClubId == userClubId
    val userScore = if (isUserHome) displayResult.homeScore else displayResult.awayScore
    val opponentScore = if (isUserHome) displayResult.awayScore else displayResult.homeScore

    val outcomeColor = when {
        userScore > opponentScore -> PositiveGreen
        userScore < opponentScore -> NegativeRed
        else -> WarningAmber
    }

    val currentMinute = liveSession?.currentMinute ?: 90
    val userSubsCount = if (isUserHome) (liveSession?.homeSubsMade ?: 0) else (liveSession?.awaySubsMade ?: 0)
    val userMentality = if (isUserHome) (liveSession?.homeMentality ?: Mentality.BALANCED) else (liveSession?.awayMentality ?: Mentality.BALANCED)
    val userTactics = if (isUserHome) (liveSession?.homeTactics ?: TeamTactics()) else (liveSession?.awayTactics ?: TeamTactics())

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(10.dp))

            // Scoreboard Header Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("match_scoreboard"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Match Phase / Minute Badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isFullTime) PitchDarkSurfaceVariant
                                else if (liveSession?.isHalftime == true && currentMinute == 45) Color(0xFF6366F1).copy(alpha = 0.2f)
                                else EmeraldAccent.copy(alpha = 0.15f)
                            )
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = when {
                                isFullTime -> "FULL TIME"
                                liveSession?.isHalftime == true && currentMinute == 45 -> "HALF-TIME"
                                else -> "LIVE: ${currentMinute}'"
                            },
                            color = if (isFullTime) outcomeColor else EmeraldAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Home Club
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = displayResult.homeTeamName,
                                color = if (isUserHome) EmeraldAccent else TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = if (isUserHome) FontWeight.Bold else FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                        }

                        // Score Display
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(PitchDarkSurfaceVariant)
                                .border(1.dp, PitchDarkCardBorder, RoundedCornerShape(12.dp))
                                .padding(horizontal = 18.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "${displayResult.homeScore}  -  ${displayResult.awayScore}",
                                color = TextPrimary,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Black
                            )
                        }

                        // Away Club
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = displayResult.awayTeamName,
                                color = if (!isUserHome) EmeraldAccent else TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = if (!isUserHome) FontWeight.Bold else FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Match Stats Summary
                    Column(modifier = Modifier.fillMaxWidth()) {
                        MatchStatBar(
                            label = "Possession",
                            homeVal = "${displayResult.stats.homePossession}%",
                            awayVal = "${displayResult.stats.awayPossession}%",
                            homeRatio = displayResult.stats.homePossession / 100f
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        MatchStatBar(
                            label = "Shots (On Target)",
                            homeVal = "${displayResult.stats.homeShots} (${displayResult.stats.homeShotsOnTarget})",
                            awayVal = "${displayResult.stats.awayShots} (${displayResult.stats.awayShotsOnTarget})",
                            homeRatio = if (displayResult.stats.homeShots + displayResult.stats.awayShots > 0)
                                displayResult.stats.homeShots.toFloat() / (displayResult.stats.homeShots + displayResult.stats.awayShots)
                            else 0.5f
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        MatchStatBar(
                            label = "Corners",
                            homeVal = "${displayResult.stats.homeCorners}",
                            awayVal = "${displayResult.stats.awayCorners}",
                            homeRatio = if (displayResult.stats.homeCorners + displayResult.stats.awayCorners > 0)
                                displayResult.stats.homeCorners.toFloat() / (displayResult.stats.homeCorners + displayResult.stats.awayCorners)
                            else 0.5f
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        MatchStatBar(
                            label = "GK Saves",
                            homeVal = "${displayResult.stats.homeSaves}",
                            awayVal = "${displayResult.stats.awaySaves}",
                            homeRatio = if (displayResult.stats.homeSaves + displayResult.stats.awaySaves > 0)
                                displayResult.stats.homeSaves.toFloat() / (displayResult.stats.homeSaves + displayResult.stats.awaySaves)
                            else 0.5f
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        MatchStatBar(
                            label = "Fouls (Y/R Cards)",
                            homeVal = "${displayResult.stats.homeFouls} (${displayResult.stats.homeYellowCards}/${displayResult.stats.homeRedCards})",
                            awayVal = "${displayResult.stats.awayFouls} (${displayResult.stats.awayYellowCards}/${displayResult.stats.awayRedCards})",
                            homeRatio = if (displayResult.stats.homeFouls + displayResult.stats.awayFouls > 0)
                                displayResult.stats.homeFouls.toFloat() / (displayResult.stats.homeFouls + displayResult.stats.awayFouls)
                            else 0.5f
                        )
                    }
                }
            }
        }

        // Live In-Match Control Center (When match is in progress)
        if (!isFullTime && liveSession != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "IN-MATCH MANAGEMENT & TACTICS",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Simulation Steppers
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onStepMinute(1) },
                                modifier = Modifier.weight(1f).testTag("btn_step_1_minute"),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PitchDarkSurfaceVariant, contentColor = TextPrimary)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "+1'", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("+1'", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = { onStepMinute(15) },
                                modifier = Modifier.weight(1f).testTag("btn_step_15_minutes"),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PitchDarkSurfaceVariant, contentColor = TextPrimary)
                            ) {
                                Text("+15'", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            if (currentMinute < 45) {
                                Button(
                                    onClick = { onStepMinute(45 - currentMinute) },
                                    modifier = Modifier.weight(1.2f).testTag("btn_step_halftime"),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6366F1).copy(alpha = 0.25f), contentColor = Color(0xFFA5B4FC))
                                ) {
                                    Text("To HT", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Button(
                                onClick = onSimulateFullTime,
                                modifier = Modifier.weight(1.3f).testTag("btn_simulate_full_time"),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = Color.Black)
                            ) {
                                Icon(Icons.Default.FastForward, contentDescription = "FT", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("To FT", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Live Mentality Selector
                        Text(
                            text = "LIVE MENTALITY (${userMentality.displayName})",
                            color = TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Mentality.entries.forEach { m ->
                                val isSelected = m == userMentality
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onChangeMentality(m) },
                                    label = {
                                        Text(
                                            text = when (m) {
                                                Mentality.VERY_DEFENSIVE -> "V.Def"
                                                Mentality.DEFENSIVE -> "Def"
                                                Mentality.BALANCED -> "Bal"
                                                Mentality.ATTACKING -> "Att"
                                                Mentality.VERY_ATTACKING -> "V.Att"
                                            },
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = when (m) {
                                            Mentality.VERY_DEFENSIVE -> Color(0xFF0284C7)
                                            Mentality.DEFENSIVE -> Color(0xFF38BDF8)
                                            Mentality.BALANCED -> EmeraldAccent
                                            Mentality.ATTACKING -> Color(0xFFF43F5E)
                                            Mentality.VERY_ATTACKING -> Color(0xFFBE123C)
                                        },
                                        selectedLabelColor = Color.Black,
                                        containerColor = PitchDarkSurfaceVariant,
                                        labelColor = TextSecondary
                                    ),
                                    modifier = Modifier.weight(1f).testTag("live_mentality_${m.name}")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // In-Match Substitution and Tactical Instructions Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showSubDialog = true },
                                modifier = Modifier.weight(1f).testTag("btn_in_match_subs"),
                                shape = RoundedCornerShape(10.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.6f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldAccent)
                            ) {
                                Icon(Icons.Default.SwapHoriz, contentDescription = "Subs", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Subs ($userSubsCount/5)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = { showTacticsDialog = true },
                                modifier = Modifier.weight(1f).testTag("btn_in_match_tactics"),
                                shape = RoundedCornerShape(10.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.6f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF38BDF8))
                            ) {
                                Icon(Icons.Default.Tune, contentDescription = "Tactics", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Tactics", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Action Button: Commit Result and Advance (Always visible when match is finished)
        if (isFullTime) {
            item {
                Button(
                    onClick = onCommitAndContinue,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("commit_result_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldAccent,
                        contentColor = Color(0xFF042416)
                    )
                ) {
                    Icon(imageVector = Icons.Default.CheckCircle, contentDescription = "Commit")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "COMMIT RESULT & ADVANCE",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Timeline Commentary Header
        item {
            Text(
                text = "MATCH TIMELINE & COMMENTARY (${displayResult.events.size} events)",
                color = TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // Events Feed
        items(displayResult.events) { event ->
            MatchEventRow(event = event)
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // In-Match Substitutions Dialog
    if (showSubDialog && liveSession != null) {
        var selectedOutId by remember { mutableStateOf<String?>(null) }
        val activePlayers = if (isUserHome) liveSession.activeHomePlayers else liveSession.activeAwayPlayers
        val benchPlayers = if (isUserHome) liveSession.homeSubstitutes else liveSession.awaySubstitutes

        AlertDialog(
            onDismissRequest = { showSubDialog = false },
            title = {
                Text(
                    text = "Make In-Match Substitution ($userSubsCount/5 used)",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (userSubsCount >= 5) {
                        Text("Maximum of 5 substitutions already reached for this match.", color = WarningAmber, fontSize = 13.sp)
                    } else {
                        Text("1. Select player to take OFF:", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))

                        LazyColumn(modifier = Modifier.height(130.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(activePlayers) { p ->
                                val isSel = selectedOutId == p.id
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isSel) NegativeRed.copy(alpha = 0.25f) else PitchDarkSurfaceVariant)
                                        .border(1.dp, if (isSel) NegativeRed else PitchDarkCardBorder, RoundedCornerShape(6.dp))
                                        .clickable { selectedOutId = p.id }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${p.position.shortName} • ${p.name}", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        Text("STA ${p.stamina}", color = if (p.stamina < 60) WarningAmber else TextSecondary, fontSize = 11.sp)
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text("2. Select substitute to bring ON:", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))

                        if (benchPlayers.isEmpty()) {
                            Text("No substitutes available on the bench.", color = TextSecondary, fontSize = 12.sp)
                        } else {
                            LazyColumn(modifier = Modifier.height(130.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                items(benchPlayers) { sub ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(PitchDarkSurfaceVariant)
                                            .border(1.dp, PitchDarkCardBorder, RoundedCornerShape(6.dp))
                                            .clickable {
                                                if (selectedOutId != null) {
                                                    onMakeSubstitution(selectedOutId!!, sub.id)
                                                    showSubDialog = false
                                                }
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("${sub.position.shortName} • ${sub.name} (${sub.caFullFormatted})", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                            Text("SUB ON", color = EmeraldAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSubDialog = false }) {
                    Text("Close", color = EmeraldAccent)
                }
            },
            containerColor = PitchDarkSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }

    // In-Match Tactical Adjustments Dialog
    if (showTacticsDialog) {
        AlertDialog(
            onDismissRequest = { showTacticsDialog = false },
            title = {
                Text(
                    text = "Live Tactical Instructions",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Pressing Intensity
                    Text("PRESSING INTENSITY", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("Low Block", "Mid Block", "High Press", "Gegenpress").forEach { p ->
                            val isSel = userTactics.pressingIntensity == p
                            FilterChip(
                                selected = isSel,
                                onClick = { onChangeTactics(userTactics.copy(pressingIntensity = p)) },
                                label = { Text(p, fontSize = 10.sp) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = EmeraldAccent, selectedLabelColor = Color.Black),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Defensive Line
                    Text("DEFENSIVE LINE", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("Deep", "Standard", "High Line").forEach { l ->
                            val isSel = userTactics.defensiveLine == l
                            FilterChip(
                                selected = isSel,
                                onClick = { onChangeTactics(userTactics.copy(defensiveLine = l)) },
                                label = { Text(l, fontSize = 10.sp) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFF38BDF8), selectedLabelColor = Color.Black),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Counter-Attack Toggle
                    Text("TRANSITIONS", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(PitchDarkSurfaceVariant)
                            .clickable { onChangeTactics(userTactics.copy(counterAttack = !userTactics.counterAttack)) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Counter-Attack On Possession Win", color = TextPrimary, fontSize = 12.sp)
                        Text(
                            text = if (userTactics.counterAttack) "ENABLED" else "DISABLED",
                            color = if (userTactics.counterAttack) PositiveGreen else NegativeRed,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTacticsDialog = false }) {
                    Text("Done", color = EmeraldAccent)
                }
            },
            containerColor = PitchDarkSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }
}

@Composable
private fun MatchStatBar(label: String, homeVal: String, awayVal: String, homeRatio: Float) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = homeVal, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Text(text = label, color = TextSecondary, fontSize = 11.sp)
            Text(text = awayVal, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(modifier = Modifier.height(2.dp))
        LinearProgressIndicator(
            progress = { homeRatio.coerceIn(0.1f, 0.9f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = EmeraldAccent,
            trackColor = Color(0xFF38BDF8)
        )
    }
}
