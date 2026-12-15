package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.window.Dialog
import com.example.data.model.Club
import com.example.data.model.GameState
import com.example.data.model.Player
import com.example.data.model.PositionCategory
import com.example.domain.loan.LoanAgreement
import com.example.domain.loan.LoanDurationType
import com.example.domain.loan.LoanOfferTerms
import com.example.domain.loan.PurchaseOptionType
import com.example.domain.market.PlayerMarketValueCalculator
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NegativeRed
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

@Composable
fun LoansSection(
    gameState: GameState,
    onExecuteLoan: (String, String, String, LoanOfferTerms) -> Unit,
    onRecallPlayer: (String) -> Unit,
    onExtendLoan: (String, Int) -> Unit,
    onExecutePurchaseClause: (String) -> Unit,
    onViewPlayerProfile: (Player, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var subTab by remember { mutableIntStateOf(0) } // 0: Active Loans, 1: Available for Loan
    var activeFilter by remember { mutableIntStateOf(0) } // 0: All, 1: Loaned In, 2: Loaned Out
    var searchQuery by remember { mutableStateOf("") }
    var selectedPositionCategory by remember { mutableStateOf<PositionCategory?>(null) }

    var selectedLoanForReport by remember { mutableStateOf<LoanAgreement?>(null) }
    var selectedPlayerForLoanDeal by remember { mutableStateOf<Pair<Player, Club>?>(null) }
    var confirmRecallAgreement by remember { mutableStateOf<LoanAgreement?>(null) }
    var confirmExtendAgreement by remember { mutableStateOf<LoanAgreement?>(null) }
    var confirmBuyAgreement by remember { mutableStateOf<LoanAgreement?>(null) }

    val userClub = gameState.userClub
    val activeLoans = gameState.activeLoans.filter { it.isActive }
    val loanedIn = activeLoans.filter { it.borrowingClubId == userClub.id }
    val loanedOut = activeLoans.filter { it.parentClubId == userClub.id }

    Column(modifier = modifier.fillMaxWidth()) {
        // Sub-Tab Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(PitchDarkSurfaceVariant)
                .padding(3.dp)
        ) {
            listOf(
                0 to "Active Loans (${activeLoans.size})",
                1 to "Available for Loan"
            ).forEach { (idx, title) ->
                val isSel = subTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isSel) EmeraldAccent else Color.Transparent)
                        .clickable { subTab = idx }
                        .padding(vertical = 7.dp)
                        .testTag("loan_subtab_$idx"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        color = if (isSel) Color(0xFF0E1114) else TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (subTab == 0) {
            // Filter: All, Loaned In, Loaned Out
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    0 to "All (${activeLoans.size})",
                    1 to "Loaned In (${loanedIn.size})",
                    2 to "Loaned Out (${loanedOut.size})"
                ).forEach { (idx, title) ->
                    val isSel = activeFilter == idx
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isSel) EmeraldAccent.copy(alpha = 0.2f) else PitchDarkSurface)
                            .border(1.dp, if (isSel) EmeraldAccent else PitchDarkCardBorder, RoundedCornerShape(6.dp))
                            .clickable { activeFilter = idx }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("loan_filter_chip_$idx")
                    ) {
                        Text(
                            text = title,
                            color = if (isSel) EmeraldAccent else TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            val displayedLoans = when (activeFilter) {
                1 -> loanedIn
                2 -> loanedOut
                else -> activeLoans
            }

            if (displayedLoans.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = null,
                            tint = TextSecondary.copy(alpha = 0.5f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (activeFilter == 1) "No players currently loaned in."
                            else if (activeFilter == 2) "No players currently loaned out."
                            else "No active loan agreements registered in the league.",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(displayedLoans, key = { it.id }) { agreement ->
                        LoanCard(
                            agreement = agreement,
                            isUserBorrower = agreement.borrowingClubId == userClub.id,
                            isUserParent = agreement.parentClubId == userClub.id,
                            onOpenReport = { selectedLoanForReport = agreement },
                            onRecall = { confirmRecallAgreement = agreement },
                            onExtend = { confirmExtendAgreement = agreement },
                            onBuy = { confirmBuyAgreement = agreement },
                            onViewProfile = {
                                val p = gameState.clubs.flatMap { it.squad }.firstOrNull { it.id == agreement.playerId }
                                if (p != null) onViewPlayerProfile(p, agreement.borrowingClubName)
                            }
                        )
                    }
                }
            }
        } else {
            // Available for loan market
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                // Search Field
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search available loan targets...", color = TextSecondary, fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear", tint = TextSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = PitchDarkSurface,
                        unfocusedContainerColor = PitchDarkSurface,
                        focusedBorderColor = EmeraldAccent,
                        unfocusedBorderColor = PitchDarkCardBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("loan_search_input")
                )

                // Position Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        null to "All",
                        PositionCategory.GOALKEEPER to "GK",
                        PositionCategory.DEFENDER to "DEF",
                        PositionCategory.MIDFIELDER to "MID",
                        PositionCategory.FORWARD to "FWD"
                    ).forEach { (cat, label) ->
                        val isSel = selectedPositionCategory == cat
                        FilterChip(
                            selected = isSel,
                            onClick = { selectedPositionCategory = cat },
                            label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = PitchDarkSurface,
                                selectedContainerColor = EmeraldAccent.copy(alpha = 0.25f),
                                labelColor = TextSecondary,
                                selectedLabelColor = EmeraldAccent
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSel,
                                borderColor = PitchDarkCardBorder,
                                selectedBorderColor = EmeraldAccent
                            ),
                            modifier = Modifier.testTag("loan_pos_chip_${label}")
                        )
                    }
                }

                // Collect candidate loan targets from AI clubs
                val loanCandidates = remember(gameState, searchQuery, selectedPositionCategory) {
                    val list = mutableListOf<Pair<Player, Club>>()
                    gameState.clubs.filter { !it.isUserControlled }.forEach { club ->
                        club.squad.forEach { player ->
                            val matchesSearch = searchQuery.isBlank() || player.name.contains(searchQuery, ignoreCase = true)
                            val matchesCat = selectedPositionCategory == null || player.position.category == selectedPositionCategory
                            // Candidate if not starter and not on loan
                            val isEligible = !player.isLoaned && player.id !in club.startingLineupIds
                            if (matchesSearch && matchesCat && isEligible) {
                                list.add(player to club)
                            }
                        }
                    }
                    list.sortedByDescending { it.first.pa }
                }

                if (loanCandidates.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text("No loan candidates match your search filters.", color = TextSecondary, fontSize = 13.sp)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(loanCandidates.take(50), key = { it.first.id }) { (player, club) ->
                            AvailableLoanPlayerRow(
                                player = player,
                                club = club,
                                onProposeLoan = { selectedPlayerForLoanDeal = player to club },
                                onViewProfile = { onViewPlayerProfile(player, club.name) }
                            )
                        }
                    }
                }
            }
        }
    }

    // Modal Dialogs
    if (selectedLoanForReport != null) {
        LoanReportDialog(
            agreement = selectedLoanForReport!!,
            onDismiss = { selectedLoanForReport = null }
        )
    }

    if (selectedPlayerForLoanDeal != null) {
        val (player, parentClub) = selectedPlayerForLoanDeal!!
        LoanNegotiationDialog(
            player = player,
            parentClub = parentClub,
            userClub = userClub,
            onDismiss = { selectedPlayerForLoanDeal = null },
            onSubmitAgreement = { terms ->
                selectedPlayerForLoanDeal = null
                onExecuteLoan(player.id, parentClub.id, userClub.id, terms)
            }
        )
    }

    // Confirm Early Recall Dialog
    if (confirmRecallAgreement != null) {
        val ag = confirmRecallAgreement!!
        AlertDialog(
            onDismissRequest = { confirmRecallAgreement = null },
            title = { Text("Confirm Recall from Loan", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Recall ${ag.playerName} early from ${ag.borrowingClubName}? The player will immediately return to your squad with original wages restored.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val agId = ag.id
                        confirmRecallAgreement = null
                        onRecallPlayer(agId)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WarningAmber)
                ) {
                    Text("Recall Now", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { confirmRecallAgreement = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            containerColor = PitchDarkSurface
        )
    }

    // Confirm Extension Dialog
    if (confirmExtendAgreement != null) {
        val ag = confirmExtendAgreement!!
        AlertDialog(
            onDismissRequest = { confirmExtendAgreement = null },
            title = { Text("Extend Loan Agreement", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Extend ${ag.playerName}'s loan spell at ${ag.borrowingClubName} by an additional 12 months?",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val agId = ag.id
                        confirmExtendAgreement = null
                        onExtendLoan(agId, 12)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent)
                ) {
                    Text("Extend 12 Months", color = Color(0xFF0E1114), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { confirmExtendAgreement = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            containerColor = PitchDarkSurface
        )
    }

    // Confirm Purchase Clause Dialog
    if (confirmBuyAgreement != null) {
        val ag = confirmBuyAgreement!!
        AlertDialog(
            onDismissRequest = { confirmBuyAgreement = null },
            title = { Text("Exercise Option to Buy", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        "Activate the £${"%,d".format(ag.purchaseOptionPrice)} purchase clause to sign ${ag.playerName} permanently from ${ag.parentClubName}?",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Your Transfer Budget: £${"%,d".format(userClub.transferBudget)}",
                        color = if (userClub.transferBudget >= ag.purchaseOptionPrice) PositiveGreen else NegativeRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val agId = ag.id
                        confirmBuyAgreement = null
                        onExecutePurchaseClause(agId)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PositiveGreen),
                    enabled = userClub.transferBudget >= ag.purchaseOptionPrice && userClub.balance >= ag.purchaseOptionPrice
                ) {
                    Text("Complete Purchase", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { confirmBuyAgreement = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            containerColor = PitchDarkSurface
        )
    }
}

@Composable
fun LoanCard(
    agreement: LoanAgreement,
    isUserBorrower: Boolean,
    isUserParent: Boolean,
    onOpenReport: () -> Unit,
    onRecall: () -> Unit,
    onExtend: () -> Unit,
    onBuy: () -> Unit,
    onViewProfile: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("loan_card_${agreement.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: Player Name, Position, Role Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val posColor = when (agreement.playerPosition.category) {
                        PositionCategory.GOALKEEPER -> PositionGK
                        PositionCategory.DEFENDER -> PositionDEF
                        PositionCategory.MIDFIELDER -> PositionMID
                        PositionCategory.FORWARD -> PositionFWD
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(posColor.copy(alpha = 0.2f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(agreement.playerPosition.name, color = posColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = agreement.playerName,
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { onViewProfile() }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "(${agreement.playerAge}y)",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }

                // Loan Direction Tag
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (isUserBorrower) PositiveGreen.copy(alpha = 0.2f)
                            else if (isUserParent) WarningAmber.copy(alpha = 0.2f)
                            else PitchDarkSurfaceVariant
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (isUserBorrower) "LOANED IN" else if (isUserParent) "LOANED OUT" else "AI LOAN",
                        color = if (isUserBorrower) PositiveGreen else if (isUserParent) WarningAmber else TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Clubs and Return Date
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(text = "Parent Club", color = TextSecondary, fontSize = 10.sp)
                    Text(text = agreement.parentClubName, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(16.dp))
                    Text(text = agreement.durationType.label, color = EmeraldAccent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = "Borrowing Club", color = TextSecondary, fontSize = 10.sp)
                    Text(text = agreement.borrowingClubName, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Financial Split & Terms Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(PitchDarkSurfaceVariant)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Wage Split", color = TextSecondary, fontSize = 10.sp)
                    Text(
                        "${agreement.wageContributionPercent}% Borrower / ${agreement.parentClubWagePercent}% Parent",
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (agreement.upfrontFee > 0L) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Loan Fee", color = TextSecondary, fontSize = 10.sp)
                        Text("£${"%,d".format(agreement.upfrontFee)}", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Return Date", color = TextSecondary, fontSize = 10.sp)
                    Text(agreement.endDate, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Future Purchase Clause Banner (if configured)
            if (agreement.purchaseOptionType != PurchaseOptionType.NONE) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (agreement.hasMandatoryBuy) NegativeRed.copy(alpha = 0.15f)
                            else EmeraldAccent.copy(alpha = 0.15f)
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = agreement.purchaseOptionType.label,
                        color = if (agreement.hasMandatoryBuy) NegativeRed else EmeraldAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Price: £${"%,d".format(agreement.purchaseOptionPrice)}",
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Performance & Development Snapshot
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("${agreement.appearancesOnLoan} Apps", color = TextSecondary, fontSize = 11.sp)
                    Text("${agreement.goalsOnLoan} Goals", color = TextSecondary, fontSize = 11.sp)
                    Text("${agreement.assistsOnLoan} Ast", color = TextSecondary, fontSize = 11.sp)
                    Text("Rating: ${"%.2f".format(agreement.averageRatingOnLoan)}", color = EmeraldAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                if (agreement.caGrowth > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = PositiveGreen, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("+${agreement.caGrowth} CA", color = PositiveGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Action Buttons Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // View Loan Report Button
                OutlinedButton(
                    onClick = onOpenReport,
                    modifier = Modifier.weight(1f).testTag("btn_loan_report_${agreement.id}")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Assignment, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Report", fontSize = 11.sp)
                }

                // If user is parent club and recall permitted
                if (isUserParent && agreement.canRecallEarly) {
                    Button(
                        onClick = onRecall,
                        colors = ButtonDefaults.buttonColors(containerColor = WarningAmber),
                        modifier = Modifier.weight(1f).testTag("btn_loan_recall_${agreement.id}")
                    ) {
                        Text("Recall", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // If extension permitted
                if ((isUserBorrower || isUserParent) && agreement.canBeExtended) {
                    OutlinedButton(
                        onClick = onExtend,
                        modifier = Modifier.weight(1f).testTag("btn_loan_extend_${agreement.id}")
                    ) {
                        Text("Extend", fontSize = 11.sp)
                    }
                }

                // If user is borrower and has option to buy
                if (isUserBorrower && agreement.hasBuyClause && !agreement.hasMandatoryBuy) {
                    Button(
                        onClick = onBuy,
                        colors = ButtonDefaults.buttonColors(containerColor = PositiveGreen),
                        modifier = Modifier.weight(1f).testTag("btn_loan_buy_${agreement.id}")
                    ) {
                        Text("Buy (£${"%,d".format(agreement.purchaseOptionPrice / 1_000_000L)}M)", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AvailableLoanPlayerRow(
    player: Player,
    club: Club,
    onProposeLoan: () -> Unit,
    onViewProfile: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("loan_candidate_${player.id}"),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val posColor = when (player.position.category) {
                        PositionCategory.GOALKEEPER -> PositionGK
                        PositionCategory.DEFENDER -> PositionDEF
                        PositionCategory.MIDFIELDER -> PositionMID
                        PositionCategory.FORWARD -> PositionFWD
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(posColor.copy(alpha = 0.2f))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(player.position.name, color = posColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = player.name,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { onViewProfile() }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("(${player.age}y)", color = TextSecondary, fontSize = 11.sp)
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(club.name, color = TextSecondary, fontSize = 11.sp)
                    Text("•", color = TextSecondary, fontSize = 11.sp)
                    Text(player.caFullFormatted, color = EmeraldAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("•", color = TextSecondary, fontSize = 11.sp)
                    Text("£${"%,d".format(player.effectiveWeeklyWage)}/wk", color = TextSecondary, fontSize = 11.sp)
                }
            }

            Button(
                onClick = onProposeLoan,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("btn_propose_loan_${player.id}")
            ) {
                Text("Loan", color = Color(0xFF0E1114), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun LoanReportDialog(
    agreement: LoanAgreement,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(16.dp),
            color = PitchDarkSurface
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Loan Performance Report", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(agreement.playerName, color = EmeraldAccent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("${agreement.parentClubName} ➔ ${agreement.borrowingClubName}", color = TextSecondary, fontSize = 12.sp)

                Spacer(modifier = Modifier.height(14.dp))

                // Stats Grid
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(PitchDarkSurfaceVariant)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Appearances", color = TextSecondary, fontSize = 10.sp)
                        Text("${agreement.appearancesOnLoan} (${agreement.startsOnLoan} starts)", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Minutes", color = TextSecondary, fontSize = 10.sp)
                        Text("${agreement.minutesOnLoan}", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Average Rating", color = TextSecondary, fontSize = 10.sp)
                        Text("${"%.2f".format(agreement.averageRatingOnLoan)}", color = EmeraldAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Goals, Assists, Clean Sheets
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(PitchDarkSurfaceVariant)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Goals", color = TextSecondary, fontSize = 10.sp)
                        Text("${agreement.goalsOnLoan}", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Assists", color = TextSecondary, fontSize = 10.sp)
                        Text("${agreement.assistsOnLoan}", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Clean Sheets", color = TextSecondary, fontSize = 10.sp)
                        Text("${agreement.cleanSheetsOnLoan}", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("CA Growth", color = TextSecondary, fontSize = 10.sp)
                        Text("+${agreement.caGrowth} (${agreement.initialCa} ➔ ${agreement.currentCa})", color = PositiveGreen, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text("Development Log & Notes", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))

                if (agreement.developmentNotes.isEmpty()) {
                    Text("No development milestones logged yet.", color = TextSecondary, fontSize = 12.sp)
                } else {
                    agreement.developmentNotes.forEach { note ->
                        Row(modifier = Modifier.padding(vertical = 3.dp)) {
                            Text("• ", color = EmeraldAccent, fontSize = 12.sp)
                            Text(note, color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Close Report", color = Color(0xFF0E1114), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun LoanNegotiationDialog(
    player: Player,
    parentClub: Club,
    userClub: Club,
    onDismiss: () -> Unit,
    onSubmitAgreement: (LoanOfferTerms) -> Unit
) {
    var durationType by remember { mutableStateOf(LoanDurationType.FULL_SEASON) }
    var wageContributionPercent by remember { mutableIntStateOf(100) }
    var upfrontFee by remember { mutableLongStateOf(0L) }
    var purchaseOptionType by remember { mutableStateOf(PurchaseOptionType.NONE) }
    var purchaseOptionPrice by remember { mutableLongStateOf((player.overall * player.overall * 1500L).coerceAtLeast(1_000_000L)) }
    var canRecallEarly by remember { mutableStateOf(true) }
    var canBeExtended by remember { mutableStateOf(true) }

    val weeklyWageShare = (player.effectiveWeeklyWage * wageContributionPercent) / 100
    val canAffordFee = upfrontFee <= userClub.transferBudget && upfrontFee <= userClub.balance
    val canAffordWage = (userClub.weeklyWageSpend + weeklyWageShare) <= userClub.weeklyWageBudget

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(16.dp),
            color = PitchDarkSurface
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Propose Loan Agreement", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "${player.name} (${player.position.name}, ${player.age}y)",
                    color = EmeraldAccent,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Parent Club: ${parentClub.name} | Total Wage: £${"%,d".format(player.effectiveWeeklyWage)}/wk",
                    color = TextSecondary,
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                // 1. Duration Selection
                Text("LOAN DURATION", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LoanDurationType.entries.forEach { dt ->
                        val isSel = durationType == dt
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isSel) EmeraldAccent.copy(alpha = 0.25f) else PitchDarkSurfaceVariant)
                                .border(1.dp, if (isSel) EmeraldAccent else PitchDarkCardBorder, RoundedCornerShape(6.dp))
                                .clickable { durationType = dt }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when (dt) {
                                    LoanDurationType.SHORT_TERM_3_MONTHS -> "3 Mo"
                                    LoanDurationType.SHORT_TERM_6_MONTHS -> "6 Mo"
                                    LoanDurationType.FULL_SEASON -> "1 Season"
                                    LoanDurationType.MULTI_SEASON_2_YEARS -> "2 Seasons"
                                },
                                color = if (isSel) EmeraldAccent else TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 2. Wage Contribution Selection
                Text("WAGE CONTRIBUTION PAID BY YOU: $wageContributionPercent% (£${"%,d".format(weeklyWageShare)}/wk)", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0, 25, 50, 75, 100).forEach { pct ->
                        val isSel = wageContributionPercent == pct
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isSel) EmeraldAccent.copy(alpha = 0.25f) else PitchDarkSurfaceVariant)
                                .border(1.dp, if (isSel) EmeraldAccent else PitchDarkCardBorder, RoundedCornerShape(6.dp))
                                .clickable { wageContributionPercent = pct }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("$pct%", color = if (isSel) EmeraldAccent else TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 3. Optional Upfront Loan Fee
                Text("UPFRONT LOAN FEE: £${"%,d".format(upfrontFee)}", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0L, 250_000L, 500_000L, 1_000_000L, 2_000_000L).forEach { fee ->
                        val isSel = upfrontFee == fee
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isSel) EmeraldAccent.copy(alpha = 0.25f) else PitchDarkSurfaceVariant)
                                .border(1.dp, if (isSel) EmeraldAccent else PitchDarkCardBorder, RoundedCornerShape(6.dp))
                                .clickable { upfrontFee = fee }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (fee == 0L) "Free" else "£${fee / 1_000L}k",
                                color = if (isSel) EmeraldAccent else TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 4. Future Purchase Clauses
                Text("FUTURE PURCHASE CLAUSE", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PurchaseOptionType.entries.forEach { pot ->
                        val isSel = purchaseOptionType == pot
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isSel) EmeraldAccent.copy(alpha = 0.25f) else PitchDarkSurfaceVariant)
                                .border(1.dp, if (isSel) EmeraldAccent else PitchDarkCardBorder, RoundedCornerShape(6.dp))
                                .clickable { purchaseOptionType = pot }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                when (pot) {
                                    PurchaseOptionType.NONE -> "None"
                                    PurchaseOptionType.OPTIONAL_PURCHASE -> "Option to Buy"
                                    PurchaseOptionType.MANDATORY_PURCHASE -> "Mandatory"
                                },
                                color = if (isSel) EmeraldAccent else TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (purchaseOptionType != PurchaseOptionType.NONE) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("AGREED PURCHASE PRICE: £${"%,d".format(purchaseOptionPrice)}", color = EmeraldAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(1_000_000L, 2_500_000L, 5_000_000L, 10_000_000L, 20_000_000L).forEach { price ->
                            val isSel = purchaseOptionPrice == price
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSel) EmeraldAccent.copy(alpha = 0.25f) else PitchDarkSurfaceVariant)
                                    .border(1.dp, if (isSel) EmeraldAccent else PitchDarkCardBorder, RoundedCornerShape(6.dp))
                                    .clickable { purchaseOptionPrice = price }
                                    .padding(vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("£${price / 1_000_000L}M", color = if (isSel) EmeraldAccent else TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 5. Clause Toggles: Recall & Extension
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Allow Parent Club Early Recall", color = TextSecondary, fontSize = 12.sp)
                    FilterChip(
                        selected = canRecallEarly,
                        onClick = { canRecallEarly = !canRecallEarly },
                        label = { Text(if (canRecallEarly) "Yes" else "No", fontSize = 11.sp) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Allow Agreement Extension", color = TextSecondary, fontSize = 12.sp)
                    FilterChip(
                        selected = canBeExtended,
                        onClick = { canBeExtended = !canBeExtended },
                        label = { Text(if (canBeExtended) "Yes" else "No", fontSize = 11.sp) }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Budget Warnings
                if (!canAffordFee) {
                    Text("⚠️ Upfront fee exceeds available balance or transfer budget!", color = NegativeRed, fontSize = 11.sp)
                }
                if (!canAffordWage) {
                    Text("⚠️ Wage share exceeds your weekly wage budget!", color = NegativeRed, fontSize = 11.sp)
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = {
                        val terms = LoanOfferTerms(
                            durationType = durationType,
                            upfrontFee = upfrontFee,
                            wageContributionPercent = wageContributionPercent,
                            canRecallEarly = canRecallEarly,
                            canBeExtended = canBeExtended,
                            purchaseOptionType = purchaseOptionType,
                            purchaseOptionPrice = if (purchaseOptionType != PurchaseOptionType.NONE) purchaseOptionPrice else 0L
                        )
                        onSubmitAgreement(terms)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                    enabled = canAffordFee && canAffordWage,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_submit_loan_agreement")
                ) {
                    Text("Confirm & Sign Loan Agreement", color = Color(0xFF0E1114), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
