package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Club
import com.example.data.model.CustomFormation
import com.example.data.model.Formation
import com.example.data.model.FormationSlot
import com.example.data.model.Player
import com.example.data.model.Position
import com.example.data.model.PositionCategory
import com.example.ui.components.PitchTacticalCanvas
import com.example.ui.components.PlayerRow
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
import kotlin.math.roundToInt

enum class SquadTab(val label: String) {
    FIRST_TEAM("First Team"),
    RESERVES("Reserves"),
    YOUTH("Youth"),
    STATS("Stats"),
    DEPTH("Depth"),
    MEDICAL("Medical"),
    TRAINING("Training")
}

enum class PositionFilter(val label: String, val category: PositionCategory?) {
    ALL("All", null),
    GK("GK", PositionCategory.GOALKEEPER),
    DEF("DEF", PositionCategory.DEFENDER),
    MID("MID", PositionCategory.MIDFIELDER),
    FWD("FWD", PositionCategory.FORWARD)
}

enum class SquadSortBy(val label: String) {
    CA("Current Ability"),
    SPEED("Speed / Pace"),
    PASSING("Passing"),
    SHOOTING("Shooting"),
    DEFENDING("Defending"),
    POTENTIAL("PA Potential"),
    AGE("Age"),
    FORM("Form"),
    FITNESS("Fitness"),
    MORALE("Morale")
}

@Composable
fun SquadScreen(
    userClub: Club,
    onPlayerClick: (Player) -> Unit = {},
    onOpenSquadManager: (() -> Unit)? = null,
    onUpdateTeamTraining: ((intensity: String, focus: String) -> Unit)? = null,
    onUpdatePlayerTraining: ((playerId: String, role: String, focus: String, intensity: String) -> Unit)? = null,
    onOpenYouthAcademy: (() -> Unit)? = null,
    onUpdatePlayerTreatment: ((playerId: String, treatment: com.example.domain.medical.TreatmentType) -> Unit)? = null,
    onToggleCautiousReturn: ((playerId: String, enabled: Boolean) -> Unit)? = null,
    onChangeFormation: ((Formation) -> Unit)? = null,
    onAutoPickLineup: (() -> Unit)? = null,
    onSaveSquad: (() -> Unit)? = null,
    onNavigateToTactics: (() -> Unit)? = null,
    onSwapPlayers: ((playerAId: String, playerBId: String) -> Unit)? = null,
    onSetCaptain: ((playerId: String) -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(SquadTab.FIRST_TEAM) }
    var selectedFilter by remember { mutableStateOf(PositionFilter.ALL) }
    var sortBy by remember { mutableStateOf(SquadSortBy.CA) }
    var sortAscending by remember { mutableStateOf(false) }

    // Interactive swapping state: selected player to swap with another player
    var selectedPlayerForSwapId by remember { mutableStateOf<String?>(null) }
    var formationMenuExpanded by remember { mutableStateOf(false) }
    var saveSuccessMessage by remember { mutableStateOf<String?>(null) }

    // Dialog state for editing a player's role and training
    var playerToEdit by remember { mutableStateOf<Player?>(null) }

    val starterIds = remember(userClub.startingLineupIds) { userClub.startingLineupIds.toSet() }
    val subIds = remember(userClub.substituteIds) { userClub.substituteIds.toSet() }

    val filteredSquad = remember(userClub.squad, selectedFilter, sortBy, sortAscending, starterIds) {
        val baseList = if (selectedFilter.category == null) {
            userClub.squad
        } else {
            userClub.squad.filter { it.position.category == selectedFilter.category }
        }

        val comparator = when (sortBy) {
            SquadSortBy.CA -> compareBy<Player> { it.ca225 }
            SquadSortBy.SPEED -> compareBy<Player> { it.pace }
            SquadSortBy.PASSING -> compareBy<Player> { it.passing }
            SquadSortBy.SHOOTING -> compareBy<Player> { it.shooting }
            SquadSortBy.DEFENDING -> compareBy<Player> { it.defending }
            SquadSortBy.POTENTIAL -> compareBy<Player> { it.pa225 }
            SquadSortBy.AGE -> compareBy<Player> { it.age }
            SquadSortBy.FORM -> compareBy<Player> { it.formRating }
            SquadSortBy.FITNESS -> compareBy<Player> { it.stamina }
            SquadSortBy.MORALE -> compareBy<Player> { it.morale }
        }

        if (sortAscending) {
            baseList.sortedWith(comparator)
        } else {
            baseList.sortedWith(comparator.reversed())
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PitchDarkBg)
            .padding(horizontal = 14.dp)
            .testTag("squad_screen")
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        // 1. TOP HEADER: Club identity on left, Transfer & Wage Budgets on right (as in reference image)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(PitchDarkSurfaceVariant)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
            }

            // Club Crest Placeholder / Badge
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFDC2626)) // Manchester United Red accent or primaryColor
                    .border(1.5.dp, Color(0xFFFBBF24), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = userClub.shortName.take(2).uppercase(),
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = userClub.name,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = userClub.divisionName,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Top Right Budgets: Transfer & Wage Budgets (neon green & cyan)
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = userClub.formattedTransferBudget,
                    color = Color(0xFF00FF87), // Neon Green
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Transfer Budget",
                    color = TextSecondary,
                    fontSize = 9.sp
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = userClub.formattedAnnualWageBudget,
                    color = Color(0xFF34D399), // Neon Cyan/Green
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Wage Budget",
                    color = TextSecondary,
                    fontSize = 9.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // 2. SQUAD TITLE & FORMATION SELECTOR ROW
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Squad",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )

            // Formation Dropdown Pill (e.g. "4-3-3 ⌄")
            Box {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { formationMenuExpanded = true }
                        .testTag("squad_formation_selector"),
                    color = PitchDarkSurfaceVariant,
                    border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = userClub.activeFormationDisplayName,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Select formation",
                            tint = Color(0xFF00FF87),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = formationMenuExpanded,
                    onDismissRequest = { formationMenuExpanded = false },
                    modifier = Modifier.background(PitchDarkSurface)
                ) {
                    Formation.entries.forEach { f ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = f.displayName,
                                    color = if (userClub.formation == f && userClub.activeCustomFormationId == null) Color(0xFF00FF87) else TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            onClick = {
                                onChangeFormation?.invoke(f)
                                formationMenuExpanded = false
                            }
                        )
                    }
                    if (userClub.customFormations.isNotEmpty()) {
                        userClub.customFormations.forEach { cf ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "✏️ ${cf.name}",
                                        color = if (userClub.activeCustomFormationId == cf.id) Color(0xFF00FF87) else TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                onClick = {
                                    formationMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 3. PILL TABS: [First Team] [Reserves] [Youth] + Secondary [Stats] [Depth] [Medical] [Training]
        val scrollState = rememberScrollState()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SquadTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isSelected) Color(0xFF00FF87) else PitchDarkSurfaceVariant
                        )
                        .clickable { selectedTab = tab }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                        .testTag("tab_${tab.name}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        color = if (isSelected) Color(0xFF0A0E17) else TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                    )
                }
            }
        }

        // Swapping hint banner
        AnimatedVisibility(visible = selectedPlayerForSwapId != null) {
            val swappingPlayer = userClub.squad.firstOrNull { it.id == selectedPlayerForSwapId }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF00FF87).copy(alpha = 0.15f),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF00FF87))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "⇄ Selected: ${swappingPlayer?.name} (${swappingPlayer?.position?.shortName}). Tap any player to swap!",
                        color = Color(0xFF00FF87),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = { selectedPlayerForSwapId = null }) {
                        Text("Cancel", color = TextSecondary, fontSize = 11.sp)
                    }
                }
            }
        }

        // Save confirmation toast
        AnimatedVisibility(visible = saveSuccessMessage != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                shape = RoundedCornerShape(8.dp),
                color = PositiveGreen.copy(alpha = 0.2f),
                border = androidx.compose.foundation.BorderStroke(1.dp, PositiveGreen)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = PositiveGreen, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = saveSuccessMessage ?: "", color = PositiveGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // TAB CONTENTS
        when (selectedTab) {
            SquadTab.FIRST_TEAM -> {
                FirstTeamPitchContent(
                    userClub = userClub,
                    selectedPlayerForSwapId = selectedPlayerForSwapId,
                    onSelectPlayerForSwap = { pId ->
                        if (selectedPlayerForSwapId == null) {
                            selectedPlayerForSwapId = pId
                        } else if (selectedPlayerForSwapId == pId) {
                            selectedPlayerForSwapId = null
                        } else {
                            onSwapPlayers?.invoke(selectedPlayerForSwapId!!, pId)
                            selectedPlayerForSwapId = null
                        }
                    },
                    onPlayerClick = onPlayerClick,
                    onAutoPickLineup = {
                        onAutoPickLineup?.invoke()
                        saveSuccessMessage = "Lineup auto-picked for best suitability!"
                    },
                    onNavigateToTactics = onNavigateToTactics,
                    onSaveSquad = {
                        onSaveSquad?.invoke()
                        saveSuccessMessage = "Squad selection saved successfully!"
                    }
                )
            }

            SquadTab.RESERVES -> {
                ReservesContent(
                    userClub = userClub,
                    onPlayerClick = onPlayerClick,
                    onPromoteToStarter = { pId ->
                        val currentStarters = userClub.startingLineupIds.toMutableList()
                        if (currentStarters.size == 11) {
                            currentStarters[10] = pId
                        } else {
                            currentStarters.add(pId)
                        }
                        onSwapPlayers?.invoke(pId, userClub.startingLineupIds.firstOrNull() ?: pId)
                    },
                    onPromoteToBench = { pId ->
                        val subs = userClub.substituteIds.toMutableList()
                        if (subs.size < 7) {
                            subs.add(pId)
                        } else {
                            subs[0] = pId
                        }
                        onSwapPlayers?.invoke(pId, userClub.substituteIds.firstOrNull() ?: pId)
                    }
                )
            }

            SquadTab.YOUTH -> {
                YouthSquadContent(
                    userClub = userClub,
                    onPlayerClick = onPlayerClick,
                    onOpenYouthAcademy = onOpenYouthAcademy
                )
            }

            SquadTab.STATS -> {
                SquadStatsContent(
                    userClub = userClub,
                    filteredSquad = filteredSquad,
                    starterIds = starterIds,
                    selectedFilter = selectedFilter,
                    onFilterChange = { selectedFilter = it },
                    sortBy = sortBy,
                    onSortChange = { sortBy = it },
                    sortAscending = sortAscending,
                    onToggleSortDirection = { sortAscending = !sortAscending },
                    onPlayerClick = onPlayerClick
                )
            }

            SquadTab.DEPTH -> {
                SquadDepthContent(userClub = userClub, onPlayerClick = onPlayerClick)
            }

            SquadTab.MEDICAL -> {
                MedicalCenterContent(
                    userClub = userClub,
                    onPlayerClick = onPlayerClick,
                    onUpdatePlayerTreatment = onUpdatePlayerTreatment,
                    onToggleCautiousReturn = onToggleCautiousReturn
                )
            }

            SquadTab.TRAINING -> {
                SquadTrainingContent(
                    userClub = userClub,
                    onPlayerClick = onPlayerClick,
                    onEditPlayer = { playerToEdit = it },
                    onUpdateTeamTraining = onUpdateTeamTraining
                )
            }
        }
    }

    // Role & Training Edit Dialog
    if (playerToEdit != null) {
        val targetPlayer = playerToEdit!!
        var selectedRole by remember { mutableStateOf(targetPlayer.role.ifBlank { targetPlayer.position.shortName }) }
        var selectedFocus by remember { mutableStateOf(targetPlayer.trainingFocus.ifBlank { "Balanced" }) }
        var selectedIntensity by remember { mutableStateOf(targetPlayer.trainingIntensity.ifBlank { "Normal" }) }

        AlertDialog(
            onDismissRequest = { playerToEdit = null },
            title = {
                Text(
                    text = "Player Development: ${targetPlayer.name}",
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = targetPlayer.playerSummaryString,
                        color = Color(0xFF00FF87),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "Positional Role", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    val roles = listOf("Standard", "Advanced", "Support", "Defend", "Playmaker", "Anchor")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(roles) { r ->
                            val isSel = selectedRole == r
                            FilterChip(
                                selected = isSel,
                                onClick = { selectedRole = r },
                                label = { Text(r, fontSize = 10.sp) },
                                modifier = Modifier.testTag("role_chip_$r")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "Training Intensity", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Half", "Normal", "Double").forEach { int ->
                            val isSel = selectedIntensity == int
                            FilterChip(
                                selected = isSel,
                                onClick = { selectedIntensity = int },
                                label = { Text(int, fontSize = 10.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdatePlayerTraining?.invoke(targetPlayer.id, selectedRole, selectedFocus, selectedIntensity)
                        playerToEdit = null
                    }
                ) {
                    Text("Save", color = Color(0xFF00FF87), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { playerToEdit = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            containerColor = PitchDarkSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }
}

/**
 * Screen 1 Pitch Presentation matching the reference image:
 * Real football pitch canvas with 11 starting players, player names on positions,
 * CA in neon green, Captain badge, and clearly separated Substitutes bench.
 */
@Composable
private fun FirstTeamPitchContent(
    userClub: Club,
    selectedPlayerForSwapId: String?,
    onSelectPlayerForSwap: (String) -> Unit,
    onPlayerClick: (Player) -> Unit,
    onAutoPickLineup: () -> Unit,
    onNavigateToTactics: (() -> Unit)?,
    onSaveSquad: () -> Unit
) {
    val starters = userClub.starters
    val slots = userClub.activeFormationSlots
    val captainId = userClub.captainPlayerId ?: starters.firstOrNull()?.id

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // FOOTBALL PITCH CARD
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(390.dp)
                    .testTag("pitch_card"),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val pitchWidth = maxWidth
                    val pitchHeight = maxHeight

                    // 1. Lush Green Pitch Canvas with mowing bands and pitch markings
                    PitchTacticalCanvas(
                        showTacticalGrid = false,
                        showTacticalLines = true,
                        modifier = Modifier.fillMaxSize()
                    )

                    // 2. Render each Starting Player Card at slot coordinates
                    slots.forEachIndexed { index, slot ->
                        val player = starters.getOrNull(index)
                        val isSelected = player != null && player.id == selectedPlayerForSwapId
                        val isCaptain = player != null && player.id == captainId

                        val cardW = 68.dp
                        val cardH = 46.dp

                        // Clamped positioning on pitch
                        val leftOffset = (pitchWidth - cardW) * slot.xPercent.coerceIn(0.04f, 0.96f)
                        val topOffset = (pitchHeight - cardH) * slot.yPercent.coerceIn(0.05f, 0.90f)

                        Box(
                            modifier = Modifier
                                .offset(x = leftOffset, y = topOffset)
                                .size(width = cardW, height = cardH)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isSelected) Color(0xFF00FF87).copy(alpha = 0.25f)
                                    else Color(0xFF0A0E17).copy(alpha = 0.92f)
                                )
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) Color(0xFF00FF87) else Color(0xFF1E293B),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    if (player != null) {
                                        onSelectPlayerForSwap(player.id)
                                    }
                                }
                                .testTag("pitch_player_slot_$index"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (player != null) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    // Top Row: Position pill + Captain badge
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(Color(0xFF00DC82))
                                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = player.position.shortName,
                                                color = Color(0xFF0A0E17),
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }

                                        if (isCaptain) {
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(Color(0xFFF59E0B))
                                                    .padding(horizontal = 3.dp, vertical = 1.dp)
                                            ) {
                                                Text(
                                                    text = "C",
                                                    color = Color.Black,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Black
                                                )
                                            }
                                        }

                                        if (player.injury.isInjured) {
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(Color(0xFFEF4444))
                                                    .padding(horizontal = 3.dp, vertical = 1.dp)
                                            ) {
                                                Text(
                                                    text = if (player.hasInjuryKnock) "!" else "+",
                                                    color = Color.White,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Black
                                                )
                                            }
                                        }
                                    }

                                    // Player Name (Last Name)
                                    Text(
                                        text = player.name.split(" ").lastOrNull() ?: player.name,
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    // Current Ability (CA) and Morale indicator dot
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = player.caFormatted,
                                            color = Color(0xFF00FF87),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(Color(player.moraleTier.statusColorHex))
                                        )
                                    }
                                }
                            } else {
                                // Empty Slot
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(text = slot.label, color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    Text(text = "Empty", color = WarningAmber, fontSize = 8.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // SUBSTITUTES SECTION (Beneath pitch, visually separated along halfway-line area)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("substitutes_card"),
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
                        Text(
                            text = "Substitutes",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${userClub.substitutes.size}/7",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (userClub.substitutes.isEmpty()) {
                        Text(
                            text = "No substitutes assigned. Tap players from Reserves to add to the bench.",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        val subScroll = rememberScrollState()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(subScroll),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            userClub.substitutes.forEach { sub ->
                                val isSelected = sub.id == selectedPlayerForSwapId
                                Box(
                                    modifier = Modifier
                                        .size(width = 66.dp, height = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (isSelected) Color(0xFF00FF87).copy(alpha = 0.25f)
                                            else PitchDarkSurfaceVariant
                                        )
                                        .border(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) Color(0xFF00FF87) else PitchDarkCardBorder,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable { onSelectPlayerForSwap(sub.id) }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                        .testTag("sub_card_${sub.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(Color(0xFF00DC82))
                                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                                            ) {
                                                Text(
                                                    text = sub.position.shortName,
                                                    color = Color(0xFF0A0E17),
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                            if (sub.injury.isInjured) {
                                                Spacer(modifier = Modifier.width(2.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(3.dp))
                                                        .background(Color(0xFFEF4444))
                                                        .padding(horizontal = 2.dp, vertical = 1.dp)
                                                ) {
                                                    Text(text = "+", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Black)
                                                }
                                            }
                                        }

                                        Text(
                                            text = sub.name.split(" ").lastOrNull() ?: sub.name,
                                            color = Color.White,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = sub.caFormatted,
                                                color = Color(0xFF00FF87),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(sub.moraleTier.statusColorHex))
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

        // ACTION BUTTONS ROW: [⇄ Auto Pick] [📋 Tactics] [💾 Save Squad]
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Auto Pick Button
                OutlinedButton(
                    onClick = onAutoPickLineup,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("squad_auto_pick_button"),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                ) {
                    Icon(imageVector = Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Auto Pick", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                // Tactics Shortcut Button
                if (onNavigateToTactics != null) {
                    OutlinedButton(
                        onClick = onNavigateToTactics,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("squad_tactics_button"),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                    ) {
                        Icon(imageVector = Icons.Default.DashboardCustomize, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "Tactics", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Save Squad Button (Filled Neon Green)
                Button(
                    onClick = onSaveSquad,
                    modifier = Modifier
                        .weight(1.2f)
                        .height(44.dp)
                        .testTag("squad_save_button"),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF00FF87),
                        contentColor = Color(0xFF0A0E17)
                    )
                ) {
                    Icon(imageVector = Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Save Squad", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

/**
 * Reserves tab showing squad members not in Starting XI or Bench,
 * formatted cleanly with full position name, age, CA out of 225, and promotion actions.
 */
@Composable
private fun ReservesContent(
    userClub: Club,
    onPlayerClick: (Player) -> Unit,
    onPromoteToStarter: (String) -> Unit,
    onPromoteToBench: (String) -> Unit
) {
    val reserves = userClub.reserves

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("reserves_list"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "RESERVE SQUAD (${reserves.size} Players)",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }

        if (reserves.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "All squad members are currently in the Starting XI or on the Bench.",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            items(reserves, key = { it.id }) { player ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlayerClick(player) }
                        .testTag("reserve_player_${player.id}"),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Position Pill
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(PitchDarkSurfaceVariant)
                                .border(1.dp, Color(0xFF00DC82).copy(alpha = 0.5f), RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = player.position.shortName,
                                color = Color(0xFF00DC82),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = player.name,
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${player.moraleTier.indicatorEmoji} ${player.moraleTier.displayName}",
                                    color = Color(player.moraleTier.statusColorHex),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = "${player.position.fullName} | Age ${player.age} | ${player.caFullFormatted}",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                            if (player.injury.isInjured) {
                                Text(
                                    text = "🚑 ${player.injury.injuryName ?: "Injured"} (~${player.injury.weeksRemaining} wks)",
                                    color = NegativeRed,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            } else if (player.moraleReason.isNotBlank()) {
                                Text(
                                    text = player.moraleReason,
                                    color = TextSecondary.copy(alpha = 0.8f),
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // Quick promotion buttons
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(
                                onClick = { onPromoteToStarter(player.id) },
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.height(30.dp),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp)
                            ) {
                                Text("→ XI", fontSize = 10.sp, color = Color(0xFF00FF87), fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onPromoteToBench(player.id) },
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.height(30.dp),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp)
                            ) {
                                Text("→ Sub", fontSize = 10.sp, color = TextPrimary)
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

/**
 * Youth Squad view displaying U19 prospects with CA out of 225 and potential ratings.
 */
@Composable
private fun YouthSquadContent(
    userClub: Club,
    onPlayerClick: (Player) -> Unit,
    onOpenYouthAcademy: (() -> Unit)?
) {
    val youthPlayers = userClub.youthPlayers.sortedByDescending { it.ca225 }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("youth_squad_list"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.School, contentDescription = null, tint = Color(0xFF00FF87), modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "YOUTH ACADEMY & PROSPECTS", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Young talents aged 12-18 developed through club scouting and academy training. Track Current Ability (CA) progression toward ceiling potential.",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                    if (onOpenYouthAcademy != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onOpenYouthAcademy,
                            shape = RoundedCornerShape(6.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF00FF87).copy(alpha = 0.5f))
                        ) {
                            Text("Open Full Youth Academy", fontSize = 11.sp, color = Color(0xFF00FF87), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "YOUTH PROSPECTS (${youthPlayers.size} Players)",
                color = TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }

        if (youthPlayers.isEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(text = "No players under age 19 currently in squad.", color = TextSecondary, fontSize = 12.sp)
                }
            }
        } else {
            items(youthPlayers, key = { it.id }) { youth ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlayerClick(youth) }
                        .testTag("youth_player_${youth.id}"),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = youth.name, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${youth.position.fullName} | Age ${youth.age} | ${youth.caFullFormatted}",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = youth.caFormatted,
                                color = Color(0xFF00FF87),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            val estMin = (youth.pa225 - 10).coerceAtLeast(youth.ca225)
                            Text(
                                text = "POT $estMin–${youth.pa225}",
                                color = WarningAmber,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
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

/**
 * Detailed Player Stats Content displaying attribute leaders, squad averages,
 * and individual player stat bars for Speed, Passing, Shooting, Defending, and Physical.
 */
@Composable
private fun SquadStatsContent(
    userClub: Club,
    filteredSquad: List<Player>,
    starterIds: Set<String>,
    selectedFilter: PositionFilter,
    onFilterChange: (PositionFilter) -> Unit,
    sortBy: SquadSortBy,
    onSortChange: (SquadSortBy) -> Unit,
    sortAscending: Boolean,
    onToggleSortDirection: () -> Unit,
    onPlayerClick: (Player) -> Unit
) {
    val allSquad = userClub.squad
    val fastestPlayer = remember(allSquad) { allSquad.maxByOrNull { it.pace } }
    val topPasser = remember(allSquad) { allSquad.maxByOrNull { it.passing } }
    val topShooter = remember(allSquad) { allSquad.maxByOrNull { it.shooting } }
    val topDefender = remember(allSquad) { allSquad.maxByOrNull { it.defending } }

    val avgPace = remember(allSquad) { if (allSquad.isNotEmpty()) allSquad.map { it.pace }.average().toInt() else 0 }
    val avgPassing = remember(allSquad) { if (allSquad.isNotEmpty()) allSquad.map { it.passing }.average().toInt() else 0 }
    val avgShooting = remember(allSquad) { if (allSquad.isNotEmpty()) allSquad.map { it.shooting }.average().toInt() else 0 }
    val avgDefending = remember(allSquad) { if (allSquad.isNotEmpty()) allSquad.map { it.defending }.average().toInt() else 0 }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("squad_stats_list"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Leaders & Squad Averages Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("squad_stat_leaders_card"),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "⚡ SQUAD ATTRIBUTE LEADERS",
                            color = Color(0xFF00FF87),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "${allSquad.size} PLAYERS",
                            color = TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatLeaderPill(modifier = Modifier.weight(1f), emoji = "⚡", title = "Speed", playerName = fastestPlayer?.name ?: "-", value = fastestPlayer?.pace ?: 0)
                        StatLeaderPill(modifier = Modifier.weight(1f), emoji = "🎯", title = "Passing", playerName = topPasser?.name ?: "-", value = topPasser?.passing ?: 0)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatLeaderPill(modifier = Modifier.weight(1f), emoji = "⚽", title = "Shooting", playerName = topShooter?.name ?: "-", value = topShooter?.shooting ?: 0)
                        StatLeaderPill(modifier = Modifier.weight(1f), emoji = "🛡️", title = "Defending", playerName = topDefender?.name ?: "-", value = topDefender?.defending ?: 0)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = PitchDarkSurfaceVariant
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TeamAvgItem(label = "Avg Speed", value = avgPace)
                            TeamAvgItem(label = "Avg Passing", value = avgPassing)
                            TeamAvgItem(label = "Avg Shooting", value = avgShooting)
                            TeamAvgItem(label = "Avg Defending", value = avgDefending)
                        }
                    }
                }
            }
        }

        // Filter & Sort Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(PositionFilter.entries) { filter ->
                            val isSelected = filter == selectedFilter
                            FilterChip(
                                selected = isSelected,
                                onClick = { onFilterChange(filter) },
                                label = { Text(filter.label, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFF00FF87),
                                    selectedLabelColor = Color(0xFF0A0E17),
                                    containerColor = PitchDarkSurfaceVariant,
                                    labelColor = TextSecondary
                                ),
                                modifier = Modifier.testTag("stats_filter_chip_${filter.label}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = onToggleSortDirection,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(PitchDarkSurfaceVariant)
                            .testTag("stats_sort_order_toggle")
                    ) {
                        Icon(
                            imageVector = if (sortAscending) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                            contentDescription = "Toggle sort direction",
                            tint = Color(0xFF00FF87),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Sort By Chips Row
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(SquadSortBy.entries) { s ->
                        val isSel = s == sortBy
                        FilterChip(
                            selected = isSel,
                            onClick = { onSortChange(s) },
                            label = { Text("Sort: ${s.label}", fontSize = 10.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF00FF87).copy(alpha = 0.3f),
                                selectedLabelColor = Color(0xFF00FF87),
                                containerColor = PitchDarkSurfaceVariant,
                                labelColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("stats_sort_chip_${s.name}")
                        )
                    }
                }
            }
        }

        // List of Players with detailed attributes
        items(
            items = filteredSquad,
            key = { it.id }
        ) { player ->
            PlayerDetailedStatCard(
                player = player,
                isStarter = player.id in starterIds,
                onClick = { onPlayerClick(player) }
            )
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun PlayerDetailedStatCard(
    player: Player,
    isStarter: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("squad_player_stat_card_${player.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isStarter) Color(0xFF00FF87).copy(alpha = 0.6f) else PitchDarkCardBorder
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Header Row: Position badge, Name, Age, Starter tag, CA/225
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF00DC82).copy(alpha = 0.2f))
                        .border(1.dp, Color(0xFF00DC82).copy(alpha = 0.5f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = player.position.shortName,
                        color = Color(0xFF00DC82),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = player.name,
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isStarter) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(PositiveGreen.copy(alpha = 0.2f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "XI",
                                    color = PositiveGreen,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Text(
                        text = "${player.position.fullName} | Age ${player.age} | ${player.caFullFormatted}",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Standardized Current Ability out of 225
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = player.caFormatted,
                        color = Color(0xFF00FF87),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "out of 225",
                        color = TextSecondary,
                        fontSize = 9.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Attribute Meters: Speed, Passing, Shooting, Defending, Physical
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                PlayerStatBar(label = "⚡ Speed (PAC)", value = player.pace)
                PlayerStatBar(label = "🎯 Passing (PAS)", value = player.passing)
                PlayerStatBar(label = "⚽ Shooting (SHO)", value = player.shooting)
                PlayerStatBar(label = "🛡️ Defending (DEF)", value = player.defending)
                PlayerStatBar(label = "💪 Physical (PHY)", value = player.stamina)
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Footer row: Form & Morale & Contract
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Form: %.1f".format(player.formRating),
                        color = if (player.formRating >= 7.0f) PositiveGreen else TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "• Morale: ${player.morale}%",
                        color = if (player.morale >= 75) PositiveGreen else WarningAmber,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    text = "Exp ${player.contractExpiryYear}",
                    color = TextSecondary,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
private fun PlayerStatBar(
    label: String,
    value: Int,
    modifier: Modifier = Modifier
) {
    val tierColor = when {
        value >= 80 -> PositiveGreen
        value >= 70 -> Color(0xFF00FF87)
        value >= 60 -> WarningAmber
        else -> NegativeRed
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = TextSecondary,
            modifier = Modifier.width(105.dp)
        )
        LinearProgressIndicator(
            progress = { (value.coerceIn(0, 100)) / 100f },
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = tierColor,
            trackColor = PitchDarkSurfaceVariant
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "$value",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = tierColor,
            modifier = Modifier.width(28.dp)
        )
    }
}

@Composable
private fun StatLeaderPill(
    emoji: String,
    title: String,
    playerName: String,
    value: Int,
    modifier: Modifier = Modifier
) {
    val tierColor = when {
        value >= 80 -> PositiveGreen
        value >= 70 -> Color(0xFF00FF87)
        value >= 60 -> WarningAmber
        else -> NegativeRed
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = PitchDarkSurfaceVariant,
        border = androidx.compose.foundation.BorderStroke(0.5.dp, PitchDarkCardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$emoji $title",
                    color = TextSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = playerName,
                    color = TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "$value",
                color = tierColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun TeamAvgItem(label: String, value: Int) {
    val tierColor = when {
        value >= 75 -> PositiveGreen
        value >= 68 -> Color(0xFF00FF87)
        value >= 60 -> WarningAmber
        else -> NegativeRed
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Medium)
        Text(text = "$value", color = tierColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

/**
 * Squad Depth Chart view
 */
@Composable
private fun SquadDepthContent(userClub: Club, onPlayerClick: (Player) -> Unit) {
    val positions = listOf(
        Position.GK, Position.LB, Position.CB, Position.RB,
        Position.DM, Position.CM, Position.AM,
        Position.LW, Position.RW, Position.ST
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "POSITIONAL DEPTH CHART",
                color = TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }

        items(positions) { pos ->
            val playersAtPos = userClub.squad
                .filter { it.position == pos }
                .sortedByDescending { it.ca225 }

            Card(
                modifier = Modifier.fillMaxWidth(),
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
                        Text(text = "${pos.fullName} (${pos.shortName})", color = Color(0xFF00FF87), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(text = "${playersAtPos.size} Players", color = TextSecondary, fontSize = 11.sp)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    if (playersAtPos.isEmpty()) {
                        Text(text = "⚠️ No natural ${pos.shortName} in squad! High priority need.", color = WarningAmber, fontSize = 12.sp)
                    } else {
                        playersAtPos.forEachIndexed { rank, p ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onPlayerClick(p) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (rank == 0) "1st Choice: " else "${rank + 1}th: ",
                                        color = if (rank == 0) PositiveGreen else TextSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = if (rank == 0) FontWeight.Bold else FontWeight.Normal
                                    )
                                    Text(text = p.name, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = "(${p.age}y)", color = TextSecondary, fontSize = 11.sp)
                                }

                                Text(text = p.caFormatted, color = Color(0xFF00FF87), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

/**
 * Squad Training & Roles View
 */
@Composable
private fun SquadTrainingContent(
    userClub: Club,
    onPlayerClick: (Player) -> Unit,
    onEditPlayer: (Player) -> Unit,
    onUpdateTeamTraining: ((intensity: String, focus: String) -> Unit)?
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(text = "TEAM TRAINING PROGRAM", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "Intensity: ${userClub.teamTrainingIntensity}", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Light", "Normal", "High").forEach { int ->
                            val isSel = userClub.teamTrainingIntensity.equals(int, ignoreCase = true)
                            FilterChip(
                                selected = isSel,
                                onClick = { onUpdateTeamTraining?.invoke(int, userClub.teamTrainingFocus) },
                                label = { Text(int, fontSize = 11.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        items(userClub.squad, key = { it.id }) { p ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onEditPlayer(p) },
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(text = p.name, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(text = "${p.position.fullName} | ${p.caFullFormatted}", color = TextSecondary, fontSize = 11.sp)
                        Text(text = "Role: ${p.role.ifBlank { p.position.shortName }} • Focus: ${p.trainingFocus}", color = Color(0xFF00FF87), fontSize = 10.sp)
                    }
                    IconButton(onClick = { onEditPlayer(p) }) {
                        Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit Training", tint = Color(0xFF00FF87))
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}
