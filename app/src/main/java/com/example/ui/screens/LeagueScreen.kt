package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.model.Player
import com.example.domain.history.AllTimeRecord
import com.example.domain.history.AwardCeremonyData
import com.example.domain.market.PlayerMarketValueCalculator
import com.example.domain.transfer.TransferHistoryRecord
import com.example.ui.components.ClubBadge
import com.example.ui.components.LeagueTableComponent
import androidx.compose.material.icons.filled.TableChart
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.PitchDarkCardBorder
import com.example.ui.theme.PitchDarkSurface
import com.example.ui.theme.PitchDarkSurfaceVariant
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun LeagueScreen(
    standings: List<LeagueStanding>,
    fixtures: List<Fixture>,
    clubs: List<Club>,
    currentMatchday: Int,
    userClubId: String,
    allTimeRecords: List<AllTimeRecord> = emptyList(),
    awardCeremonies: List<AwardCeremonyData> = emptyList(),
    transferHistory: List<TransferHistoryRecord> = emptyList(),
    retiredPlayers: List<Player> = emptyList(),
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Standings, 1 = Fixtures, 2 = Awards & Records
    var inspectedMatchday by remember { mutableIntStateOf(currentMatchday.coerceIn(1, 38)) }
    var showScrollableTableScreen by remember { mutableStateOf(false) }
    var isDetailedView by remember { mutableStateOf(true) }

    if (showScrollableTableScreen) {
        ScrollableLeagueTableScreen(
            clubs = clubs,
            fixtures = fixtures,
            userClubId = userClubId,
            onBack = { showScrollableTableScreen = false }
        )
        return
    }

    val clubMap = remember(clubs) { clubs.associateBy { it.id } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        // Tabs: Standings vs Fixtures vs Awards & Records
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = PitchDarkSurface,
            contentColor = EmeraldAccent,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = EmeraldAccent
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, PitchDarkCardBorder, RoundedCornerShape(12.dp))
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("LEAGUE TABLE", fontWeight = FontWeight.Bold, fontSize = 11.sp) },
                modifier = Modifier.testTag("tab_league_table")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("FIXTURES", fontWeight = FontWeight.Bold, fontSize = 11.sp) },
                modifier = Modifier.testTag("tab_league_fixtures")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("AWARDS & RECORDS", fontWeight = FontWeight.Bold, fontSize = 11.sp) },
                modifier = Modifier.testTag("tab_league_awards_records")
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (selectedTab == 0) {
            // Action button & view toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isDetailedView,
                        onClick = { isDetailedView = true },
                        label = { Text("Detailed Table", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldAccent.copy(alpha = 0.2f),
                            selectedLabelColor = EmeraldAccent,
                            containerColor = PitchDarkSurface,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isDetailedView,
                            borderColor = if (isDetailedView) EmeraldAccent else PitchDarkCardBorder
                        ),
                        modifier = Modifier.testTag("chip_table_detailed")
                    )

                    FilterChip(
                        selected = !isDetailedView,
                        onClick = { isDetailedView = false },
                        label = { Text("Compact", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldAccent.copy(alpha = 0.2f),
                            selectedLabelColor = EmeraldAccent,
                            containerColor = PitchDarkSurface,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = !isDetailedView,
                            borderColor = if (!isDetailedView) EmeraldAccent else PitchDarkCardBorder
                        ),
                        modifier = Modifier.testTag("chip_table_compact")
                    )
                }

                androidx.compose.material3.OutlinedButton(
                    onClick = { showScrollableTableScreen = true },
                    modifier = Modifier.testTag("btn_open_scrollable_table"),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(
                        Icons.Default.TableChart,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = EmeraldAccent
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "Fullscreen",
                        color = EmeraldAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            if (isDetailedView) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        LeagueTableComponent(
                            standings = standings,
                            fixtures = fixtures,
                            clubs = clubs,
                            userClubId = userClubId,
                            showForm = true,
                            showZoneLegend = true
                        )
                    }
                    item {
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            } else {
                // Compact Standings Table
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Table Column Headers
                    item {
                        Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "#", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(22.dp))
                        Text(text = "CLUB", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(text = "PLD", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(30.dp), textAlign = TextAlign.Center)
                        Text(text = "W", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(24.dp), textAlign = TextAlign.Center)
                        Text(text = "D", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(24.dp), textAlign = TextAlign.Center)
                        Text(text = "L", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(24.dp), textAlign = TextAlign.Center)
                        Text(text = "GD", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(32.dp), textAlign = TextAlign.Center)
                        Text(text = "PTS", color = EmeraldAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(32.dp), textAlign = TextAlign.Center)
                    }
                }

                itemsIndexed(standings, key = { _, s -> s.clubId }) { index, standing ->
                    val pos = index + 1
                    val isUser = standing.isUserClub

                    val zoneColor = when {
                        pos <= 4 -> EmeraldAccent // Champions qualification zone
                        pos >= 18 -> Color(0xFFEF4444) // Relegation zone
                        else -> Color.Transparent
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("standing_row_${standing.clubId}"),
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isUser) EmeraldAccent.copy(alpha = 0.15f) else PitchDarkSurface
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isUser) EmeraldAccent.copy(alpha = 0.8f) else PitchDarkCardBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Position number with qualification stripe
                            Row(
                                modifier = Modifier.width(22.dp),
                                verticalAlignment = Alignment.CenterVertically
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
                                    text = "$pos",
                                    color = if (isUser) EmeraldAccent else TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = if (isUser) FontWeight.Bold else FontWeight.Medium
                                )
                            }

                            // Club Crest Badge & Name
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val clubObj = clubMap[standing.clubId]
                                if (clubObj != null) {
                                    ClubBadge(club = clubObj, size = 22.dp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text(
                                    text = standing.clubName,
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = if (isUser) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1
                                )
                                if (isUser) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(EmeraldAccent)
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    ) {
                                        Text(text = "YOU", color = Color(0xFF042416), fontSize = 9.sp, fontWeight = FontWeight.Black)
                                    }
                                }
                            }

                            Text(text = "${standing.played}", color = TextSecondary, fontSize = 12.sp, modifier = Modifier.width(30.dp), textAlign = TextAlign.Center)
                            Text(text = "${standing.won}", color = TextSecondary, fontSize = 12.sp, modifier = Modifier.width(24.dp), textAlign = TextAlign.Center)
                            Text(text = "${standing.drawn}", color = TextSecondary, fontSize = 12.sp, modifier = Modifier.width(24.dp), textAlign = TextAlign.Center)
                            Text(text = "${standing.lost}", color = TextSecondary, fontSize = 12.sp, modifier = Modifier.width(24.dp), textAlign = TextAlign.Center)

                            val gdText = if (standing.goalDifference > 0) "+${standing.goalDifference}" else "${standing.goalDifference}"
                            Text(text = gdText, color = TextSecondary, fontSize = 12.sp, modifier = Modifier.width(32.dp), textAlign = TextAlign.Center)

                            Text(
                                text = "${standing.points}",
                                color = if (isUser) EmeraldAccent else TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.width(32.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    } else if (selectedTab == 1) {
            // Matchday Fixtures & Results Browser
            Column(modifier = Modifier.fillMaxSize()) {
                // Matchday Selector
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { inspectedMatchday = (inspectedMatchday - 1).coerceAtLeast(1) },
                            enabled = inspectedMatchday > 1,
                            modifier = Modifier.testTag("btn_prev_matchday")
                        ) {
                            Icon(imageVector = Icons.Default.ChevronLeft, contentDescription = "Previous Matchday", tint = TextPrimary)
                        }

                        Text(
                            text = "Matchday $inspectedMatchday / 38",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )

                        IconButton(
                            onClick = { inspectedMatchday = (inspectedMatchday + 1).coerceAtMost(38) },
                            enabled = inspectedMatchday < 38,
                            modifier = Modifier.testTag("btn_next_matchday")
                        ) {
                            Icon(imageVector = Icons.Default.ChevronRight, contentDescription = "Next Matchday", tint = TextPrimary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val matchdayFixtures = fixtures.filter { it.matchday == inspectedMatchday }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(matchdayFixtures, key = { it.id }) { fix ->
                        val homeClub = clubMap[fix.homeClubId]
                        val awayClub = clubMap[fix.awayClubId]
                        val isUserMatch = fix.homeClubId == userClubId || fix.awayClubId == userClubId

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isUserMatch) EmeraldAccent.copy(alpha = 0.12f) else PitchDarkSurface
                            ),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isUserMatch) EmeraldAccent.copy(alpha = 0.6f) else PitchDarkCardBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Home Club
                                Text(
                                    text = homeClub?.name ?: fix.homeClubId,
                                    color = if (fix.homeClubId == userClubId) EmeraldAccent else TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = if (fix.homeClubId == userClubId) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.Start
                                )

                                // Score or VS
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(PitchDarkSurfaceVariant)
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (fix.result != null) {
                                        Text(
                                            text = "${fix.result.homeScore} - ${fix.result.awayScore}",
                                            color = EmeraldAccent,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    } else {
                                        Text(
                                            text = "VS",
                                            color = TextSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                // Away Club
                                Text(
                                    text = awayClub?.name ?: fix.awayClubId,
                                    color = if (fix.awayClubId == userClubId) EmeraldAccent else TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = if (fix.awayClubId == userClubId) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.End
                                )
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        } else {
            // Awards, Records, Transfers & Hall of Fame Tab
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("awards_and_records_view"),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Section 1: Annual Awards Ceremony
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("awards_ceremony_section_card"),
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
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.EmojiEvents,
                                        contentDescription = "Annual Awards",
                                        tint = EmeraldAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "ANNUAL FOOTBALL HONOURS",
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp
                                    )
                                }

                                if (awardCeremonies.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(EmeraldAccent.copy(alpha = 0.2f))
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "Season ${awardCeremonies.last().seasonYear}",
                                            color = EmeraldAccent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            if (awardCeremonies.isEmpty()) {
                                Text(
                                    text = "The Ballon d'Or, Golden Boot, Player of the Season, Young Player of the Season, and Goalkeeper of the Season will be awarded at the end of Matchday 38 based on official performance statistics and match ratings.",
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                            } else {
                                awardCeremonies.forEach { ceremony ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = CardDefaults.cardColors(containerColor = PitchDarkSurfaceVariant),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = ceremony.awardTitle,
                                                    color = EmeraldAccent,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = ceremony.winner.headlineStat,
                                                    color = PositiveGreen,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }

                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "${ceremony.winner.playerName} (${ceremony.winner.clubName})",
                                                color = TextPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = ceremony.description,
                                                color = TextSecondary,
                                                fontSize = 11.sp
                                            )

                                            if (ceremony.runnersUp.isNotEmpty()) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = "Runners-up: " + ceremony.runnersUp.joinToString(", ") { "${it.playerName} (${it.clubName})" },
                                                    color = TextSecondary,
                                                    fontSize = 10.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Section 2: All-Time League Records
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("all_time_records_card"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.MilitaryTech,
                                    contentDescription = "Records",
                                    tint = EmeraldAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "ALL-TIME LEAGUE RECORDS",
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            if (allTimeRecords.isEmpty()) {
                                Text(
                                    text = "Records are continuously tracked and established as matches are played and transfers completed.",
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                            } else {
                                allTimeRecords.forEach { record ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 5.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = record.title,
                                                color = TextPrimary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "${record.holderName} • ${record.secondaryInfo}",
                                                color = TextSecondary,
                                                fontSize = 10.sp
                                            )
                                        }
                                        Text(
                                            text = record.valueFormatted,
                                            color = EmeraldAccent,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Section 3: Completed Transfers Across All Clubs
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("completed_transfers_card"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.SwapHoriz,
                                    contentDescription = "Transfers",
                                    tint = EmeraldAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "COMPLETED TRANSFERS (ALL CLUBS)",
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp
                                    )
                                    Text(
                                        text = "Tracking how rival AI clubs strengthen their squads",
                                        color = TextSecondary,
                                        fontSize = 10.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            if (transferHistory.isEmpty()) {
                                Text(
                                    text = "No completed transfers logged yet this season. AI clubs will negotiate and conclude transfers across domestic and international windows.",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            } else {
                                transferHistory.take(15).forEach { transfer ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = CardDefaults.cardColors(containerColor = PitchDarkSurfaceVariant),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = transfer.playerName,
                                                    color = TextPrimary,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "${transfer.fromClubName} ➔ ${transfer.toClubName}",
                                                    color = TextSecondary,
                                                    fontSize = 10.sp
                                                )
                                                if (transfer.details.isNotEmpty()) {
                                                    Text(
                                                        text = transfer.details,
                                                        color = TextSecondary.copy(alpha = 0.7f),
                                                        fontSize = 9.sp
                                                    )
                                                }
                                            }

                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = if (transfer.type == com.example.domain.transfer.TransferType.LOAN) "Loan" else PlayerMarketValueCalculator.formatCurrency(transfer.fee),
                                                    color = PositiveGreen,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = transfer.date,
                                                    color = TextSecondary,
                                                    fontSize = 9.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Section 4: Club Honours & Trophy Cabinet
                item {
                    val clubsWithHonours = clubs.filter { it.honours.isNotEmpty() }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("club_honours_card"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = "Club Honours",
                                    tint = EmeraldAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "CLUB HONOURS & TROPHIES",
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            if (clubsWithHonours.isEmpty()) {
                                Text(
                                    text = "Honours will be officially archived upon completion of each championship season.",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            } else {
                                clubsWithHonours.forEach { club ->
                                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                        Text(
                                            text = club.name,
                                            color = TextPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        club.honours.forEach { h ->
                                            Text(
                                                text = "• ${h.competitionName} (${h.year}) - ${h.title}",
                                                color = PositiveGreen,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Section 5: Hall of Fame (Retired Players)
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("retired_players_card"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = "Retired Legends",
                                    tint = EmeraldAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "HALL OF FAME & RETIRED LEGENDS",
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            if (retiredPlayers.isEmpty()) {
                                Text(
                                    text = "All active squad members are currently competing. Players retiring from age 30+ permanently retain their career statistics, honours, and records in the Hall of Fame.",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            } else {
                                retiredPlayers.forEach { retired ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "${retired.name} (${retired.position.shortName})",
                                                color = TextPrimary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Retired at age ${retired.age} • ${retired.stats.appearances} Apps, ${retired.stats.goals} Goals",
                                                color = TextSecondary,
                                                fontSize = 10.sp
                                            )
                                        }

                                        Text(
                                            text = "Retired",
                                            color = TextSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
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
    }
}
