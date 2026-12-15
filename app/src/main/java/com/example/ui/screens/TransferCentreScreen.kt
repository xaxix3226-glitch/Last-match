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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Club
import com.example.data.model.GameState
import com.example.data.model.Player
import com.example.domain.market.PlayerMarketValueCalculator
import com.example.domain.transfer.ClubOfferTerms
import com.example.domain.transfer.DealStage
import com.example.domain.transfer.PersonalTerms
import com.example.domain.transfer.TransferEvaluationEngine
import com.example.domain.transfer.TransferHistoryRecord
import com.example.domain.transfer.TransferNegotiation
import com.example.domain.transfer.TransferType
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
fun TransferCentreScreen(
    gameState: GameState,
    onBack: () -> Unit,
    onRespondToClubCounter: (String, Boolean) -> Unit,
    onSubmitPersonalTerms: (String, PersonalTerms) -> Unit,
    onRespondToPlayerCounter: (String, Boolean) -> Unit,
    onOfferRenewal: (Player, PersonalTerms) -> Unit,
    onFinalizeTransfer: (String) -> Unit,
    onCancelNegotiation: (String) -> Unit,
    onViewPlayerProfile: (Player, String) -> Unit,
    onExecuteLoan: (String, String, String, com.example.domain.loan.LoanOfferTerms) -> Unit = { _, _, _, _ -> },
    onRecallPlayer: (String) -> Unit = {},
    onExtendLoan: (String, Int) -> Unit = { _, _ -> },
    onExecutePurchaseClause: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    androidx.activity.compose.BackHandler(onBack = onBack)

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var negotiationForTerms by remember { mutableStateOf<TransferNegotiation?>(null) }
    var playerForRenewal by remember { mutableStateOf<Player?>(null) }
    var confirmFinalizeNegotiationId by remember { mutableStateOf<String?>(null) }

    val userClub = gameState.userClub
    val isWindowOpen = TransferEvaluationEngine.isTransferWindowOpen(gameState.calendarDate)
    val activeDealsCount = gameState.activeNegotiations.count { !it.isFinished }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Transfer Centre",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("btn_transfer_centre_back")) {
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
        containerColor = PitchDarkBg,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Club Finances & Window Status Bar
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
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
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (isWindowOpen) PositiveGreen else NegativeRed)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isWindowOpen) "TRANSFER WINDOW OPEN" else "TRANSFER WINDOW CLOSED",
                                color = if (isWindowOpen) PositiveGreen else WarningAmber,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }

                        Text(
                            text = gameState.calendarDate,
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = "Transfer Budget", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = PlayerMarketValueCalculator.formatCurrency(userClub.transferBudget),
                                color = PositiveGreen,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "Club Balance", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = PlayerMarketValueCalculator.formatCurrency(userClub.balance),
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(text = "Wage Spend / Budget", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "£${"%,d".format(userClub.weeklyWageSpend)} / £${"%,d".format(userClub.weeklyWageBudget)}",
                                color = if (userClub.weeklyWageSpend <= userClub.weeklyWageBudget) EmeraldAccent else NegativeRed,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Segmented Tab Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(PitchDarkSurfaceVariant)
                    .padding(4.dp)
            ) {
                listOf(
                    0 to "Deals ($activeDealsCount)",
                    1 to "Loans (${gameState.activeLoans.count { it.isActive }})",
                    2 to "Contracts",
                    3 to "Transfers (${gameState.transferHistory.size})",
                    4 to "AI News (${gameState.aiDecisionLogs.size})"
                ).forEach { (idx, title) ->
                    val isSelected = selectedTabIndex == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) EmeraldAccent else Color.Transparent)
                            .clickable { selectedTabIndex = idx }
                            .padding(vertical = 8.dp)
                            .testTag("transfer_centre_tab_$idx"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = title,
                            color = if (isSelected) PitchDarkBg else TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                    }
                }
            }

            // Tab Content
            when (selectedTabIndex) {
                0 -> ActiveNegotiationsTab(
                    negotiations = gameState.activeNegotiations,
                    userClub = userClub,
                    onOpenTermsDialog = { neg -> negotiationForTerms = neg },
                    onRespondToClubCounter = onRespondToClubCounter,
                    onRespondToPlayerCounter = onRespondToPlayerCounter,
                    onPromptFinalize = { negId -> confirmFinalizeNegotiationId = negId },
                    onCancelNegotiation = onCancelNegotiation
                )
                1 -> LoansSection(
                    gameState = gameState,
                    onExecuteLoan = onExecuteLoan,
                    onRecallPlayer = onRecallPlayer,
                    onExtendLoan = onExtendLoan,
                    onExecutePurchaseClause = onExecutePurchaseClause,
                    onViewPlayerProfile = onViewPlayerProfile
                )
                2 -> ContractsAndExpiryTab(
                    userClub = userClub,
                    seasonYear = gameState.seasonYear,
                    onOpenRenewalDialog = { player -> playerForRenewal = player },
                    onViewProfile = { player -> onViewPlayerProfile(player, userClub.name) }
                )
                3 -> TransferHistoryTab(history = gameState.transferHistory, userClubId = userClub.id)
                4 -> AiActivityTab(decisions = gameState.aiDecisionLogs)
            }
        }
    }

    // Modal: Negotiate Personal Terms
    negotiationForTerms?.let { neg ->
        val dummyPlayer = Player(
            id = neg.playerId,
            name = neg.playerName,
            age = neg.playerAge,
            position = neg.playerPosition,
            pace = 70, passing = 70, shooting = 70, defending = 70, stamina = 70, morale = 70
        )
        PersonalTermsDialog(
            player = dummyPlayer,
            userClub = userClub,
            isRenewal = neg.type == TransferType.CONTRACT_RENEWAL,
            counterDemands = neg.playerCounterTerms,
            onDismiss = { negotiationForTerms = null },
            onSubmitTerms = { terms ->
                onSubmitPersonalTerms(neg.id, terms)
                negotiationForTerms = null
            }
        )
    }

    // Modal: Squad Player Contract Renewal
    playerForRenewal?.let { p ->
        PersonalTermsDialog(
            player = p,
            userClub = userClub,
            isRenewal = true,
            counterDemands = null,
            onDismiss = { playerForRenewal = null },
            onSubmitTerms = { terms ->
                onOfferRenewal(p, terms)
                playerForRenewal = null
            }
        )
    }

    // Confirmation Alert: Finalize Deal
    confirmFinalizeNegotiationId?.let { negId ->
        val neg = gameState.activeNegotiations.firstOrNull { it.id == negId }
        AlertDialog(
            onDismissRequest = { confirmFinalizeNegotiationId = null },
            title = {
                Text(text = "Finalize Transfer?", color = TextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Column {
                    Text(
                        text = "Are you sure you want to sign ${neg?.playerName} to ${userClub.name}?",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "• Transfer Fee: ${PlayerMarketValueCalculator.formatCurrency(neg?.clubOffer?.upfrontFee ?: 0L)}",
                        color = TextPrimary,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "• Weekly Wage: £${"%,d".format(neg?.personalTerms?.weeklyWage ?: 0L)}/wk",
                        color = PositiveGreen,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "• Contract Duration: ${neg?.personalTerms?.contractLengthYears ?: 3} years",
                        color = TextPrimary,
                        fontSize = 12.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onFinalizeTransfer(negId)
                        confirmFinalizeNegotiationId = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                    modifier = Modifier.testTag("btn_confirm_finalize_transfer")
                ) {
                    Text("Confirm & Sign", color = PitchDarkBg, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { confirmFinalizeNegotiationId = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            containerColor = PitchDarkSurface
        )
    }
}

@Composable
private fun ActiveNegotiationsTab(
    negotiations: List<TransferNegotiation>,
    userClub: Club,
    onOpenTermsDialog: (TransferNegotiation) -> Unit,
    onRespondToClubCounter: (String, Boolean) -> Unit,
    onRespondToPlayerCounter: (String, Boolean) -> Unit,
    onPromptFinalize: (String) -> Unit,
    onCancelNegotiation: (String) -> Unit
) {
    if (negotiations.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.SwapHoriz,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "No active negotiations",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Browse the Scouting market to submit bids, scout talent or propose loans.",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(negotiations, key = { it.id }) { neg ->
            NegotiationCard(
                neg = neg,
                userClub = userClub,
                onOpenTermsDialog = { onOpenTermsDialog(neg) },
                onRespondToClubCounter = onRespondToClubCounter,
                onRespondToPlayerCounter = onRespondToPlayerCounter,
                onPromptFinalize = { onPromptFinalize(neg.id) },
                onCancelNegotiation = { onCancelNegotiation(neg.id) }
            )
        }
    }
}

@Composable
private fun NegotiationCard(
    neg: TransferNegotiation,
    userClub: Club,
    onOpenTermsDialog: () -> Unit,
    onRespondToClubCounter: (String, Boolean) -> Unit,
    onRespondToPlayerCounter: (String, Boolean) -> Unit,
    onPromptFinalize: () -> Unit,
    onCancelNegotiation: () -> Unit
) {
    val stageColor = when (neg.stage) {
        DealStage.OFFER_ACCEPTED, DealStage.TERMS_ACCEPTED, DealStage.COMPLETED -> PositiveGreen
        DealStage.OFFER_COUNTERED, DealStage.TERMS_COUNTERED -> WarningAmber
        DealStage.OFFER_REJECTED, DealStage.TERMS_REJECTED, DealStage.CANCELLED -> NegativeRed
        else -> EmeraldAccent
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("neg_card_${neg.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: Player info + Deal Type Tag
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = neg.playerName,
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${neg.playerPosition.shortName} (${neg.playerAge} yrs) • ${neg.fromClubName} ➔ ${neg.toClubName}",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(PitchDarkSurfaceVariant)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = neg.type.label,
                        color = EmeraldAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Stage Badge & Status Message
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(stageColor.copy(alpha = 0.12f))
                    .border(1.dp, stageColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = when (neg.stage) {
                            DealStage.COMPLETED -> Icons.Default.CheckCircle
                            DealStage.OFFER_REJECTED, DealStage.TERMS_REJECTED, DealStage.CANCELLED -> Icons.Default.Close
                            DealStage.OFFER_COUNTERED, DealStage.TERMS_COUNTERED -> Icons.Default.Warning
                            else -> Icons.Default.HourglassEmpty
                        },
                        contentDescription = null,
                        tint = stageColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = neg.stage.label,
                            color = stageColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (neg.statusMessage.isNotEmpty()) {
                            Text(
                                text = neg.statusMessage,
                                color = TextPrimary,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Financial Terms Summary
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(PitchDarkSurfaceVariant)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(text = "Offered Fee", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (neg.type == TransferType.PERMANENT) PlayerMarketValueCalculator.formatCurrency(neg.clubOffer.upfrontFee) else if (neg.type == TransferType.FREE_AGENT) "Free Transfer" else "Loan",
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (neg.clubOffer.sellOnClausePercent > 0) {
                    Column {
                        Text(text = "Sell-On", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text(text = "${neg.clubOffer.sellOnClausePercent}%", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(text = "Personal Terms", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (neg.personalTerms != null) "£${"%,d".format(neg.personalTerms.weeklyWage)}/wk (${neg.personalTerms.contractLengthYears} yrs)" else "Pending",
                        color = if (neg.personalTerms != null) PositiveGreen else TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action Buttons Contextually Based on Deal Stage
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (neg.stage) {
                    DealStage.OFFER_COUNTERED -> {
                        val counterFee = neg.clubCounterOffer?.upfrontFee ?: 0L
                        Button(
                            onClick = { onRespondToClubCounter(neg.id, true) },
                            colors = ButtonDefaults.buttonColors(containerColor = PositiveGreen),
                            modifier = Modifier.weight(1f).testTag("btn_accept_club_counter_${neg.id}")
                        ) {
                            Text("Accept Counter (${PlayerMarketValueCalculator.formatCurrency(counterFee)})", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { onRespondToClubCounter(neg.id, false) },
                            modifier = Modifier.weight(1f).testTag("btn_reject_club_counter_${neg.id}")
                        ) {
                            Text("Walk Away", color = NegativeRed, fontSize = 11.sp)
                        }
                    }

                    DealStage.OFFER_ACCEPTED -> {
                        Button(
                            onClick = onOpenTermsDialog,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                            modifier = Modifier.weight(1f).testTag("btn_negotiate_terms_${neg.id}")
                        ) {
                            Text("Negotiate Personal Terms", color = PitchDarkBg, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = onCancelNegotiation,
                            modifier = Modifier.testTag("btn_cancel_deal_${neg.id}")
                        ) {
                            Text("Cancel Deal", color = TextSecondary, fontSize = 11.sp)
                        }
                    }

                    DealStage.TERMS_COUNTERED -> {
                        val cWage = neg.playerCounterTerms?.weeklyWage ?: 0L
                        Button(
                            onClick = { onRespondToPlayerCounter(neg.id, true) },
                            colors = ButtonDefaults.buttonColors(containerColor = PositiveGreen),
                            modifier = Modifier.weight(1f).testTag("btn_accept_player_counter_${neg.id}")
                        ) {
                            Text("Agree Demands (£${"%,d".format(cWage)}/wk)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = onOpenTermsDialog,
                            modifier = Modifier.weight(1f).testTag("btn_renegotiate_terms_${neg.id}")
                        ) {
                            Text("Counter-Offer", color = EmeraldAccent, fontSize = 11.sp)
                        }

                        OutlinedButton(
                            onClick = { onRespondToPlayerCounter(neg.id, false) },
                            modifier = Modifier.testTag("btn_reject_player_counter_${neg.id}")
                        ) {
                            Text("Cancel", color = NegativeRed, fontSize = 11.sp)
                        }
                    }

                    DealStage.TERMS_ACCEPTED -> {
                        Button(
                            onClick = onPromptFinalize,
                            colors = ButtonDefaults.buttonColors(containerColor = PositiveGreen),
                            modifier = Modifier.weight(1f).testTag("btn_finalize_deal_${neg.id}")
                        ) {
                            Text("Finalize Transfer & Register", color = PitchDarkBg, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    DealStage.COMPLETED -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Deal Successfully Finalized", color = PositiveGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    else -> {
                        // Pending actions or rejected
                        if (!neg.isFinished) {
                            OutlinedButton(
                                onClick = onCancelNegotiation,
                                modifier = Modifier.fillMaxWidth().testTag("btn_cancel_deal_${neg.id}")
                            ) {
                                Text("Withdraw Offer", color = TextSecondary, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContractsAndExpiryTab(
    userClub: Club,
    seasonYear: Int,
    onOpenRenewalDialog: (Player) -> Unit,
    onViewProfile: (Player) -> Unit
) {
    val sortedSquad = userClub.squad.sortedBy { it.contractExpiryYear }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(sortedSquad, key = { it.id }) { player ->
            val remainingYears = player.contractExpiryYear - seasonYear
            val isUrgent = remainingYears <= 1

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("contract_card_${player.id}"),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (isUrgent) WarningAmber.copy(alpha = 0.6f) else PitchDarkCardBorder
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onViewProfile(player) }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = player.name,
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (isUrgent) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(WarningAmber.copy(alpha = 0.2f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (remainingYears <= 0) "EXPIRED" else "< 1 YR",
                                        color = WarningAmber,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Text(
                            text = "${player.position.shortName} • CA: ${player.ca} • Wage: £${"%,d".format(player.effectiveWeeklyWage)}/wk",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )

                        Text(
                            text = "Expires: ${player.contractExpiryYear} (${if (remainingYears <= 0) "Immediate free agent risk" else "$remainingYears yrs left"})",
                            color = if (isUrgent) WarningAmber else TextSecondary,
                            fontSize = 11.sp
                        )
                    }

                    Button(
                        onClick = { onOpenRenewalDialog(player) },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("btn_renew_${player.id}")
                    ) {
                        Text("Renew", color = PitchDarkBg, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun TransferHistoryTab(
    history: List<TransferHistoryRecord>,
    userClubId: String
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedScope by remember { mutableIntStateOf(0) } // 0 = All Clubs, 1 = AI Clubs Only, 2 = My Club Only
    var selectedType by remember { mutableStateOf("All") } // "All", "Permanent", "Loan", "Free"

    val filtered = remember(history, searchQuery, selectedScope, selectedType) {
        history.filter { record ->
            val matchesSearch = searchQuery.isBlank() ||
                    record.playerName.contains(searchQuery, ignoreCase = true) ||
                    record.fromClubName.contains(searchQuery, ignoreCase = true) ||
                    record.toClubName.contains(searchQuery, ignoreCase = true)

            val matchesScope = when (selectedScope) {
                1 -> record.fromClubId != userClubId && record.toClubId != userClubId // AI only
                2 -> record.fromClubId == userClubId || record.toClubId == userClubId // My club only
                else -> true
            }

            val matchesType = when (selectedType) {
                "Permanent" -> record.type == TransferType.PERMANENT
                "Loan" -> record.type == TransferType.LOAN
                "Free" -> record.type == TransferType.FREE_AGENT
                else -> true
            }

            matchesSearch && matchesScope && matchesType
        }
    }

    val totalPermanentSpend = remember(history) {
        history.filter { it.type == TransferType.PERMANENT }.sumOf { it.fee }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("completed_transfers_container")
    ) {
        // Summary & Search Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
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
                    Column {
                        Text(
                            text = "COMPLETED TRANSFERS",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "${history.size} Total Deals • Spend: ${PlayerMarketValueCalculator.formatCurrency(totalPermanentSpend)}",
                            color = PositiveGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(EmeraldAccent.copy(alpha = 0.15f))
                            .border(1.dp, EmeraldAccent.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${filtered.size} shown",
                            color = EmeraldAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search player or club...", color = TextSecondary, fontSize = 12.sp) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.Search, contentDescription = "Search", tint = TextSecondary, modifier = Modifier.size(18.dp))
                    },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(24.dp)) {
                                Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear", tint = TextSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = EmeraldAccent,
                        unfocusedBorderColor = PitchDarkCardBorder,
                        focusedContainerColor = PitchDarkBg,
                        unfocusedContainerColor = PitchDarkBg
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("transfer_history_search_input")
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Scope & Type Filter Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("All Clubs", "AI Rivals", "My Club").forEachIndexed { idx, label ->
                        val isSel = selectedScope == idx
                        FilterChip(
                            selected = isSel,
                            onClick = { selectedScope = idx },
                            label = { Text(label, fontSize = 10.sp, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldAccent.copy(alpha = 0.25f),
                                selectedLabelColor = EmeraldAccent,
                                containerColor = PitchDarkSurfaceVariant,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSel,
                                borderColor = PitchDarkCardBorder,
                                selectedBorderColor = EmeraldAccent
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("All", "Permanent", "Loan", "Free").forEach { tLabel ->
                        val isSel = selectedType == tLabel
                        FilterChip(
                            selected = isSel,
                            onClick = { selectedType = tLabel },
                            label = { Text(tLabel, fontSize = 10.sp, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldAccent.copy(alpha = 0.25f),
                                selectedLabelColor = EmeraldAccent,
                                containerColor = PitchDarkSurfaceVariant,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSel,
                                borderColor = PitchDarkCardBorder,
                                selectedBorderColor = EmeraldAccent
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (history.isEmpty()) "No transfer records yet" else "No matching transfers found",
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (history.isEmpty())
                            "Completed transfers, signings, and loans will be recorded here as clubs do business."
                        else
                            "Try clearing your search query or adjusting your filters.",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 4.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("completed_transfers_list"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { record ->
                    val isMyClubInvolved = record.fromClubId == userClubId || record.toClubId == userClubId

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("history_record_${record.id}")
                            .testTag("completed_transfer_${record.id}"),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isMyClubInvolved) PitchDarkSurface.copy(alpha = 0.95f) else PitchDarkSurface
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isMyClubInvolved) EmeraldAccent.copy(alpha = 0.5f) else PitchDarkCardBorder
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            // Top Row: Player Name + Fee Badge
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = record.playerName,
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (isMyClubInvolved) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(EmeraldAccent)
                                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                        ) {
                                            Text("YOUR CLUB", color = PitchDarkBg, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                Text(
                                    text = if (record.fee > 0L) PlayerMarketValueCalculator.formatCurrency(record.fee) else record.type.label,
                                    color = when {
                                        record.fee > 0L -> PositiveGreen
                                        record.type == TransferType.LOAN -> Color(0xFF64B5F6)
                                        else -> EmeraldAccent
                                    },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Middle Row: Club ➔ Club
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(PitchDarkSurfaceVariant)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = record.fromClubName.ifEmpty { "Free Agent" },
                                        color = TextSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "to",
                                    tint = EmeraldAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(PitchDarkSurfaceVariant)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = record.toClubName,
                                        color = TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Bottom Row: Details and Date
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = record.details,
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = record.date,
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

@Composable
private fun AiActivityTab(
    decisions: List<com.example.domain.ai.AiTransferDecision>
) {
    if (decisions.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No AI transfer news yet.\n\nRival managers will scout targets, submit bids, sign free agents, negotiate loans, and renew contracts as the season progresses.",
                color = TextSecondary,
                fontSize = 13.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                lineHeight = 18.sp
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(decisions, key = { it.id }) { item ->
                val badgeColor = when (item.actionType) {
                    com.example.domain.ai.AiActionType.BUY_PLAYER -> PositiveGreen
                    com.example.domain.ai.AiActionType.SIGN_FREE_AGENT -> PositiveGreen
                    com.example.domain.ai.AiActionType.RENEW_CONTRACT -> EmeraldAccent
                    com.example.domain.ai.AiActionType.LOAN_IN -> Color(0xFF64B5F6)
                    com.example.domain.ai.AiActionType.SELL_SURPLUS -> NegativeRed
                    com.example.domain.ai.AiActionType.COMPETING_BID -> WarningAmber
                }

                Card(
                    modifier = Modifier.fillMaxWidth().testTag("ai_decision_item_${item.id}"),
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
                                text = item.clubName,
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(badgeColor.copy(alpha = 0.2f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = item.actionType.name.replace("_", " "),
                                    color = badgeColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = item.targetPlayerName,
                            color = EmeraldAccent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        if (item.financialTerms.isNotBlank()) {
                            Text(
                                text = item.financialTerms,
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = item.decisionReason,
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "Matchday ${item.matchday}", color = TextSecondary, fontSize = 10.sp)
                            Text(text = item.date, color = TextSecondary, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}
