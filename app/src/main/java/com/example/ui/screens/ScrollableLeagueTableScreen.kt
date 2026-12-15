package com.example.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Club
import com.example.data.model.Fixture
import com.example.data.model.LeagueStanding
import com.example.domain.league.LeagueTableCalculator
import com.example.ui.components.ClubBadge
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.PitchDarkCardBorder
import com.example.ui.theme.PitchDarkSurface
import com.example.ui.theme.PitchDarkSurfaceVariant
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber

/**
 * A dedicated scrollable league table screen that parses existing match results,
 * tracking points, goal difference, and games played with real-world football presentation.
 */
@Composable
fun ScrollableLeagueTableScreen(
    clubs: List<Club>,
    fixtures: List<Fixture>,
    userClubId: String,
    competitionName: String = "Premier League",
    onBack: (() -> Unit)? = null,
    onClubClick: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    // 1. Calculate live standings from completed match results using existing engine
    val standings = remember(clubs, fixtures, userClubId) {
        LeagueTableCalculator.calculateStandings(
            clubs = clubs,
            fixtures = fixtures,
            userClubId = userClubId
        )
    }

    val clubMap = remember(clubs) { clubs.associateBy { it.id } }

    // Recent form map (last 5 results per club from played fixtures)
    val formMap = remember(fixtures) {
        val completed = fixtures.filter { it.isPlayed && it.result != null }.sortedBy { it.matchday }
        val map = mutableMapOf<String, MutableList<String>>()
        for (f in completed) {
            val res = f.result ?: continue
            val homeList = map.getOrPut(f.homeClubId) { mutableListOf() }
            val awayList = map.getOrPut(f.awayClubId) { mutableListOf() }
            when {
                res.homeScore > res.awayScore -> {
                    homeList.add("W")
                    awayList.add("L")
                }
                res.homeScore < res.awayScore -> {
                    homeList.add("L")
                    awayList.add("W")
                }
                else -> {
                    homeList.add("D")
                    awayList.add("D")
                }
            }
        }
        map.mapValues { (_, results) -> results.takeLast(5) }
    }

    // Leader & Stats Summary
    val leader = standings.firstOrNull()
    val totalGoalsScored = remember(fixtures) {
        fixtures.filter { it.isPlayed && it.result != null }.sumOf { (it.result?.homeScore ?: 0) + (it.result?.awayScore ?: 0) }
    }
    val matchesPlayedCount = remember(fixtures) { fixtures.count { it.isPlayed } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0F1D))
            .padding(horizontal = 12.dp)
            .testTag("scrollable_league_table_screen")
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        // Top Navigation Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp).testTag("btn_back_league_table")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = competitionName,
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "$matchesPlayedCount Matches Completed • $totalGoalsScored Goals",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }

            // Trophy Accolade Pill
            Surface(
                color = EmeraldAccent.copy(alpha = 0.15f),
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = EmeraldAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = leader?.shortName ?: "TBD",
                        color = EmeraldAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Quick Highlights Row (Leader, User Position, Avg Goals)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val userStandingIdx = standings.indexOfFirst { it.isUserClub }
            val userPos = if (userStandingIdx >= 0) userStandingIdx + 1 else "-"

            SummaryMetricCard(
                label = "LEADER",
                value = leader?.clubName ?: "TBD",
                subtext = "${leader?.points ?: 0} Pts • GD ${leader?.goalDifference ?: 0}",
                accentColor = EmeraldAccent,
                modifier = Modifier.weight(1f)
            )

            SummaryMetricCard(
                label = "YOUR POSITION",
                value = "#$userPos",
                subtext = standings.firstOrNull { it.isUserClub }?.let { "${it.points} Pts (${it.played} Pld)" } ?: "N/A",
                accentColor = if (userStandingIdx in 0..3) PositiveGreen else WarningAmber,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Qualification Zone Legend Pill Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ZoneLegendItem(color = Color(0xFF38BDF8), label = "Champions League (1-4)")
            ZoneLegendItem(color = Color(0xFFFB923C), label = "Europa League (5)")
            ZoneLegendItem(color = Color(0xFF34D399), label = "Conference League (6)")
            ZoneLegendItem(color = Color(0xFFEF4444), label = "Relegation (18-20)")
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Horizontal Scrollable Container for dense Table Header & Rows
        val horizontalScrollState = rememberScrollState()

        Card(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
            border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Table Column Header (Horizontal Scroll synced)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF131D31))
                        .horizontalScroll(horizontalScrollState)
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    LeagueTableHeaderRow()
                }

                // Table Rows (Scrollable list of clubs)
                LazyColumn(
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(standings, key = { _, s -> s.clubId }) { index, standing ->
                        val pos = index + 1
                        val form = formMap[standing.clubId] ?: emptyList()
                        val clubObj = clubMap[standing.clubId]

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(horizontalScrollState)
                                .clickable { onClubClick?.invoke(standing.clubId) }
                                .testTag("table_row_${standing.clubId}")
                        ) {
                            LeagueTableRow(
                                position = pos,
                                standing = standing,
                                club = clubObj,
                                form = form,
                                isUserClub = standing.isUserClub
                            )
                        }

                        // Divider line
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(0.5.dp)
                                .background(Color(0xFF1E293B))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricCard(
    label: String,
    value: String,
    subtext: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(text = label, color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = value, color = accentColor, fontSize = 14.sp, fontWeight = FontWeight.Black, maxLines = 1)
            Spacer(modifier = Modifier.height(1.dp))
            Text(text = subtext, color = TextSecondary, fontSize = 10.sp)
        }
    }
}

@Composable
private fun ZoneLegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = label, color = TextSecondary, fontSize = 10.sp)
    }
}

@Composable
private fun LeagueTableHeaderRow() {
    Row(
        modifier = Modifier.width(660.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = "#", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(28.dp), textAlign = TextAlign.Center)
        Text(text = "CLUB", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(180.dp))
        Text(text = "PLD", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(36.dp), textAlign = TextAlign.Center)
        Text(text = "W", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(32.dp), textAlign = TextAlign.Center)
        Text(text = "D", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(32.dp), textAlign = TextAlign.Center)
        Text(text = "L", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(32.dp), textAlign = TextAlign.Center)
        Text(text = "GF", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(36.dp), textAlign = TextAlign.Center)
        Text(text = "GA", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(36.dp), textAlign = TextAlign.Center)
        Text(text = "GD", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(44.dp), textAlign = TextAlign.Center)
        Text(text = "PTS", color = EmeraldAccent, fontSize = 11.sp, fontWeight = FontWeight.Black, modifier = Modifier.width(46.dp), textAlign = TextAlign.Center)
        Text(text = "FORM", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(120.dp), textAlign = TextAlign.Center)
    }
}

@Composable
private fun LeagueTableRow(
    position: Int,
    standing: LeagueStanding,
    club: Club?,
    form: List<String>,
    isUserClub: Boolean
) {
    val zoneColor = when {
        position <= 4 -> Color(0xFF38BDF8) // UCL
        position == 5 -> Color(0xFFFB923C) // UEL
        position == 6 -> Color(0xFF34D399) // UECL
        position >= 18 -> Color(0xFFEF4444) // Relegation
        else -> Color.Transparent
    }

    val rowBg = if (isUserClub) EmeraldAccent.copy(alpha = 0.12f) else Color.Transparent

    Row(
        modifier = Modifier
            .width(660.dp)
            .background(rowBg)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Position indicator with colored zone stripe
        Row(
            modifier = Modifier.width(28.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (zoneColor != Color.Transparent) {
                Box(
                    modifier = Modifier
                        .size(width = 3.dp, height = 14.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(zoneColor)
                )
                Spacer(modifier = Modifier.width(3.dp))
            }
            Text(
                text = "$position",
                color = if (isUserClub) EmeraldAccent else TextPrimary,
                fontSize = 12.sp,
                fontWeight = if (isUserClub) FontWeight.Black else FontWeight.Bold
            )
        }

        // Club Crest Badge + Club Name
        Row(
            modifier = Modifier.width(180.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (club != null) {
                ClubBadge(club = club, size = 26.dp)
            } else {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(standing.primaryColor)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = standing.shortName.take(3),
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = standing.clubName,
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = if (isUserClub) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
                if (isUserClub) {
                    Text(text = "YOUR CLUB", color = EmeraldAccent, fontSize = 8.sp, fontWeight = FontWeight.Black)
                }
            }
        }

        // Played
        Text(text = "${standing.played}", color = TextPrimary, fontSize = 12.sp, modifier = Modifier.width(36.dp), textAlign = TextAlign.Center)

        // Won, Drawn, Lost
        Text(text = "${standing.won}", color = TextSecondary, fontSize = 12.sp, modifier = Modifier.width(32.dp), textAlign = TextAlign.Center)
        Text(text = "${standing.drawn}", color = TextSecondary, fontSize = 12.sp, modifier = Modifier.width(32.dp), textAlign = TextAlign.Center)
        Text(text = "${standing.lost}", color = TextSecondary, fontSize = 12.sp, modifier = Modifier.width(32.dp), textAlign = TextAlign.Center)

        // Goals For & Goals Against
        Text(text = "${standing.goalsFor}", color = TextSecondary, fontSize = 11.sp, modifier = Modifier.width(36.dp), textAlign = TextAlign.Center)
        Text(text = "${standing.goalsAgainst}", color = TextSecondary, fontSize = 11.sp, modifier = Modifier.width(36.dp), textAlign = TextAlign.Center)

        // Goal Difference (+/-)
        val gd = standing.goalDifference
        val gdFormatted = if (gd > 0) "+$gd" else "$gd"
        val gdColor = when {
            gd > 0 -> PositiveGreen
            gd < 0 -> Color(0xFFF87171)
            else -> TextSecondary
        }
        Text(
            text = gdFormatted,
            color = gdColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(44.dp),
            textAlign = TextAlign.Center
        )

        // Points
        Text(
            text = "${standing.points}",
            color = if (isUserClub) EmeraldAccent else Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.width(46.dp),
            textAlign = TextAlign.Center
        )

        // Recent Form (Last 5 matches with W/D/L colored dots)
        Row(
            modifier = Modifier.width(120.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (form.isEmpty()) {
                Text(text = "-", color = TextSecondary, fontSize = 11.sp)
            } else {
                form.forEach { res ->
                    val (dotColor, dotTextColor) = when (res) {
                        "W" -> PositiveGreen to Color.Black
                        "D" -> WarningAmber to Color.Black
                        else -> Color(0xFFEF4444) to Color.White
                    }
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 2.dp)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = res,
                            color = dotTextColor,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    }
}
