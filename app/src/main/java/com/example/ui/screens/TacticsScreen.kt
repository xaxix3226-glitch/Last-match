package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.input.pointer.pointerInput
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
import com.example.data.model.Mentality
import com.example.data.model.Player
import com.example.data.model.Position
import com.example.domain.lineup.LineupValidationResult
import com.example.domain.tactics.PlayerRole
import com.example.domain.tactics.RoleSuitabilityCalculator
import com.example.domain.tactics.TeamTactics
import com.example.ui.components.PitchTacticalCanvas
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

enum class TacticsTab(val label: String) {
    FORMATION("Formation"),
    IN_POSSESSION("In Possession"),
    OUT_OF_POSSESSION("Out of Possession"),
    TRANSITIONS("Transitions"),
    PLAYER_ROLES("Player Roles"),
    SET_PIECES("Set Pieces")
}

@Composable
fun TacticsScreen(
    userClub: Club,
    validationResult: LineupValidationResult,
    onChangeFormation: (Formation) -> Unit,
    onChangeMentality: (Mentality) -> Unit,
    onSwapStarter: (slotIndex: Int, newPlayerId: String) -> Unit,
    onAutoPickLineup: () -> Unit,
    onSetCaptain: (playerId: String) -> Unit = {},
    onUpdateSubstitutes: (substituteIds: List<String>) -> Unit = {},
    onUpdateTeamTraining: (intensity: String, focus: String) -> Unit = { _, _ -> },
    onUpdateTeamTactics: (TeamTactics) -> Unit = {},
    onUpdatePlayerRole: (playerId: String, role: String) -> Unit = { _, _ -> },
    onOpenDraggablePitch: () -> Unit = {},
    onSaveCustomFormation: ((CustomFormation) -> Unit)? = null,
    onDeleteCustomFormation: ((String) -> Unit)? = null,
    onSetActiveCustomFormation: ((String?) -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(TacticsTab.FORMATION) }
    var currentTactics by remember(userClub.tactics) { mutableStateOf(userClub.tactics) }
    var showCustomFormationDialog by remember { mutableStateOf(false) }
    var playerForRolePicker by remember { mutableStateOf<Player?>(null) }
    var applySuccessMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PitchDarkBg)
            .padding(horizontal = 14.dp)
            .testTag("tactics_screen")
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        // 1. TOP HEADER: Back arrow, "Tactics" title, and [✏️ Custom Tactics] button (as in reference image)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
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

                Text(
                    text = "Tactics",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            // Custom Formation / Tactics Action Button
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { showCustomFormationDialog = true }
                    .testTag("custom_tactics_button"),
                color = PitchDarkSurfaceVariant,
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF00FF87).copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(imageVector = Icons.Default.Edit, contentDescription = null, tint = Color(0xFF00FF87), modifier = Modifier.size(14.dp))
                    Text(
                        text = "Custom Tactics",
                        color = Color(0xFF00FF87),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 2. TABS ROW: [Formation] [In Possession] [Out of Possession] [Set Pieces] [Transitions] [Player Roles]
        val tabsScroll = rememberScrollState()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(tabsScroll),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TacticsTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isSelected) Color(0xFF00FF87) else PitchDarkSurfaceVariant
                        )
                        .clickable { selectedTab = tab }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                        .testTag("tactics_tab_${tab.name}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        color = if (isSelected) Color(0xFF0A0E17) else TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                    )
                }
            }
        }

        // Apply confirmation toast
        AnimatedVisibility(visible = applySuccessMessage != null) {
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
                    Text(text = applySuccessMessage ?: "", color = PositiveGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // 3. TAB SPECIFIC CONTENT
        when (selectedTab) {
            TacticsTab.FORMATION -> {
                FormationTabContent(
                    userClub = userClub,
                    currentTactics = currentTactics,
                    onUpdateTactics = { currentTactics = it },
                    onChangeFormation = onChangeFormation,
                    onChangeMentality = onChangeMentality,
                    onOpenCustomEditor = { showCustomFormationDialog = true },
                    onApplyTactics = {
                        onUpdateTeamTactics(currentTactics)
                        applySuccessMessage = "Tactical instructions and shape applied!"
                    }
                )
            }

            TacticsTab.IN_POSSESSION -> {
                InPossessionTabContent(
                    tactics = currentTactics,
                    onTacticsChange = {
                        currentTactics = it
                        onUpdateTeamTactics(it)
                        applySuccessMessage = "In Possession instructions updated!"
                    }
                )
            }

            TacticsTab.OUT_OF_POSSESSION -> {
                OutOfPossessionTabContent(
                    tactics = currentTactics,
                    onTacticsChange = {
                        currentTactics = it
                        onUpdateTeamTactics(it)
                        applySuccessMessage = "Out of Possession instructions updated!"
                    }
                )
            }

            TacticsTab.TRANSITIONS -> {
                TransitionsTabContent(
                    tactics = currentTactics,
                    onTacticsChange = {
                        currentTactics = it
                        onUpdateTeamTactics(it)
                        applySuccessMessage = "Transitions instructions updated!"
                    }
                )
            }

            TacticsTab.PLAYER_ROLES -> {
                PlayerRolesTabContent(
                    userClub = userClub,
                    onSelectPlayerRole = { playerForRolePicker = it }
                )
            }

            TacticsTab.SET_PIECES -> {
                SetPiecesTabContent(
                    userClub = userClub,
                    tactics = currentTactics,
                    onTacticsChange = {
                        currentTactics = it
                        onUpdateTeamTactics(it)
                        applySuccessMessage = "Set Piece assignments updated!"
                    }
                )
            }
        }
    }

    // Custom Formation Editor Dialog
    if (showCustomFormationDialog) {
        CustomFormationEditorDialog(
            userClub = userClub,
            onDismiss = { showCustomFormationDialog = false },
            onSave = { cf ->
                onSaveCustomFormation?.invoke(cf)
                showCustomFormationDialog = false
                applySuccessMessage = "Custom formation '${cf.name}' saved and applied!"
            },
            onDelete = { id ->
                onDeleteCustomFormation?.invoke(id)
            }
        )
    }

    // Player Role Selection Dialog
    if (playerForRolePicker != null) {
        val player = playerForRolePicker!!
        val availableRoles = PlayerRole.rolesForPosition(player.position)

        AlertDialog(
            onDismissRequest = { playerForRolePicker = null },
            title = {
                Text(
                    text = "Assign Role: ${player.name} (${player.position.shortName})",
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(availableRoles) { role ->
                        val suitability = RoleSuitabilityCalculator.calculateSuitability(player, role)
                        val isSelected = player.role.equals(role.roleName, ignoreCase = true)

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onUpdatePlayerRole(player.id, role.roleName)
                                    playerForRolePicker = null
                                },
                            shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(containerColor = PitchDarkSurfaceVariant),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSelected) Color(0xFF00FF87) else PitchDarkCardBorder
                            )
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = role.roleName, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${suitability.suitabilityLabel} (${suitability.suitabilityPercentage}%)",
                                        color = if (suitability.suitabilityPercentage >= 75) PositiveGreen else WarningAmber,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(text = role.description, color = TextSecondary, fontSize = 10.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { playerForRolePicker = null }) {
                    Text("Close", color = Color(0xFF00FF87))
                }
            },
            containerColor = PitchDarkSurface,
            shape = RoundedCornerShape(14.dp)
        )
    }
}

/**
 * Screen 2 Layout: Pitch Shape on left, Formation Options on right,
 * Tactical Instructions and Team Mentality below, and [Apply Tactics] button.
 */
@Composable
private fun FormationTabContent(
    userClub: Club,
    currentTactics: TeamTactics,
    onUpdateTactics: (TeamTactics) -> Unit,
    onChangeFormation: (Formation) -> Unit,
    onChangeMentality: (Mentality) -> Unit,
    onOpenCustomEditor: () -> Unit,
    onApplyTactics: () -> Unit
) {
    val starters = userClub.starters
    val slots = userClub.activeFormationSlots

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // TOP HALF: PITCH DISPLAY + FORMATION OPTIONS
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Left: Tactical Pitch Preview
                Card(
                    modifier = Modifier
                        .weight(1.3f)
                        .fillMaxSize()
                        .testTag("tactics_pitch_preview"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val pitchW = maxWidth
                        val pitchH = maxHeight

                        // Authentic turf canvas
                        PitchTacticalCanvas(showTacticalGrid = false, showTacticalLines = true, modifier = Modifier.fillMaxSize())

                        // Formation Display Name Banner
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 6.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF0A0E17).copy(alpha = 0.85f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = userClub.activeFormationDisplayName,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Circular Node for each player position on pitch
                        slots.forEachIndexed { idx, slot ->
                            val player = starters.getOrNull(idx)
                            val nodeSize = 42.dp
                            val xPos = (pitchW - nodeSize) * slot.xPercent.coerceIn(0.05f, 0.95f)
                            val yPos = (pitchH - nodeSize) * slot.yPercent.coerceIn(0.08f, 0.90f)

                            Column(
                                modifier = Modifier
                                    .offset(x = xPos, y = yPos)
                                    .size(width = nodeSize + 12.dp, height = nodeSize + 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF0A0E17).copy(alpha = 0.95f))
                                        .border(1.5.dp, Color(0xFF00DC82), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = slot.label.take(2),
                                        color = Color(0xFF00DC82),
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                                Text(
                                    text = player?.name?.split(" ")?.lastOrNull() ?: slot.label,
                                    color = Color.White,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Right: Formation Options List
                Card(
                    modifier = Modifier
                        .weight(0.9f)
                        .fillMaxSize()
                        .testTag("formation_options_card"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "Formation Options",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )

                        val commonFormations = listOf(
                            Formation.F_4_3_3,
                            Formation.F_4_2_3_1,
                            Formation.F_4_4_2,
                            Formation.F_3_5_2,
                            Formation.F_5_3_2,
                            Formation.F_3_4_3
                        )

                        commonFormations.forEach { form ->
                            val isSelected = userClub.formation == form && userClub.activeCustomFormationId == null
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (isSelected) Color(0xFF00FF87) else PitchDarkSurfaceVariant
                                    )
                                    .clickable { onChangeFormation(form) }
                                    .padding(horizontal = 8.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = form.displayName,
                                    color = if (isSelected) Color(0xFF0A0E17) else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
                                )
                            }
                        }

                        // Custom Formation Option
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(30.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (userClub.activeCustomFormationId != null) Color(0xFF00FF87) else PitchDarkSurfaceVariant
                                )
                                .border(1.dp, Color(0xFF00FF87).copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                .clickable { onOpenCustomEditor() }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Custom Formation",
                                    color = if (userClub.activeCustomFormationId != null) Color(0xFF0A0E17) else Color(0xFF00FF87),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = null,
                                    tint = if (userClub.activeCustomFormationId != null) Color(0xFF0A0E17) else Color(0xFF00FF87),
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // BOTTOM HALF: TACTICAL INSTRUCTIONS + TEAM MENTALITY
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Left Card: Tactical Instructions
                Card(
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("tactical_instructions_card"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(text = "Tactical Instructions", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)

                        // Stepper: Passing Style
                        TacticalStepperRow(
                            label = "Passing Style",
                            value = currentTactics.passingStyle,
                            options = listOf("Short", "Mixed", "Direct", "Long Ball"),
                            onValueChange = { onUpdateTactics(currentTactics.copy(passingStyle = it)) }
                        )

                        // Stepper: Tempo
                        TacticalStepperRow(
                            label = "Tempo",
                            value = currentTactics.tempo,
                            options = listOf("Lower", "Standard", "Higher"),
                            onValueChange = { onUpdateTactics(currentTactics.copy(tempo = it)) }
                        )

                        // Stepper: Width
                        TacticalStepperRow(
                            label = "Width",
                            value = currentTactics.width,
                            options = listOf("Narrow", "Standard", "Wide"),
                            onValueChange = { onUpdateTactics(currentTactics.copy(width = it)) }
                        )

                        // Stepper: Pressing Intensity
                        TacticalStepperRow(
                            label = "Pressing Intensity",
                            value = currentTactics.pressingIntensity,
                            options = listOf("Low Block", "Mid Block", "High Press", "Gegenpress"),
                            onValueChange = { onUpdateTactics(currentTactics.copy(pressingIntensity = it)) }
                        )
                    }
                }

                // Right Card: Team Mentality
                Card(
                    modifier = Modifier
                        .weight(0.9f)
                        .testTag("team_mentality_card"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(text = "Team Mentality", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)

                        val mentalities = listOf(
                            Mentality.DEFENSIVE to "Cautious",
                            Mentality.BALANCED to "Balanced",
                            Mentality.ATTACKING to "Attacking",
                            Mentality.VERY_DEFENSIVE to "Defensive",
                            Mentality.VERY_ATTACKING to "Very Attacking"
                        )

                        mentalities.forEach { (m, label) ->
                            val isSel = userClub.mentality == m
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(24.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (isSel) Color(0xFF00FF87) else PitchDarkSurfaceVariant)
                                    .clickable { onChangeMentality(m) }
                                    .padding(horizontal = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (isSel) Color(0xFF0A0E17) else Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        // BIG APPLY TACTICS BUTTON
        item {
            Button(
                onClick = onApplyTactics,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("apply_tactics_button"),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF00FF87),
                    contentColor = Color(0xFF0A0E17)
                )
            ) {
                Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = "Apply Tactics", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

@Composable
private fun TacticalStepperRow(
    label: String,
    value: String,
    options: List<String>,
    onValueChange: (String) -> Unit
) {
    val currentIdx = options.indexOf(value).coerceAtLeast(0)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Medium)

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(
                onClick = {
                    val prevIdx = if (currentIdx > 0) currentIdx - 1 else options.size - 1
                    onValueChange(options[prevIdx])
                },
                modifier = Modifier.size(20.dp)
            ) {
                Icon(imageVector = Icons.Default.KeyboardArrowLeft, contentDescription = "Previous", tint = TextSecondary, modifier = Modifier.size(14.dp))
            }

            Box(
                modifier = Modifier
                    .width(76.dp)
                    .height(22.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(PitchDarkSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = value,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }

            IconButton(
                onClick = {
                    val nextIdx = (currentIdx + 1) % options.size
                    onValueChange(options[nextIdx])
                },
                modifier = Modifier.size(20.dp)
            ) {
                Icon(imageVector = Icons.Default.KeyboardArrowRight, contentDescription = "Next", tint = TextSecondary, modifier = Modifier.size(14.dp))
            }
        }
    }
}

/**
 * In Possession tactical sub-screen with instructions and tactical impact explanations.
 */
@Composable
private fun InPossessionTabContent(
    tactics: TeamTactics,
    onTacticsChange: (TeamTactics) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            TacticalSectionHeader("ATTACKING APPROACH & BUILD-UP", "Dictates ball circulation, tempo, and how chances are crafted in the final third.")
        }

        item {
            TacticalOptionCard(
                title = "Passing Style & Directness",
                current = tactics.passingStyle,
                options = listOf("Short", "Mixed", "Direct", "Long Ball"),
                explanation = "Short passing maximizes possession retention and midfield control (+0.03 Midfield control), but requires high composure. Long Ball bypasses midfield press toward forwards (+0.01 Direct Attack), reducing turnover risks in defensive zones.",
                onSelect = { onTacticsChange(tactics.copy(passingStyle = it)) }
            )
        }

        item {
            TacticalOptionCard(
                title = "Attacking Tempo",
                current = tactics.tempo,
                options = listOf("Lower", "Standard", "Higher"),
                explanation = "Higher tempo increases transition speed and catching opponents unorganized, but accelerates player fatigue and passing errors. Lower tempo patiently waits for defensive lapses.",
                onSelect = { onTacticsChange(tactics.copy(tempo = it)) }
            )
        }

        item {
            TacticalOptionCard(
                title = "Attacking Width",
                current = tactics.width,
                options = listOf("Narrow", "Standard", "Wide"),
                explanation = "Wide shape stretches the opponent's full-backs, creating crossing lanes. Narrow shape compacts midfield for quick combination play.",
                onSelect = { onTacticsChange(tactics.copy(width = it)) }
            )
        }

        item {
            TacticalOptionCard(
                title = "Build-up Approach",
                current = tactics.buildUpApproach,
                options = listOf("Play Out From Back", "Balanced", "Direct To Target"),
                explanation = "Play Out From Back uses defenders and goalkeeper (+0.02 Attack build-up bonus), inviting pressure to break lines. Direct To Target looks for aerial target forwards.",
                onSelect = { onTacticsChange(tactics.copy(buildUpApproach = it)) }
            )
        }

        item {
            TacticalOptionCard(
                title = "Midfield Progression",
                current = tactics.progressionThroughMidfield,
                options = listOf("Work Through Middle", "Focus Down Flanks", "Overlap Wings"),
                explanation = "Work Through Middle utilizes playmaker vision (+0.025 Midfield control). Overlap Wings instructs full-backs to join attacks to create 2v1 overloads.",
                onSelect = { onTacticsChange(tactics.copy(progressionThroughMidfield = it)) }
            )
        }

        item {
            TacticalOptionCard(
                title = "Chance Creation",
                current = tactics.chanceCreation,
                options = listOf("Work into Box", "Shoot on Sight", "Cross Early"),
                explanation = "Work into Box produces higher xG shot opportunities. Shoot on Sight tests goalkeepers from range (+0.015 Long-range shot frequency).",
                onSelect = { onTacticsChange(tactics.copy(chanceCreation = it)) }
            )
        }

        item {
            TacticalOptionCard(
                title = "Crossing Delivery",
                current = tactics.crossingApproach,
                options = listOf("Whipped Crosses", "Floated Crosses", "Low Crosses"),
                explanation = "Whipped Crosses benefit clinical runners. Floated Crosses favor physical aerial target forwards. Low Crosses exploit cut-backs.",
                onSelect = { onTacticsChange(tactics.copy(crossingApproach = it)) }
            )
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

/**
 * Out of Possession tactical sub-screen.
 */
@Composable
private fun OutOfPossessionTabContent(
    tactics: TeamTactics,
    onTacticsChange: (TeamTactics) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            TacticalSectionHeader("DEFENSIVE BLOCK & PRESSING", "Organizes team shape, defensive line height, and turnover triggers without the ball.")
        }

        item {
            TacticalOptionCard(
                title = "Defensive Line Height",
                current = tactics.defensiveLine,
                options = listOf("Deep", "Standard", "High Line"),
                explanation = "High Line compresses pitch space and aids pressing (+0.03 Midfield control), but exposes space behind for fast strikers. Deep Line denies space in behind (+0.03 Defensive solidity).",
                onSelect = { onTacticsChange(tactics.copy(defensiveLine = it)) }
            )
        }

        item {
            TacticalOptionCard(
                title = "Pressing Intensity",
                current = tactics.pressingIntensity,
                options = listOf("Low Block", "Mid Block", "High Press", "Gegenpress"),
                explanation = "Gegenpress wins the ball in the final third (+0.03 Attack bonus), but drains player stamina rapidly. Low Block forms an impenetrable central wall (+0.04 Defense bonus).",
                onSelect = { onTacticsChange(tactics.copy(pressingIntensity = it)) }
            )
        }

        item {
            TacticalOptionCard(
                title = "Pressing Triggers",
                current = tactics.pressingTriggers,
                options = listOf("Trigger on Poor Touch", "Trigger on Wide Passes", "Always Press"),
                explanation = "Trigger on Poor Touch forces panic turnovers without exhausting the entire unit. Always Press engages the ball carrier relentlessly.",
                onSelect = { onTacticsChange(tactics.copy(pressingTriggers = it)) }
            )
        }

        item {
            TacticalOptionCard(
                title = "Tackling Commitment",
                current = tactics.tacklingIntensity,
                options = listOf("Cautious", "Normal", "Aggressive"),
                explanation = "Aggressive tackling wins 50-50 duels decisively (+0.03 Defense bonus) but increases yellow/red card and foul risks.",
                onSelect = { onTacticsChange(tactics.copy(tacklingIntensity = it)) }
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Offside Trap", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Backline steps up synchronously to catch runners offside (+0.015 defensive organization). Requires alert defenders.",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = tactics.offsideTrap,
                        onCheckedChange = { onTacticsChange(tactics.copy(offsideTrap = it)) },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF00FF87), checkedTrackColor = PitchDarkSurfaceVariant)
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

/**
 * Transitions tactical sub-screen.
 */
@Composable
private fun TransitionsTabContent(
    tactics: TeamTactics,
    onTacticsChange: (TeamTactics) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            TacticalSectionHeader("PHASE TRANSITIONS", "Defines the instant team reaction the moment possession is either won or lost.")
        }

        item {
            TacticalOptionCard(
                title = "When Possession Lost",
                current = tactics.possessionLossReaction,
                options = listOf("Counter-Press", "Regroup"),
                explanation = "Counter-Press immediately swarms the ball carrier for 5 seconds to win it back high (+0.02 transition rate). Regroup drops into shape to prevent fast breaks.",
                onSelect = { onTacticsChange(tactics.copy(possessionLossReaction = it, counterPressing = it == "Counter-Press")) }
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "When Possession Won: Counter-Attack", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Immediately launches rapid direct forward passes into open channels (+0.015 counter-attacking threat).",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = tactics.counterAttack,
                        onCheckedChange = { onTacticsChange(tactics.copy(counterAttack = it)) },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF00FF87), checkedTrackColor = PitchDarkSurfaceVariant)
                    )
                }
            }
        }

        item {
            TacticalOptionCard(
                title = "Goalkeeper Distribution",
                current = tactics.goalkeeperDistribution,
                options = listOf("Roll Out", "Short Kick", "Long Kick"),
                explanation = "Roll Out initiates patient building through central defenders. Long Kick targets wings or forwards directly.",
                onSelect = { onTacticsChange(tactics.copy(goalkeeperDistribution = it)) }
            )
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

/**
 * Player Roles sub-screen displaying assigned roles and suitability.
 */
@Composable
private fun PlayerRolesTabContent(
    userClub: Club,
    onSelectPlayerRole: (Player) -> Unit
) {
    val starters = userClub.starters

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            TacticalSectionHeader("PLAYER ROLES & INDIVIDUAL DUTIES", "Assign position-specific roles matching player attributes to maximize team efficiency.")
        }

        items(starters, key = { it.id }) { starter ->
            val role = PlayerRole.fromRoleString(starter.role, starter.position)
            val suitability = RoleSuitabilityCalculator.calculateSuitability(starter, role)

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectPlayerRole(starter) },
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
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
                            text = "${starter.name} (${starter.position.shortName})",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Assigned Role: ${role.roleName}",
                            color = Color(0xFF00FF87),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${starter.position.fullName} | Age ${starter.age} | ${starter.caFullFormatted}",
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${suitability.suitabilityLabel} (${suitability.suitabilityPercentage}%)",
                            color = if (suitability.suitabilityPercentage >= 75) PositiveGreen else WarningAmber,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Suitability: %.1f★".format(suitability.ratingStars),
                            color = WarningAmber,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

/**
 * Set Pieces tactical sub-screen.
 */
@Composable
private fun SetPiecesTabContent(
    userClub: Club,
    tactics: TeamTactics,
    onTacticsChange: (TeamTactics) -> Unit
) {
    val starters = userClub.starters
    var penaltyTakerExpanded by remember { mutableStateOf(false) }
    var freeKickTakerExpanded by remember { mutableStateOf(false) }
    var cornerTakerExpanded by remember { mutableStateOf(false) }

    val penaltyTaker = starters.find { it.id == tactics.penaltyTakerId } ?: starters.maxByOrNull { it.shooting }
    val freeKickTaker = starters.find { it.id == tactics.freeKickTakerId } ?: starters.maxByOrNull { it.passing }
    val cornerTaker = starters.find { it.id == tactics.cornerTakerId } ?: starters.maxByOrNull { it.passing }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            TacticalSectionHeader("SET PIECE ASSIGNMENTS", "Designate specialized takers and routines for corners, free kicks, and penalties.")
        }

        // Penalty Taker
        item {
            SetPieceTakerCard(
                title = "⚽ Penalty Taker (1st Choice)",
                assignedPlayerName = penaltyTaker?.let { "${it.name} (${it.position.shortName}) - ${it.caFormatted} • SHO ${it.shooting}" } ?: "Auto Assigned",
                onClick = { penaltyTakerExpanded = true }
            )
            DropdownMenu(
                expanded = penaltyTakerExpanded,
                onDismissRequest = { penaltyTakerExpanded = false },
                modifier = Modifier.background(PitchDarkSurface)
            ) {
                starters.forEach { p ->
                    DropdownMenuItem(
                        text = { Text("${p.name} (${p.position.shortName}) - SHO ${p.shooting}", color = TextPrimary) },
                        onClick = {
                            onTacticsChange(tactics.copy(penaltyTakerId = p.id))
                            penaltyTakerExpanded = false
                        }
                    )
                }
            }
        }

        // Free Kick Taker
        item {
            SetPieceTakerCard(
                title = "🎯 Direct Free Kick Taker",
                assignedPlayerName = freeKickTaker?.let { "${it.name} (${it.position.shortName}) - ${it.caFormatted} • PAS ${it.passing}" } ?: "Auto Assigned",
                onClick = { freeKickTakerExpanded = true }
            )
            DropdownMenu(
                expanded = freeKickTakerExpanded,
                onDismissRequest = { freeKickTakerExpanded = false },
                modifier = Modifier.background(PitchDarkSurface)
            ) {
                starters.forEach { p ->
                    DropdownMenuItem(
                        text = { Text("${p.name} (${p.position.shortName}) - PAS ${p.passing}", color = TextPrimary) },
                        onClick = {
                            onTacticsChange(tactics.copy(freeKickTakerId = p.id))
                            freeKickTakerExpanded = false
                        }
                    )
                }
            }
        }

        // Corner Taker
        item {
            SetPieceTakerCard(
                title = "🚩 Corner Kick Taker",
                assignedPlayerName = cornerTaker?.let { "${it.name} (${it.position.shortName}) - ${it.caFormatted} • PAS ${it.passing}" } ?: "Auto Assigned",
                onClick = { cornerTakerExpanded = true }
            )
            DropdownMenu(
                expanded = cornerTakerExpanded,
                onDismissRequest = { cornerTakerExpanded = false },
                modifier = Modifier.background(PitchDarkSurface)
            ) {
                starters.forEach { p ->
                    DropdownMenuItem(
                        text = { Text("${p.name} (${p.position.shortName}) - PAS ${p.passing}", color = TextPrimary) },
                        onClick = {
                            onTacticsChange(tactics.copy(cornerTakerId = p.id))
                            cornerTakerExpanded = false
                        }
                    )
                }
            }
        }

        item {
            TacticalOptionCard(
                title = "Attacking Corner Routine",
                current = tactics.attackingSetPieceRoutine,
                options = listOf("Near Post Attack", "Far Post Header", "Crowd Box"),
                explanation = "Near Post Attack flicks deliveries across the face of goal. Crowd Box overwhelms the goalkeeper with physical presence.",
                onSelect = { onTacticsChange(tactics.copy(attackingSetPieceRoutine = it)) }
            )
        }

        item {
            TacticalOptionCard(
                title = "Defensive Set Piece Setup",
                current = tactics.defensiveSetPieceRoutine,
                options = listOf("Zonal Marking", "Man-to-Man", "Mixed Routine"),
                explanation = "Zonal Marking guards the six-yard box systematically. Man-to-Man assigns specific defenders to key aerial threats.",
                onSelect = { onTacticsChange(tactics.copy(defensiveSetPieceRoutine = it)) }
            )
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun SetPieceTakerCard(title: String, assignedPlayerName: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(text = title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(text = assignedPlayerName, color = Color(0xFF00FF87), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            Text(text = "Change →", color = TextSecondary, fontSize = 11.sp)
        }
    }
}

@Composable
private fun TacticalSectionHeader(title: String, subtitle: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(text = title, color = Color(0xFF00FF87), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Text(text = subtitle, color = TextSecondary, fontSize = 10.sp)
    }
}

@Composable
private fun TacticalOptionCard(
    title: String,
    current: String,
    options: List<String>,
    explanation: String,
    onSelect: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                options.forEach { opt ->
                    val isSel = opt == current
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isSel) Color(0xFF00FF87) else PitchDarkSurfaceVariant)
                            .clickable { onSelect(opt) }
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = opt,
                            color = if (isSel) Color(0xFF0A0E17) else Color.White,
                            fontSize = 10.sp,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(text = explanation, color = TextSecondary, fontSize = 10.sp)
        }
    }
}

/**
 * Interactive Custom Formation Editor Dialog allowing users to freely drag positions,
 * create asymmetric shapes, save with custom name, and persist.
 */
@Composable
private fun CustomFormationEditorDialog(
    userClub: Club,
    onDismiss: () -> Unit,
    onSave: (CustomFormation) -> Unit,
    onDelete: (String) -> Unit
) {
    var formationName by remember { mutableStateOf("Custom ${userClub.formation.displayName}") }
    val initialSlots = remember { userClub.activeFormationSlots.map { it.copy() } }
    var currentSlots by remember { mutableStateOf(initialSlots) }
    var selectedSlotIndex by remember { mutableStateOf<Int?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = "Custom Formation Editor", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = formationName,
                    onValueChange = { formationName = it },
                    label = { Text("Formation Name", fontSize = 11.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF00FF87),
                        unfocusedBorderColor = PitchDarkCardBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Drag any position marker on the pitch to freely adjust tactical width, depth, and asymmetric shapes.",
                    color = TextSecondary,
                    fontSize = 10.sp
                )

                // Interactive Pitch Canvas
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val pitchW = maxWidth
                        val pitchH = maxHeight

                        PitchTacticalCanvas(showTacticalGrid = true, showTacticalLines = true, modifier = Modifier.fillMaxSize())

                        currentSlots.forEachIndexed { idx, slot ->
                            val isSel = idx == selectedSlotIndex
                            val nodeW = 44.dp
                            val nodeH = 34.dp
                            val xPos = (pitchW - nodeW) * slot.xPercent.coerceIn(0.04f, 0.96f)
                            val yPos = (pitchH - nodeH) * slot.yPercent.coerceIn(0.06f, 0.92f)

                            Box(
                                modifier = Modifier
                                    .offset(x = xPos, y = yPos)
                                    .size(width = nodeW, height = nodeH)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (isSel) Color(0xFF00FF87) else Color(0xFF0A0E17).copy(alpha = 0.92f)
                                    )
                                    .border(
                                        1.5.dp,
                                        if (isSel) Color.White else Color(0xFF00DC82),
                                        RoundedCornerShape(6.dp)
                                    )
                                    .pointerInput(idx) {
                                        detectDragGestures(
                                            onDragStart = { selectedSlotIndex = idx },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                val wPx = pitchW.toPx()
                                                val hPx = pitchH.toPx()
                                                val newX = (slot.xPercent + (dragAmount.x / wPx)).coerceIn(0.05f, 0.95f)
                                                val newY = (slot.yPercent + (dragAmount.y / hPx)).coerceIn(0.06f, 0.92f)
                                                val updated = currentSlots.toMutableList()
                                                updated[idx] = slot.copy(xPercent = newX, yPercent = newY)
                                                currentSlots = updated
                                            }
                                        )
                                    }
                                    .clickable { selectedSlotIndex = idx },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = slot.label,
                                    color = if (isSel) Color(0xFF0A0E17) else Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cf = CustomFormation(
                        name = formationName.ifBlank { "Custom ${userClub.formation.displayName}" },
                        slots = currentSlots,
                        baseTemplate = userClub.formation
                    )
                    onSave(cf)
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00FF87), contentColor = Color(0xFF0A0E17))
            ) {
                Text("Save Formation", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
        containerColor = PitchDarkSurface,
        shape = RoundedCornerShape(16.dp)
    )
}
