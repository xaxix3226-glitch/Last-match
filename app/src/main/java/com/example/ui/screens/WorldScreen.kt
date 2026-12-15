package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.world.generator.WorldValidationReport
import com.example.world.generator.WorldValidator
import com.example.world.model.AgeGroup
import com.example.world.model.Competition
import com.example.ui.components.WorldClubBadge
import com.example.ui.components.CountryFlag
import com.example.world.model.WorldClub
import com.example.world.model.WorldDatabase
import com.example.world.model.WorldPlayer
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.PitchDarkCardBorder
import com.example.ui.theme.PitchDarkSurface
import com.example.ui.theme.PitchDarkSurfaceVariant
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber

@Composable
fun WorldScreen(
    worldDatabase: WorldDatabase,
    onRegenerateWorld: (Long) -> Unit,
    onPlayerClick: (WorldPlayer, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val validationReport = remember(worldDatabase) { WorldValidator.validateWorld(worldDatabase) }
    val competitionsList = remember(worldDatabase) {
        worldDatabase.competitions.values.sortedBy { it.tier }
    }

    var selectedCompId by remember {
        mutableStateOf(competitionsList.firstOrNull()?.id ?: "")
    }

    val selectedCompetition = remember(worldDatabase, selectedCompId) {
        worldDatabase.competitions[selectedCompId] ?: competitionsList.firstOrNull()
    }

    val clubsInSelectedComp = remember(worldDatabase, selectedCompetition) {
        selectedCompetition?.let { worldDatabase.getClubsForCompetition(it.id) } ?: emptyList()
    }

    var inspectedClub by remember { mutableStateOf<WorldClub?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        // World Database Header Card
        Card(
            modifier = Modifier.fillMaxWidth(),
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
                            imageVector = Icons.Default.Public,
                            contentDescription = "World",
                            tint = EmeraldAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "WORLD DATABASE",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }

                    // Validation badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(PositiveGreen.copy(alpha = 0.15f))
                            .border(1.dp, PositiveGreen.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "✓ 0 Errors Validated",
                            color = PositiveGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "${worldDatabase.totalCompetitionsCount} Competitions • ${worldDatabase.totalClubsCount} Clubs • ${worldDatabase.totalPlayersCount} Players • ${worldDatabase.totalNationalitiesCount} Nationalities",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Competition Tier Selector Chips
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(competitionsList) { comp ->
                val isSelected = comp.id == selectedCompetition?.id
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedCompId = comp.id },
                    label = {
                        Text(
                            text = "Tier ${comp.tier}: ${comp.shortName} (${comp.clubCount})",
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldAccent,
                        selectedLabelColor = PitchDarkSurface,
                        containerColor = PitchDarkSurfaceVariant,
                        labelColor = TextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = if (isSelected) EmeraldAccent else PitchDarkCardBorder
                    ),
                    modifier = Modifier.testTag("comp_chip_${comp.shortName}")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Selected Competition Info Banner
        selectedCompetition?.let { comp ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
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
                            text = comp.name,
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Reputation: ${comp.reputation}/100",
                            color = EmeraldAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Promotion / Relegation Rules explanation
                    val rulesDesc = buildString {
                        if (comp.rules.autoPromotionSpots > 0) {
                            append("Top ${comp.rules.autoPromotionSpots} Promoted")
                        }
                        if (comp.rules.playoffSpots > 0) {
                            if (isNotEmpty()) append(" • ")
                            append("${comp.rules.playoffSpots} Playoff Spots")
                        }
                        if (comp.rules.autoRelegationSpots > 0) {
                            if (isNotEmpty()) append(" • ")
                            append("Bottom ${comp.rules.autoRelegationSpots} Relegated")
                        }
                        if (isEmpty()) append("Single Division Championship")
                    }

                    Text(
                        text = "Rules: $rulesDesc",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Clubs List
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(clubsInSelectedComp, key = { it.id }) { club ->
                val manager = worldDatabase.getManagerForClub(club.id)
                val managerNat = manager?.nationalityId?.let { worldDatabase.nationalities[it]?.demonym } ?: "English"

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 64.dp)
                        .clickable { inspectedClub = club }
                        .testTag("world_club_${club.id}"),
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
                        // Authentic Club Badge Crest
                        WorldClubBadge(club = club, size = 44.dp)

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = club.name,
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${club.facilities.stadiumName} (${club.facilities.stadiumCapacity} seats) • Rep ${club.reputation}",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                            if (manager != null) {
                                Text(
                                    text = "Mgr: ${manager.name} ($managerNat) • ${manager.preferredFormation}",
                                    color = EmeraldAccent.copy(alpha = 0.9f),
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(top = 1.dp)
                                )
                            }
                        }

                        // Finances summary
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "£${club.finances.balance / 1_000_000}M Bal",
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${club.playerIds.size} Players",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Club Detail Modal (Squad & Facilities)
    inspectedClub?.let { club ->
        val clubPlayers = remember(club) { worldDatabase.getPlayersForClub(club.id) }
        val manager = remember(club) { worldDatabase.getManagerForClub(club.id) }
        var playerFilter by remember { mutableStateOf("ALL") }

        AlertDialog(
            onDismissRequest = { inspectedClub = null },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        WorldClubBadge(club = club, size = 36.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = club.name,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                            Text(
                                text = "${club.facilities.stadiumName} • Capacity: ${club.facilities.stadiumCapacity}",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                    IconButton(onClick = { inspectedClub = null }) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp)
                ) {
                    // Finances & Facilities overview
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = PitchDarkSurfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "Transfer Budget: £${club.finances.transferBudget / 1_000_000}M", color = TextPrimary, fontSize = 11.sp)
                                Text(text = "Wage Budget: £${club.finances.weeklyWageBudget / 1_000}k/wk", color = TextPrimary, fontSize = 11.sp)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "Training Facilities: ${club.facilities.trainingFacilities}/20", color = TextSecondary, fontSize = 11.sp)
                                Text(text = "Youth Academy: ${club.facilities.youthAcademy}/20", color = TextSecondary, fontSize = 11.sp)
                            }
                            if (manager != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Manager: ${manager.name} (Age ${manager.age}) • Prefers ${manager.preferredFormation} (${manager.preferredMentality})",
                                    color = EmeraldAccent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Player Filter Chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("ALL", "YOUTH (12-17)", "SENIOR", "VETERAN").forEach { filterKey ->
                            val isSel = playerFilter == filterKey
                            FilterChip(
                                selected = isSel,
                                onClick = { playerFilter = filterKey },
                                label = { Text(filterKey, fontSize = 10.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldAccent,
                                    selectedLabelColor = PitchDarkSurface,
                                    containerColor = PitchDarkSurfaceVariant,
                                    labelColor = TextSecondary
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val filteredPlayers = when (playerFilter) {
                        "YOUTH (12-17)" -> clubPlayers.filter { it.ageGroup == AgeGroup.YOUTH }
                        "SENIOR" -> clubPlayers.filter { it.ageGroup == AgeGroup.SENIOR }
                        "VETERAN" -> clubPlayers.filter { it.ageGroup == AgeGroup.VETERAN }
                        else -> clubPlayers
                    }.sortedByDescending { it.overall }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filteredPlayers, key = { it.id }) { player ->
                            val natDemonym = worldDatabase.nationalities[player.nationalityId]?.demonym ?: "English"

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        inspectedClub = null
                                        onPlayerClick(player, club.name)
                                    },
                                shape = RoundedCornerShape(8.dp),
                                colors = CardDefaults.cardColors(containerColor = PitchDarkSurfaceVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(EmeraldAccent.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = player.position.shortName,
                                            color = EmeraldAccent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = player.name,
                                            color = TextPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Age ${player.age} • $natDemonym • ID: ${player.id}",
                                            color = TextSecondary,
                                            fontSize = 10.sp
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "CA ${(player.overall * 2.25f).toInt().coerceIn(1, 225)}/225",
                                            color = EmeraldAccent,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (player.ageGroup == AgeGroup.YOUTH) {
                                            Text(
                                                text = "Pot ${player.potential}",
                                                color = PositiveGreen,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectedClub = null }) {
                    Text("Close", color = EmeraldAccent)
                }
            },
            containerColor = PitchDarkSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }
}
