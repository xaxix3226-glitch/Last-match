package com.example.ui.screens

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.TextButton
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Player
import com.example.data.model.PositionCategory
import com.example.domain.market.PlayerMarketValueCalculator
import com.example.domain.scouting.ScoutingReport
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

import com.example.data.model.Club
import com.example.domain.transfer.ClubOfferTerms
import com.example.domain.transfer.PersonalTerms
import com.example.domain.transfer.TransferType
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.OutlinedButton
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.EditNote
import com.example.domain.tactics.PlayerRole
import com.example.domain.tactics.RoleSuitabilityCalculator
import com.example.domain.history.PlayerSeasonStats
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Handshake
import com.example.data.model.PlayerRelationship
import com.example.data.model.PlayerPromise
import com.example.data.model.PlayerInteractionRecord
import com.example.data.model.InteractionTopic
import com.example.data.model.InteractionDialogueOption
import com.example.data.model.DialogueTone
import com.example.domain.morale.PlayerInteractionEngine
import com.example.domain.morale.InteractionResult

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerProfileScreen(
    player: Player,
    clubName: String,
    onBack: () -> Unit,
    isShortlisted: Boolean = false,
    onToggleShortlist: () -> Unit = {},
    scoutReport: ScoutingReport? = null,
    onScoutPlayer: () -> Unit = {},
    isOwnClubPlayer: Boolean = false,
    userClub: Club? = null,
    onSubmitBid: ((ClubOfferTerms, TransferType) -> Unit)? = null,
    onOfferRenewal: ((PersonalTerms) -> Unit)? = null,
    playerRelationship: PlayerRelationship? = null,
    activePromises: List<PlayerPromise> = emptyList(),
    interactionHistory: List<PlayerInteractionRecord> = emptyList(),
    currentMatchday: Int = 1,
    seasonYear: Int = 2026,
    onInitiateInteraction: ((InteractionTopic, InteractionDialogueOption) -> InteractionResult?)? = null,
    modifier: Modifier = Modifier
) {
    androidx.activity.compose.BackHandler(onBack = onBack)

    var showBidDialog by remember { mutableStateOf(false) }
    var bidInitialType by remember { mutableStateOf(TransferType.PERMANENT) }
    var showRenewalDialog by remember { mutableStateOf(false) }
    var showInteractionDialog by remember { mutableStateOf(false) }

    val positionColor = when (player.position.category) {
        PositionCategory.GOALKEEPER -> PositionGK
        PositionCategory.DEFENDER -> PositionDEF
        PositionCategory.MIDFIELDER -> PositionMID
        PositionCategory.FORWARD -> PositionFWD
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = player.name,
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("btn_player_profile_back")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onToggleShortlist,
                        modifier = Modifier.testTag("btn_profile_shortlist")
                    ) {
                        Icon(
                            imageVector = if (isShortlisted) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = if (isShortlisted) "Remove from Shortlist" else "Add to Shortlist",
                            tint = if (isShortlisted) WarningAmber else TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PitchDarkSurface)
            )
        },
        containerColor = PitchDarkBg,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(6.dp))

                // Hero Identity Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Avatar Badge
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .background(positionColor.copy(alpha = 0.2f))
                                    .border(2.dp, positionColor, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = player.position.shortName,
                                    color = positionColor,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = player.name,
                                    color = TextPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${player.position.fullName} • $clubName",
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                                Text(
                                    text = "Age: ${player.age} (${player.nationality})",
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Physical Profile Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(PitchDarkSurfaceVariant)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "Height: ${player.physical.heightCm} cm", color = TextSecondary, fontSize = 11.sp)
                            Text(text = "Weight: ${player.physical.weightKg} kg", color = TextSecondary, fontSize = 11.sp)
                            Text(text = "Foot: ${player.physical.preferredFoot}", color = TextSecondary, fontSize = 11.sp)
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Personality Trait
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Psychology,
                                contentDescription = "Personality",
                                tint = EmeraldAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Personality: ${player.personality.title}",
                                color = EmeraldAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = player.personality.description,
                            color = TextSecondary,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )

                        if (player.isLoaned) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF3B82F6).copy(alpha = 0.2f))
                                    .border(1.dp, Color(0xFF3B82F6), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = Color(0xFF60A5FA), modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "On Loan from parent club (Loan Expiry: ${player.loanExpiryYear ?: 2027})",
                                    color = Color(0xFF93C5FD),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Ability & Potential (CA vs PA & Form with Fog of War scouting rules)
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
                            // Current Ability (0-225 Scale)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (isOwnClubPlayer) "CURRENT ABILITY" else "EST. ABILITY",
                                    color = TextSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(EmeraldAccent.copy(alpha = 0.15f))
                                        .border(1.dp, EmeraldAccent, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    val caText = when {
                                        isOwnClubPlayer -> "${player.ca225}"
                                        scoutReport != null -> scoutReport.currentAbilityRangeDisplay
                                        else -> "~${(player.ca225 / 10) * 10}s"
                                    }
                                    Text(
                                        text = caText,
                                        color = EmeraldAccent,
                                        fontSize = if (caText.length > 3) 16.sp else 22.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }

                            // Potential Ability (Requirement 4: Display estimated potential range, never reveal exact PA)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (isOwnClubPlayer) "POTENTIAL RANGE" else "SCOUTED POTENTIAL",
                                    color = TextSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(PositiveGreen.copy(alpha = 0.15f))
                                        .border(1.dp, PositiveGreen, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    val paText = when {
                                        scoutReport != null -> scoutReport.potentialRangeDisplay
                                        isOwnClubPlayer -> {
                                            val minEst = (player.pa225 - 8).coerceIn(player.ca225, 220)
                                            val maxEst = (player.pa225 + 8).coerceIn(minEst + 6, 225)
                                            "$minEst – $maxEst"
                                        }
                                        else -> {
                                            val minEst = (player.pa225 - 20).coerceIn(player.ca225, 215)
                                            val maxEst = (player.pa225 + 20).coerceIn(minEst + 12, 225)
                                            "$minEst – $maxEst"
                                        }
                                    }
                                    Text(
                                        text = paText,
                                        color = PositiveGreen,
                                        fontSize = if (paText.length > 3) 15.sp else 22.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }

                            // Match Form
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(text = "MATCH FORM", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(PitchDarkSurfaceVariant)
                                        .border(1.dp, PitchDarkCardBorder, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = String.format("%.2f", player.formRating),
                                        color = if (player.formRating >= 7.3f) PositiveGreen else TextPrimary,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        val explanationText = when {
                            isOwnClubPlayer -> {
                                val headroom = player.pa - player.ca
                                if (headroom > 0) "Confirmed club data: +$headroom developmental headroom to potential ceiling"
                                else "Confirmed club data: Peak potential ceiling reached (Mature player)"
                            }
                            scoutReport != null -> {
                                "Scouted estimate: ${scoutReport.potentialRangeDisplay} potential range (${scoutReport.recommendation.label})"
                            }
                            else -> {
                                "Scouting Fog-of-War: Exact potential ceiling hidden until scouted by coaching staff."
                            }
                        }

                        Text(
                            text = explanationText,
                            color = if (isOwnClubPlayer || scoutReport != null) PositiveGreen else WarningAmber,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Fitness & Stamina gauge
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "Condition: ${player.stamina}%", color = TextSecondary, fontSize = 11.sp)
                            Spacer(modifier = Modifier.width(10.dp))
                            LinearProgressIndicator(
                                progress = { player.stamina / 100f },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                                color = if (player.stamina >= 70) PositiveGreen else WarningAmber,
                                trackColor = PitchDarkSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Medical Profile & Injury Assessment Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (player.injury.isInjured) NegativeRed.copy(alpha = 0.5f) else PitchDarkCardBorder
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.FitnessCenter,
                                    contentDescription = "Medical Profile",
                                    tint = if (player.injury.isInjured) NegativeRed else PositiveGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "MEDICAL & INJURY PROFILE",
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                            }

                            // Clearance Status Chip
                            val isKnock = player.injury.activeInjury?.severity == com.example.domain.medical.InjurySeverity.KNOCK
                            val statusColor = when {
                                !player.injury.isInjured -> PositiveGreen
                                isKnock -> WarningAmber
                                else -> NegativeRed
                            }
                            val statusText = when {
                                !player.injury.isInjured -> "MATCH FIT"
                                isKnock -> "KNOCK / MONITORED"
                                else -> "INJURED / UNAVAILABLE"
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(statusColor.copy(alpha = 0.15f))
                                    .border(1.dp, statusColor, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = statusText,
                                    color = statusColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Active Injury Details
                        val active = player.injury.activeInjury
                        if (player.injury.isInjured && active != null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(PitchDarkSurfaceVariant)
                                    .padding(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${active.injuryName} (${active.severity.displayName})",
                                        color = TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${active.currentEstimatedDays} days remaining",
                                        color = NegativeRed,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Area: ${active.bodyArea.displayName} • Phase: ${active.phase.displayName}",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = "Treatment: ${active.treatment.displayName} • Reinjury Risk: ${active.reinjuryRiskPercentage}%",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { active.progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp)),
                                    color = PositiveGreen,
                                    trackColor = PitchDarkSurface
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        // Medical & Physical Metrics (Condition, Sharpness, Fatigue, Susceptibility)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(text = "CONDITION", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text(text = "${player.injury.condition}%", color = PositiveGreen, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            Column {
                                Text(text = "MATCH SHARPNESS", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text(text = "${player.injury.matchSharpness}%", color = EmeraldAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            Column {
                                Text(text = "FATIGUE", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text(text = "${player.injury.fatigue}%", color = if (player.injury.fatigue > 50) WarningAmber else TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            Column {
                                Text(text = "SUSCEPTIBILITY", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                val pronenessLabel = when {
                                    player.injury.injuryProneness <= 5 -> "Low"
                                    player.injury.injuryProneness <= 12 -> "Normal"
                                    else -> "High"
                                }
                                Text(text = "$pronenessLabel (${player.injury.injuryProneness}/20)", color = if (player.injury.injuryProneness > 12) NegativeRed else TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Medical History
                        if (player.injury.medicalHistory.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "PAST INJURY HISTORY (${player.injury.medicalHistory.size} recorded)",
                                color = TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            player.injury.medicalHistory.takeLast(3).reversed().forEach { rec ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = "• ${rec.injuryName}", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                        rec.lingeringAttributePenalty?.let {
                                            Text(text = "  Permanent impact: $it", color = NegativeRed, fontSize = 10.sp)
                                        }
                                    }
                                    Text(text = "${rec.daysElapsed}d lost", color = TextSecondary, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }

            // Contract Details & Market Valuation Section
            item {
                val isFreeAgent = player.contractExpiryYear <= 2026
                val estimatedVal = PlayerMarketValueCalculator.calculateForPlayer(player, isFreeAgent = isFreeAgent)
                val estimatedValRange = PlayerMarketValueCalculator.formatEstimatedRange(estimatedVal)

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AttachMoney,
                                contentDescription = "Contract & Value",
                                tint = PositiveGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "CONTRACT & MARKET VALUATION",
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(text = "ESTIMATED MARKET VALUE", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = estimatedValRange,
                                    color = PositiveGreen,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Estimated market value (separate from transfer fee)",
                                    color = TextSecondary,
                                    fontSize = 10.sp
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(text = "CONTRACT EXPIRY", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (isFreeAgent) "Free Agent" else "${player.contractExpiryYear}",
                                    color = if (isFreeAgent) PositiveGreen else TextPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                val yrs = player.contractExpiryYear - 2026
                                Text(
                                    text = if (isFreeAgent) "Unattached" else if (yrs <= 1) "Expiring soon (<1 yr)" else "$yrs years remaining",
                                    color = if (isFreeAgent || yrs <= 1) WarningAmber else TextSecondary,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }

            // Manager & Player Standing / Interactions (for own club players)
            if (isOwnClubPlayer) {
                item {
                    val rel = playerRelationship ?: PlayerInteractionEngine.getOrCreateRelationship(player)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("player_standing_relationship_card"),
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
                                        imageVector = Icons.Default.Chat,
                                        contentDescription = "Manager Standing",
                                        tint = EmeraldAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "MANAGER & PLAYER RELATIONSHIP",
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            if (rel.relationshipLevel >= 70) PositiveGreen.copy(alpha = 0.2f)
                                            else if (rel.relationshipLevel >= 45) WarningAmber.copy(alpha = 0.2f)
                                            else NegativeRed.copy(alpha = 0.2f)
                                        )
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = rel.relationshipLabel,
                                        color = if (rel.relationshipLevel >= 70) PositiveGreen else if (rel.relationshipLevel >= 45) WarningAmber else NegativeRed,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Trust & Morale & Confidence metrics
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = "TRUST IN MANAGER", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    Text(text = "${rel.trustScore}% • ${rel.trustLabel}", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { (rel.trustScore / 100f).coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                                        color = if (rel.trustScore >= 70) PositiveGreen else if (rel.trustScore >= 45) WarningAmber else NegativeRed,
                                        trackColor = PitchDarkSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = "CONFIDENCE", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    Text(text = "${rel.confidence}% • Match Focus", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { (rel.confidence / 100f).coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                                        color = EmeraldAccent,
                                        trackColor = PitchDarkSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Sentiment and Transfer Request notice
                            if (rel.transferRequestActive) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(NegativeRed.copy(alpha = 0.15f))
                                        .border(1.dp, NegativeRed.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = "⚠️ Transfer Request Active: Player is unhappy with squad role and has demanded a move.",
                                        color = NegativeRed,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }

                            Text(
                                text = "Current Sentiment: \"${rel.sentimentSummary}\"",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                            )

                            // Active promises for this player
                            if (activePromises.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "ACTIVE PROMISES (${activePromises.size})",
                                    color = EmeraldAccent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                activePromises.forEach { promise ->
                                    val matchdaysLeft = (promise.deadlineMatchday - currentMatchday).coerceAtLeast(0)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(PitchDarkSurfaceVariant)
                                            .padding(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(text = promise.description, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                                Text(text = "Type: ${promise.type.displayName}", color = TextSecondary, fontSize = 10.sp)
                                            }
                                            Text(
                                                text = if (matchdaysLeft == 0) "Deadline Matchday!" else "$matchdaysLeft matchday(s) left",
                                                color = if (matchdaysLeft <= 1) WarningAmber else PositiveGreen,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // "Speak With Player" Button
                            Button(
                                onClick = { showInteractionDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = PitchDarkSurfaceVariant),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("btn_player_profile_chat")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Chat,
                                    contentDescription = null,
                                    tint = EmeraldAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Speak With Player",
                                    color = EmeraldAccent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }

            // Transfer & Contract Negotiations Action Card
            item {
                val isFreeAgent = player.contractExpiryYear <= 2026
                val yrsRemaining = player.contractExpiryYear - 2026

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("player_profile_transfer_actions_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = "Transfer Negotiations",
                                tint = EmeraldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "TRANSFER & CONTRACT ACTIONS",
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (isOwnClubPlayer) {
                            // Club Player Renewal Options
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(text = "Current Wage", color = TextSecondary, fontSize = 11.sp)
                                    Text(
                                        text = "£${"%,d".format(player.effectiveWeeklyWage)}/wk",
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (yrsRemaining <= 1) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(WarningAmber.copy(alpha = 0.2f))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "Contract Expiring (<1 yr)",
                                            color = WarningAmber,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Button(
                                onClick = { showRenewalDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("btn_profile_renew_contract"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Offer Contract Renewal", color = PitchDarkBg, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        } else {
                            // External Target: Bids, Loans, or Free Agent Direct Signings
                            if (isFreeAgent) {
                                Text(
                                    text = "This player is unattached and can be signed immediately without a transfer fee.",
                                    color = PositiveGreen,
                                    fontSize = 12.sp
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                Button(
                                    onClick = {
                                        bidInitialType = TransferType.FREE_AGENT
                                        showBidDialog = true
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = PositiveGreen),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("btn_profile_sign_free_agent"),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Sign as Free Agent", color = PitchDarkBg, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            } else {
                                Text(
                                    text = "Submit a formal offer to $clubName or propose a season-long loan deal.",
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            bidInitialType = TransferType.PERMANENT
                                            showBidDialog = true
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("btn_profile_make_bid"),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Make Transfer Bid", color = PitchDarkBg, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            bidInitialType = TransferType.LOAN
                                            showBidDialog = true
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("btn_profile_loan_inquire"),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Propose Loan", color = EmeraldAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Scouting Report Section
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (scoutReport != null) EmeraldAccent.copy(alpha = 0.5f) else PitchDarkCardBorder
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Assignment,
                                    contentDescription = "Scouting Report",
                                    tint = EmeraldAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "SCOUTING REPORT",
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                            }

                            if (scoutReport != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(EmeraldAccent.copy(alpha = 0.2f))
                                        .border(1.dp, EmeraldAccent, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "Grade: ${scoutReport.grade.label}",
                                        color = EmeraldAccent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (scoutReport != null) {
                            // Recommendation Badge
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = "Recommendation: ", color = TextSecondary, fontSize = 12.sp)
                                Text(
                                    text = scoutReport.recommendation.label,
                                    color = PositiveGreen,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Tactical Formation Suitability
                            Text(text = "Formation Suitability: ${scoutReport.formationSuitabilityScore}%", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { scoutReport.formationSuitabilityScore / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = EmeraldAccent,
                                trackColor = PitchDarkSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = scoutReport.formationSuitabilityDescription,
                                color = TextPrimary,
                                fontSize = 11.sp
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            // Key Strengths
                            Text(text = "Key Strengths:", color = PositiveGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            scoutReport.strengths.forEach { s ->
                                Row(
                                    modifier = Modifier.padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Strength",
                                        tint = PositiveGreen,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = s, color = TextPrimary, fontSize = 11.sp)
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Key Weaknesses
                            Text(text = "Key Weaknesses:", color = WarningAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            scoutReport.weaknesses.forEach { w ->
                                Row(
                                    modifier = Modifier.padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = "Weakness",
                                        tint = WarningAmber,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = w, color = TextSecondary, fontSize = 11.sp)
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Scout Comment
                            Text(
                                text = "\"${scoutReport.scoutComment}\"",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                            )

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Report filed: ${scoutReport.scoutedDate}",
                                color = TextSecondary.copy(alpha = 0.6f),
                                fontSize = 9.sp
                            )
                        } else if (!isOwnClubPlayer) {
                            Text(
                                text = "No detailed scouting report on file for this player. Scout player to assess tactical formation suitability, key strengths, weaknesses, and potential range.",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = onScoutPlayer,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = Color.Black),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.testTag("btn_request_scout_report")
                            ) {
                                Text("Request Full Scout Report", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        } else {
                            Text(
                                text = "First team squad member: Coaching staff has confirmed all tactical, physical, and psychological assessments.",
                                color = PositiveGreen,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
            // Dedicated Morale & In-Game Attribute Impact Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("player_morale_card"),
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
                                Text(
                                    text = player.moraleTier.indicatorEmoji,
                                    fontSize = 16.sp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "MORALE & ATTRIBUTE IMPACT",
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(player.moraleTier.statusColorHex).copy(alpha = 0.15f))
                                    .border(1.dp, Color(player.moraleTier.statusColorHex), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "${player.moraleTier.displayName.uppercase()} (${if (player.moraleModifierPercent >= 0) "+${player.moraleModifierPercent}%" else "${player.moraleModifierPercent}%"})",
                                    color = Color(player.moraleTier.statusColorHex),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Morale score bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Score: ${player.morale}/100",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            androidx.compose.material3.LinearProgressIndicator(
                                progress = { player.morale / 100f },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = Color(player.moraleTier.statusColorHex),
                                trackColor = PitchDarkSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "Influencing Factors:",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (player.moraleReason.isNotBlank()) player.moraleReason else player.moraleTier.impactSummary,
                            color = EmeraldAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Morale dynamically scales match performance by ${if (player.moraleModifierPercent >= 0) "+${player.moraleModifierPercent}%" else "${player.moraleModifierPercent}%"} across technical, mental, and physical attributes.",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                }
            }

            // Player Attributes Card (Showing Base vs Morale-Modified Effective Stats)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("player_attributes_card"),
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
                                text = "PLAYER ATTRIBUTES",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "In-Match Effective",
                                color = EmeraldAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        AttributeColorRow(label = "Pace & Acceleration", value = player.pace, effectiveValue = player.effectivePace)
                        AttributeColorRow(label = "Passing & Vision", value = player.passing, effectiveValue = player.effectivePassing)
                        AttributeColorRow(label = "Shooting & Finishing", value = player.shooting, effectiveValue = player.effectiveShooting)
                        AttributeColorRow(label = "Defending & Positioning", value = player.defending, effectiveValue = player.effectiveDefending)
                        AttributeColorRow(label = "Stamina & Physical", value = player.stamina, effectiveValue = player.effectiveStamina)
                        AttributeColorRow(label = "Morale Score", value = player.morale)
                    }
                }
            }

            // Tactical Role Suitability Card
            item {
                val activeRole = PlayerRole.fromRoleString(player.role, player.position)
                val activeSuitability = RoleSuitabilityCalculator.calculateSuitability(player, activeRole)
                val isRoleMismatch = activeSuitability.suitabilityPercentage < 65 || player.position.category != activeRole.category
                val naturalRoles = PlayerRole.rolesForPosition(player.position)

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("player_role_suitability_card"),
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
                                    imageVector = Icons.Default.Psychology,
                                    contentDescription = "Tactical Role",
                                    tint = EmeraldAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "TACTICAL ROLE & SUITABILITY",
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isRoleMismatch) WarningAmber.copy(alpha = 0.2f) else EmeraldAccent.copy(alpha = 0.2f))
                                    .border(1.dp, if (isRoleMismatch) WarningAmber else EmeraldAccent, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = activeSuitability.suitabilityLabel,
                                    color = if (isRoleMismatch) WarningAmber else EmeraldAccent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Active Role details
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = activeRole.roleName,
                                    color = TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = activeRole.description,
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Suitability: ${activeSuitability.suitabilityPercentage}% (${activeSuitability.ratingStars} / 5.0 Stars)",
                                color = if (activeSuitability.ratingStars >= 4.0f) EmeraldAccent else WarningAmber,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Match Impact: ${String.format("%.1f", (activeSuitability.performanceMultiplier - 1.0) * 100)}%",
                                color = if (activeSuitability.performanceMultiplier >= 1.0) PositiveGreen else NegativeRed,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "Key Role Attributes (0–20 Scale):",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        activeSuitability.keyAttributesBreakdown.forEach { (attrName, score) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = attrName, color = TextSecondary, fontSize = 11.sp)
                                Text(
                                    text = String.format("%.1f / 20", score),
                                    color = if (score >= 14.0) PositiveGreen else if (score >= 10.0) EmeraldAccent else WarningAmber,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (isRoleMismatch) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "⚠️ Position or Role mismatch: natural position is ${player.position.fullName}.",
                                color = WarningAmber,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Career Statistics Card & Historical Log
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("career_statistics_card"),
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
                                text = "CURRENT SEASON (2026/27)",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = clubName,
                                color = EmeraldAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            StatBox(label = "APPS", value = "${player.stats.appearances}")
                            StatBox(label = "GOALS", value = "${player.stats.goals}")
                            StatBox(label = "ASSISTS", value = "${player.stats.assists}")
                            StatBox(
                                label = "CLEAN SHEETS",
                                value = "${player.stats.cleanSheets}",
                                isHighlight = player.position == com.example.data.model.Position.GK
                            )
                            StatBox(label = "AVG RTG", value = String.format("%.2f", player.stats.averageRating))
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "CAREER HISTORY & SEASON ARCHIVE",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        if (player.careerHistory.isEmpty()) {
                            Text(
                                text = "Debut season in record books. Season stats will archive permanently at transition.",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        } else {
                            // Table headers
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(PitchDarkSurfaceVariant, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "SEASON / CLUB", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(2f))
                                Text(text = "APP", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.8f))
                                Text(text = "G", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.6f))
                                Text(text = "A", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.6f))
                                Text(text = "CS", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.6f))
                                Text(text = "RTG", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.8f))
                            }

                            player.careerHistory.forEach { seasonStat ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(2f)) {
                                        Text(text = "${seasonStat.seasonYear}/${(seasonStat.seasonYear + 1) % 100}", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        Text(text = seasonStat.clubName, color = TextSecondary, fontSize = 10.sp)
                                    }
                                    Text(text = "${seasonStat.appearances}", color = TextPrimary, fontSize = 11.sp, modifier = Modifier.weight(0.8f))
                                    Text(text = "${seasonStat.goals}", color = TextPrimary, fontSize = 11.sp, modifier = Modifier.weight(0.6f))
                                    Text(text = "${seasonStat.assists}", color = TextPrimary, fontSize = 11.sp, modifier = Modifier.weight(0.6f))
                                    Text(text = "${seasonStat.cleanSheets}", color = TextPrimary, fontSize = 11.sp, modifier = Modifier.weight(0.6f))
                                    Text(text = String.format("%.2f", seasonStat.averageRating), color = EmeraldAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.8f))
                                }
                            }

                            // Career Total Row
                            val totalApps = player.careerHistory.sumOf { it.appearances } + player.stats.appearances
                            val totalGoals = player.careerHistory.sumOf { it.goals } + player.stats.goals
                            val totalAssists = player.careerHistory.sumOf { it.assists } + player.stats.assists
                            val totalCS = player.careerHistory.sumOf { it.cleanSheets } + player.stats.cleanSheets
                            val allRatings = player.careerHistory.map { it.averageRating } + (if (player.stats.appearances > 0) listOf(player.stats.averageRating) else emptyList())
                            val overallAvgRating = if (allRatings.isNotEmpty()) allRatings.average() else 6.0

                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(EmeraldAccent.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = "CAREER TOTAL", color = EmeraldAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(2f))
                                Text(text = "$totalApps", color = EmeraldAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.8f))
                                Text(text = "$totalGoals", color = EmeraldAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.6f))
                                Text(text = "$totalAssists", color = EmeraldAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.6f))
                                Text(text = "$totalCS", color = EmeraldAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.6f))
                                Text(text = String.format("%.2f", overallAvgRating), color = EmeraldAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.8f))
                            }
                        }
                    }
                }
            }

            // Development History Section
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Timeline,
                                contentDescription = "Development",
                                tint = EmeraldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "DEVELOPMENT HISTORY",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (player.developmentHistory.isEmpty()) {
                            Text(
                                text = "No development changes logged yet this season.",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        } else {
                            player.developmentHistory.forEach { snap ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val deltaBadge = if (snap.delta > 0) "+${snap.delta}" else "${snap.delta}"
                                    val deltaColor = if (snap.delta > 0) PositiveGreen else NegativeRed

                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(deltaColor.copy(alpha = 0.2f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(text = deltaBadge, color = deltaColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = snap.reason, color = TextPrimary, fontSize = 12.sp)
                                        Text(text = "Matchday ${snap.matchday} • Season ${snap.seasonYear} • CA ${snap.currentAbility}", color = TextSecondary, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Individual Awards Section
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = "Awards",
                                tint = WarningAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "INDIVIDUAL AWARDS & HONOURS",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (player.awards.isEmpty()) {
                            Text(
                                text = "No major awards won yet. Ready to log future achievements (Ballon d'Or, Golden Boot, Player of the Season, Goalkeeper of the Season).",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        } else {
                            player.awards.forEach { award ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurfaceVariant),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, WarningAmber.copy(alpha = 0.4f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MilitaryTech,
                                            contentDescription = "Trophy",
                                            tint = WarningAmber,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = award.title,
                                                    color = TextPrimary,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "(${award.year})",
                                                    color = WarningAmber,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Text(
                                                text = "${award.competitionName} • ${award.description}",
                                                color = TextSecondary,
                                                fontSize = 11.sp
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

    if (showBidDialog && userClub != null) {
        TransferBidDialog(
            player = player,
            fromClubName = clubName,
            userClub = userClub,
            initialType = bidInitialType,
            onDismiss = { showBidDialog = false },
            onSubmitBid = { offer, type ->
                showBidDialog = false
                onSubmitBid?.invoke(offer, type)
            }
        )
    }

    if (showRenewalDialog && userClub != null) {
        PersonalTermsDialog(
            player = player,
            userClub = userClub,
            isRenewal = true,
            counterDemands = null,
            onDismiss = { showRenewalDialog = false },
            onSubmitTerms = { terms ->
                showRenewalDialog = false
                onOfferRenewal?.invoke(terms)
            }
        )
    }

    if (showInteractionDialog && userClub != null) {
        val rel = playerRelationship ?: PlayerInteractionEngine.getOrCreateRelationship(player)
        PlayerInteractionDialog(
            player = player,
            club = userClub,
            currentRelationship = rel,
            activePromises = activePromises,
            interactionHistory = interactionHistory,
            currentMatchday = currentMatchday,
            seasonYear = seasonYear,
            onDismiss = { showInteractionDialog = false },
            onSubmitInteraction = { topic, option ->
                onInitiateInteraction?.invoke(topic, option)
            }
        )
    }
}

@Composable
private fun PlayerInteractionDialog(
    player: Player,
    club: Club,
    currentRelationship: PlayerRelationship,
    activePromises: List<PlayerPromise>,
    interactionHistory: List<PlayerInteractionRecord>,
    currentMatchday: Int,
    seasonYear: Int,
    onDismiss: () -> Unit,
    onSubmitInteraction: (InteractionTopic, InteractionDialogueOption) -> InteractionResult?
) {
    val topics = remember(player, club, currentRelationship) {
        PlayerInteractionEngine.getAvailableTopics(
            player = player,
            club = club,
            relationship = currentRelationship,
            currentMatchday = currentMatchday,
            seasonYear = seasonYear,
            activePromises = activePromises
        )
    }

    var selectedTab by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var selectedTopic by remember { mutableStateOf<InteractionTopic?>(null) }
    var lastInteractionOutcome by remember { mutableStateOf<InteractionResult?>(null) }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Chat,
                        contentDescription = null,
                        tint = EmeraldAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Speak with ${player.name}",
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(EmeraldAccent.copy(alpha = 0.15f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${currentRelationship.trustScore}% Trust",
                        color = EmeraldAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
            ) {
                // Tab Selection
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(PitchDarkSurfaceVariant)
                        .padding(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selectedTab == 0) EmeraldAccent else Color.Transparent)
                            .clickable { selectedTab = 0 }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Topics (${topics.size})",
                            color = if (selectedTab == 0) PitchDarkBg else TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selectedTab == 1) EmeraldAccent else Color.Transparent)
                            .clickable { selectedTab = 1 }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "History (${interactionHistory.size})",
                            color = if (selectedTab == 1) PitchDarkBg else TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (lastInteractionOutcome != null) {
                    val outcome = lastInteractionOutcome!!
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(PitchDarkSurfaceVariant)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "PLAYER REACTION",
                            color = EmeraldAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "\"${outcome.playerResponseText}\"",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                            lineHeight = 18.sp
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(PitchDarkSurface)
                                .padding(8.dp)
                        ) {
                            Text(
                                text = outcome.outcomeSummary,
                                color = PositiveGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (outcome.newPromise != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(WarningAmber.copy(alpha = 0.15f))
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = "🤝 Active Promise Created: ${outcome.newPromise.description} (Deadline: Matchday ${outcome.newPromise.deadlineMatchday})",
                                    color = WarningAmber,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = {
                                lastInteractionOutcome = null
                                selectedTopic = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Continue", color = PitchDarkBg, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                } else if (selectedTab == 0) {
                    if (selectedTopic == null) {
                        // Category / Topic Browser
                        val categories = remember(topics) { topics.map { it.category }.distinct() }
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(categories) { cat ->
                                val catTopics = topics.filter { it.category == cat }
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurfaceVariant),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = "${cat.icon} ${cat.title}",
                                            color = EmeraldAccent,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        catTopics.forEach { top ->
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(PitchDarkSurface)
                                                    .clickable { selectedTopic = top }
                                                    .padding(8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = top.title,
                                                        color = TextPrimary,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    Text(
                                                        text = "Discuss ›",
                                                        color = EmeraldAccent,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Topic detail view with dialogue options
                        val top = selectedTopic!!
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = top.title,
                                        color = EmeraldAccent,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    TextButton(onClick = { selectedTopic = null }) {
                                        Text("‹ Change Topic", color = TextSecondary, fontSize = 11.sp)
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(PitchDarkSurfaceVariant)
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = "\"${top.managerPrompt}\"",
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "SELECT YOUR RESPONSE / INSTRUCTION:",
                                    color = TextSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                )
                            }

                            items(top.options, key = { it.id }) { opt ->
                                val toneColor = when (opt.tone) {
                                    DialogueTone.ENCOURAGING -> PositiveGreen
                                    DialogueTone.FIRM -> EmeraldAccent
                                    DialogueTone.DEMANDING -> WarningAmber
                                    DialogueTone.SYMPATHETIC -> Color(0xFF38BDF8)
                                    DialogueTone.PROMISSORY -> Color(0xFFA855F7)
                                    DialogueTone.DISMISSIVE -> NegativeRed
                                }

                                Card(
                                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurfaceVariant),
                                    shape = RoundedCornerShape(8.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val res = onSubmitInteraction(top, opt)
                                            lastInteractionOutcome = res
                                        }
                                        .testTag("opt_${opt.id}")
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(toneColor.copy(alpha = 0.18f))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = opt.tone.name,
                                                    color = toneColor,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }

                                            if (opt.newPromise != null) {
                                                Text(
                                                    text = "🤝 Involves Promise",
                                                    color = WarningAmber,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(6.dp))

                                        Text(
                                            text = opt.text,
                                            color = TextPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Interaction History
                    if (interactionHistory.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No conversation records yet with ${player.name}.",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(interactionHistory, key = { it.id }) { rec ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurfaceVariant),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = rec.topicTitle,
                                                color = EmeraldAccent,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp
                                            )
                                            Text(
                                                text = "MD ${rec.matchday} • ${rec.seasonYear}",
                                                color = TextSecondary,
                                                fontSize = 10.sp
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(text = "You: \"${rec.managerChoiceText}\"", color = TextPrimary, fontSize = 11.sp)
                                        Text(
                                            text = "${player.name}: \"${rec.playerResponseText}\"",
                                            color = TextSecondary,
                                            fontSize = 11.sp,
                                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(text = rec.outcomeSummary, color = PositiveGreen, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) {
                Text("Close", color = TextSecondary)
            }
        },
        containerColor = PitchDarkSurface
    )
}

@Composable
private fun AttributeColorRow(label: String, value: Int, effectiveValue: Int? = null) {
    val displayVal = effectiveValue ?: value
    val attributeColor = when {
        displayVal >= 80 -> PositiveGreen
        displayVal >= 70 -> EmeraldAccent
        displayVal >= 55 -> WarningAmber
        else -> Color(0xFFEF4444)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = TextSecondary, fontSize = 13.sp)

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (effectiveValue != null && effectiveValue != value) {
                Text(
                    text = "$value",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(end = 4.dp)
                )
                Text(
                    text = "➔",
                    color = TextSecondary,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(end = 4.dp)
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(attributeColor.copy(alpha = 0.2f))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "$displayVal",
                    color = attributeColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            if (effectiveValue != null && effectiveValue != value) {
                val delta = effectiveValue - value
                val deltaText = if (delta > 0) "+$delta" else "$delta"
                val deltaColor = if (delta > 0) PositiveGreen else Color(0xFFEF4444)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = deltaText,
                    color = deltaColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun StatBox(label: String, value: String, isHighlight: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = if (isHighlight) EmeraldAccent else TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            color = TextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}
