package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Club
import com.example.data.model.Formation
import com.example.data.model.FormationSlot
import com.example.data.model.Player
import com.example.data.model.PositionCategory
import com.example.domain.tactics.PlayerRole
import com.example.domain.tactics.RoleSuitabilityCalculator
import com.example.ui.components.PitchTacticalCanvas
import com.example.ui.components.SquadPositioningDock
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NegativeRed
import com.example.ui.theme.PitchDarkBg
import com.example.ui.theme.PitchDarkCardBorder
import com.example.ui.theme.PitchDarkSurface
import com.example.ui.theme.PitchDarkSurfaceVariant
import com.example.ui.theme.PositionDEF
import com.example.ui.theme.PositionFWD
import com.example.ui.theme.PositionGK
import com.example.ui.theme.PositionMID
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import kotlin.math.roundToInt

enum class PitchDisplayMode {
    ROLE_AND_CA,
    NAME_AND_POS,
    STAMINA_AND_FITNESS
}

/**
 * Visual Football Pitch screen layout using a rich Canvas and Tactical Grid,
 * allowing users to visually inspect, drag, and position their squad members in formations.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DraggablePitchScreen(
    userClub: Club,
    onBack: () -> Unit,
    onAssignPlayerToSlot: (slotIndex: Int, playerId: String) -> Unit,
    onUpdatePlayerRole: (playerId: String, role: String) -> Unit,
    onChangeFormation: (Formation) -> Unit,
    onAutoPickLineup: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val squadMap = remember(userClub.squad) { userClub.squad.associateBy { it.id } }
    var selectedFormation by remember { mutableStateOf(userClub.formation) }
    var selectedSlotIndex by remember { mutableStateOf(0) }
    var showTacticalGrid by remember { mutableStateOf(false) }
    var showTacticalLines by remember { mutableStateOf(true) }
    var displayMode by remember { mutableStateOf(PitchDisplayMode.ROLE_AND_CA) }

    // Dynamic draggable slot coordinates (X: 0.0 to 1.0, Y: 0.0 to 1.0)
    val slotPositions = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }

    // Initialize/Reset coordinates whenever formation changes
    LaunchedEffect(selectedFormation) {
        slotPositions.clear()
        selectedFormation.slots.forEach { slot ->
            slotPositions[slot.slotIndex] = Pair(slot.xPercent, slot.yPercent)
        }
    }

    val currentStarters = remember(userClub.startingLineupIds, squadMap) {
        userClub.startingLineupIds.mapNotNull { squadMap[it] }
    }

    val selectedSlot = selectedFormation.slots.getOrNull(selectedSlotIndex)
        ?: selectedFormation.slots.first()
    val selectedPlayer = currentStarters.getOrNull(selectedSlotIndex)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.DashboardCustomize,
                            contentDescription = "Tactical Pitch",
                            tint = EmeraldAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Tactical Pitch & Positioning",
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${userClub.shortName} • ${selectedFormation.displayName} • ${if (showTacticalGrid) "Grid Zones Mode" else "Canvas Pitch"}",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("draggable_pitch_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                },
                actions = {
                    // Toggle Canvas vs Grid Mode
                    IconButton(
                        onClick = { showTacticalGrid = !showTacticalGrid },
                        modifier = Modifier.testTag("toggle_pitch_grid_button")
                    ) {
                        Icon(
                            imageVector = if (showTacticalGrid) Icons.Default.SportsSoccer else Icons.Default.GridOn,
                            contentDescription = if (showTacticalGrid) "Switch to Turf Canvas" else "Switch to Tactical Grid",
                            tint = if (showTacticalGrid) EmeraldAccent else TextSecondary
                        )
                    }

                    // Reset Positions to Formation Defaults
                    IconButton(
                        onClick = {
                            selectedFormation.slots.forEach { slot ->
                                slotPositions[slot.slotIndex] = Pair(slot.xPercent, slot.yPercent)
                            }
                        },
                        modifier = Modifier.testTag("reset_positions_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reset Formation Positions",
                            tint = TextSecondary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PitchDarkSurface)
            )
        },
        containerColor = PitchDarkBg
    ) { innerPadding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(PitchDarkBg)
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(4.dp))

                // Toolbar Row: Formation selector + Mode Pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Formation.entries.forEach { formation ->
                        val isSelected = formation == selectedFormation
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedFormation = formation
                                onChangeFormation(formation)
                            },
                            label = {
                                Text(
                                    text = formation.displayName,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldAccent,
                                selectedLabelColor = Color(0xFF042416),
                                containerColor = PitchDarkSurfaceVariant,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = if (isSelected) EmeraldAccent else PitchDarkCardBorder
                            ),
                            modifier = Modifier.testTag("pitch_formation_${formation.displayName}")
                        )
                    }
                }
            }

            // Controls & Display Mode Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // View Toggle Pills
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PitchDisplayMode.entries.forEach { mode ->
                            val isModeActive = displayMode == mode
                            val label = when (mode) {
                                PitchDisplayMode.ROLE_AND_CA -> "Role & CA"
                                PitchDisplayMode.NAME_AND_POS -> "Name & Pos"
                                PitchDisplayMode.STAMINA_AND_FITNESS -> "Stamina"
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isModeActive) EmeraldAccent.copy(alpha = 0.2f) else PitchDarkSurfaceVariant)
                                    .border(
                                        1.dp,
                                        if (isModeActive) EmeraldAccent else PitchDarkCardBorder,
                                        RoundedCornerShape(6.dp)
                                    )
                                    .clickable { displayMode = mode }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .testTag("pitch_display_mode_${mode.name}")
                            ) {
                                Text(
                                    text = label,
                                    color = if (isModeActive) EmeraldAccent else TextSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Tactical Lines Toggle & Auto-Pick
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { showTacticalLines = !showTacticalLines },
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (showTacticalLines) EmeraldAccent.copy(alpha = 0.6f) else PitchDarkCardBorder
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = if (showTacticalLines) EmeraldAccent else TextSecondary
                            ),
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("toggle_tactical_lines_button")
                        ) {
                            Text(
                                text = if (showTacticalLines) "Lines: ON" else "Lines: OFF",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = onAutoPickLineup,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldAccent,
                                contentColor = Color(0xFF042416)
                            ),
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("auto_pick_pitch_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoFixHigh,
                                contentDescription = "Auto Pick",
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Best XI", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Interactive Pitch Canvas & Grid Layout
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(410.dp)
                        .testTag("draggable_pitch_canvas_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0C2917)),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, PitchDarkCardBorder)
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val boardWidth = maxWidth
                        val boardHeight = maxHeight

                        // Gather current player coordinates for tactical shape connections
                        val activeCoords = remember(slotPositions, selectedFormation) {
                            selectedFormation.slots.map { slot ->
                                slotPositions[slot.slotIndex] ?: Pair(slot.xPercent, slot.yPercent)
                            }
                        }

                        // High-Fidelity Football Pitch Canvas with Turf, Markings & Tactical Grid
                        PitchTacticalCanvas(
                            showTacticalGrid = showTacticalGrid,
                            showTacticalLines = showTacticalLines,
                            playerCoordinates = activeCoords,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Render All 11 Formation Slots on Pitch
                        selectedFormation.slots.forEach { slot ->
                            val slotIdx = slot.slotIndex
                            val currentPos = slotPositions[slotIdx] ?: Pair(slot.xPercent, slot.yPercent)
                            val starter = currentStarters.getOrNull(slotIdx)
                            val isSelected = selectedSlotIndex == slotIdx

                            // Convert relative (0..1) percentage to absolute dp offset
                            val xOffset = (boardWidth * currentPos.first) - 27.dp
                            val yOffset = (boardHeight * currentPos.second) - 27.dp

                            PitchPlayerNode(
                                slot = slot,
                                starter = starter,
                                isSelected = isSelected,
                                displayMode = displayMode,
                                modifier = Modifier
                                    .offset { IntOffset(xOffset.roundToPx(), yOffset.roundToPx()) }
                                    .pointerInput(slotIdx, showTacticalGrid) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            val current = slotPositions[slotIdx] ?: Pair(slot.xPercent, slot.yPercent)
                                            var newX = (current.first + (dragAmount.x / size.width)).coerceIn(0.08f, 0.92f)
                                            var newY = (current.second + (dragAmount.y / size.height)).coerceIn(0.08f, 0.92f)

                                            // Snap to nearest tactical zone center if Grid Mode is active
                                            if (showTacticalGrid) {
                                                val colSnapTargets = listOf(0.10f, 0.30f, 0.50f, 0.70f, 0.90f)
                                                val rowSnapTargets = listOf(0.15f, 0.40f, 0.60f, 0.78f, 0.90f)
                                                val nearestX = colSnapTargets.minByOrNull { kotlin.math.abs(it - newX) } ?: newX
                                                val nearestY = rowSnapTargets.minByOrNull { kotlin.math.abs(it - newY) } ?: newY
                                                // Smooth magnetic pull when close to snap grid
                                                if (kotlin.math.abs(nearestX - newX) < 0.05f) newX = nearestX
                                                if (kotlin.math.abs(nearestY - newY) < 0.05f) newY = nearestY
                                            }

                                            slotPositions[slotIdx] = Pair(newX, newY)
                                        }
                                    }
                                    .clickable {
                                        selectedSlotIndex = slotIdx
                                    }
                                    .testTag("draggable_slot_$slotIdx")
                            )
                        }
                    }
                }
            }

            // Squad Positioning Dock (Interactive visual bench and reserve squad)
            item {
                SquadPositioningDock(
                    squad = userClub.squad,
                    startingLineupIds = userClub.startingLineupIds,
                    substituteIds = userClub.substituteIds,
                    selectedSlot = selectedSlot,
                    currentlyAssignedPlayer = selectedPlayer,
                    onAssignPlayer = { playerToAssign ->
                        onAssignPlayerToSlot(selectedSlotIndex, playerToAssign.id)
                    }
                )
            }

            // Position & Role Assignment Panel
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("slot_role_assignment_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        // Slot Header with Telemetry & Active Position
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val categoryColor = when (selectedSlot.preferredPosition.category) {
                                    PositionCategory.GOALKEEPER -> PositionGK
                                    PositionCategory.DEFENDER -> PositionDEF
                                    PositionCategory.MIDFIELDER -> PositionMID
                                    PositionCategory.FORWARD -> PositionFWD
                                }

                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(categoryColor.copy(alpha = 0.15f))
                                        .border(2.dp, categoryColor, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = selectedSlot.label,
                                        color = categoryColor,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Position: ${selectedSlot.label} (Slot #${selectedSlotIndex + 1})",
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val currentCoordinates = slotPositions[selectedSlotIndex]
                                        ?: Pair(selectedSlot.xPercent, selectedSlot.yPercent)
                                    Text(
                                        text = "Grid Coordinates: X ${(currentCoordinates.first * 100).toInt()}% • Y ${(currentCoordinates.second * 100).toInt()}%",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            if (selectedPlayer != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(PositiveGreen.copy(alpha = 0.15f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = selectedPlayer.caFullFormatted,
                                        color = PositiveGreen,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Currently Assigned Player Information
                        if (selectedPlayer != null) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = PitchDarkSurfaceVariant
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = selectedPlayer.name,
                                            color = TextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.padding(top = 2.dp)
                                        ) {
                                            Text(
                                                text = "${selectedPlayer.position.name} • Age ${selectedPlayer.age}",
                                                color = TextSecondary,
                                                fontSize = 11.sp
                                            )
                                            Text(
                                                text = "Stamina ${selectedPlayer.stamina}%",
                                                color = if (selectedPlayer.stamina > 70) PositiveGreen else WarningAmber,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "Role: ${selectedPlayer.role}",
                                                color = EmeraldAccent,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "No starter assigned to this position yet. Select a player from the squad dock above.",
                                color = WarningAmber,
                                fontSize = 12.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Tactical Roles Carousel for Position
                        Text(
                            text = "AVAILABLE TACTICAL ROLES FOR ${selectedSlot.preferredPosition.name}",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        val availableRoles = remember(selectedSlot) {
                            PlayerRole.rolesForPosition(selectedSlot.preferredPosition)
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            availableRoles.forEach { role ->
                                val isRoleAssigned = selectedPlayer?.role?.equals(role.roleName, ignoreCase = true) == true
                                val suitability = if (selectedPlayer != null) {
                                    RoleSuitabilityCalculator.calculateSuitability(selectedPlayer, role)
                                } else null

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            selectedPlayer?.let { player ->
                                                onUpdatePlayerRole(player.id, role.roleName)
                                            }
                                        }
                                        .testTag("role_option_${role.name}"),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isRoleAssigned) EmeraldAccent.copy(alpha = 0.15f) else PitchDarkSurfaceVariant
                                    ),
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        if (isRoleAssigned) EmeraldAccent else PitchDarkCardBorder
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = role.roleName,
                                                    color = if (isRoleAssigned) EmeraldAccent else TextPrimary,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                if (isRoleAssigned) {
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = "Active Role",
                                                        tint = EmeraldAccent,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = role.description,
                                                color = TextSecondary,
                                                fontSize = 11.sp,
                                                lineHeight = 14.sp,
                                                modifier = Modifier.padding(top = 2.dp)
                                            )
                                        }

                                        if (suitability != null) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column(horizontalAlignment = Alignment.End) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = Icons.Default.Star,
                                                        contentDescription = null,
                                                        tint = Color(0xFFFFD700),
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(2.dp))
                                                    Text(
                                                        text = "%.1f".format(suitability.ratingStars),
                                                        color = TextPrimary,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                                Text(
                                                    text = "${suitability.suitabilityPercentage}%",
                                                    color = if (suitability.suitabilityPercentage >= 75) PositiveGreen else WarningAmber,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold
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

            item {
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

/**
 * Visual token representing an individual player node on the tactical pitch canvas.
 */
@Composable
private fun PitchPlayerNode(
    slot: FormationSlot,
    starter: Player?,
    isSelected: Boolean,
    displayMode: PitchDisplayMode,
    modifier: Modifier = Modifier
) {
    val categoryColor = when (slot.preferredPosition.category) {
        PositionCategory.GOALKEEPER -> PositionGK
        PositionCategory.DEFENDER -> PositionDEF
        PositionCategory.MIDFIELDER -> PositionMID
        PositionCategory.FORWARD -> PositionFWD
    }

    val isNatural = starter != null && starter.position == slot.preferredPosition
    val isPlayable = starter != null && starter.position in slot.acceptablePositions

    val haloBorderColor = when {
        isSelected -> Color.White
        isNatural -> PositiveGreen
        isPlayable -> WarningAmber
        starter != null -> NegativeRed
        else -> categoryColor
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(
                    if (isSelected) PitchDarkSurface else Color(0xFF141920)
                )
                .border(
                    width = if (isSelected) 3.dp else 2.dp,
                    color = haloBorderColor,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Top label: Position Slot tag
                Text(
                    text = slot.label,
                    color = categoryColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                // Main node metric based on selected display mode
                if (starter != null) {
                    when (displayMode) {
                        PitchDisplayMode.ROLE_AND_CA -> {
                            Text(
                                text = "${starter.ca225}",
                                color = TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        PitchDisplayMode.NAME_AND_POS -> {
                            val surname = starter.name.split(" ").lastOrNull()?.take(6) ?: starter.name.take(6)
                            Text(
                                text = surname,
                                color = TextPrimary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        PitchDisplayMode.STAMINA_AND_FITNESS -> {
                            Text(
                                text = "${starter.stamina}%",
                                color = if (starter.stamina > 70) PositiveGreen else WarningAmber,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    Icon(
                        imageVector = Icons.Default.DragHandle,
                        contentDescription = "Empty Slot",
                        tint = TextSecondary.copy(alpha = 0.5f),
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }

        // Small role/player badge beneath node
        if (starter != null) {
            val roleAbbrev = when (starter.role.lowercase()) {
                "advanced forward" -> "AF"
                "target forward" -> "TF"
                "poacher" -> "PCH"
                "sweeper keeper" -> "SK"
                "goalkeeper" -> "GK"
                "ball-playing defender" -> "BPD"
                "centre-back" -> "CB"
                "full-back" -> "FB"
                "wing-back" -> "WB"
                "ball-winning midfielder" -> "BWM"
                "playmaker" -> "DLP"
                "box-to-box midfielder" -> "B2B"
                "winger" -> "W"
                "inside forward" -> "IF"
                else -> starter.position.name
            }

            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black.copy(alpha = 0.85f))
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            ) {
                Text(
                    text = roleAbbrev,
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
