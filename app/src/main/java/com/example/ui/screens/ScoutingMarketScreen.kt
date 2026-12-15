package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Club
import com.example.data.model.Player
import com.example.data.model.Position
import com.example.data.model.PositionCategory
import com.example.domain.market.ContractStatusFilter
import com.example.domain.market.MarketPlayer
import com.example.domain.market.MarketSortField
import com.example.domain.market.PlayerMarketValueCalculator
import com.example.domain.market.PlayerSearchFilter
import com.example.domain.market.SortDirection
import com.example.domain.scouting.RegionalScoutInstantRevealResult
import com.example.domain.scouting.RegionalScoutingData
import com.example.domain.scouting.ScoutAssignment
import com.example.domain.scouting.ScoutingPackageTier
import com.example.domain.transfer.ClubOfferTerms
import com.example.domain.transfer.TransferType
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScoutingMarketScreen(
    marketPlayers: List<MarketPlayer>,
    totalResultsCount: Int,
    currentPage: Int,
    totalPages: Int,
    searchFilter: PlayerSearchFilter,
    sortField: MarketSortField,
    sortDirection: SortDirection,
    onSearchQueryChange: (String) -> Unit,
    onFilterChange: (PlayerSearchFilter) -> Unit,
    onResetFilter: () -> Unit,
    onSortChange: (MarketSortField, SortDirection) -> Unit,
    onPageChange: (Int) -> Unit,
    onToggleShortlist: (String) -> Unit,
    onPlayerClick: (MarketPlayer) -> Unit,
    onOpenTransferCentre: (() -> Unit)? = null,
    scoutMissions: List<ScoutAssignment> = emptyList(),
    onDeployScout: ((regionId: String, category: PositionCategory?, durationWeeks: Int) -> Unit)? = null,
    onRecallScout: ((String) -> Unit)? = null,
    onScoutRegionWithCurrency: ((regionId: String, tier: ScoutingPackageTier, category: PositionCategory?) -> RegionalScoutInstantRevealResult?)? = null,
    userBalance: Long = 0L,
    userClub: Club? = null,
    onSubmitBid: ((Player, String, String, ClubOfferTerms, TransferType) -> Unit)? = null,
    onInitiateBid: ((MarketPlayer) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showFilterDialog by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showScoutNetworkDialog by remember { mutableStateOf(false) }
    var revealedTalentsModalResult by remember { mutableStateOf<RegionalScoutInstantRevealResult?>(null) }
    var playerForBid by remember { mutableStateOf<MarketPlayer?>(null) }
    var bidSuccessSnackbar by remember { mutableStateOf<String?>(null) }
    val focusManager = LocalFocusManager.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Transfer Market & Scouting",
                            color = TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("transfer_market_title")
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showScoutNetworkDialog = true },
                        modifier = Modifier.testTag("btn_scouting_network")
                    ) {
                        Box {
                            Icon(
                                imageVector = Icons.Default.Public,
                                contentDescription = "Scout Missions",
                                tint = EmeraldAccent
                            )
                            val activeMissions = scoutMissions.count { !it.isCompleted }
                            if (activeMissions > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(PositiveGreen)
                                        .align(Alignment.TopEnd)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = { onOpenTransferCentre?.invoke() },
                        modifier = Modifier.testTag("btn_scouting_open_transfers")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = "Transfer Centre",
                            tint = EmeraldAccent
                        )
                    }

                    IconButton(
                        onClick = { showFilterDialog = true },
                        modifier = Modifier.testTag("btn_open_filters")
                    ) {
                        Box {
                            Icon(
                                imageVector = Icons.Default.FilterList,
                                contentDescription = "Filters",
                                tint = if (!searchFilter.isDefault) EmeraldAccent else TextPrimary
                            )
                            if (!searchFilter.isDefault) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldAccent)
                                        .align(Alignment.TopEnd)
                                )
                            }
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { showSortMenu = true },
                            modifier = Modifier.testTag("btn_open_sort")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Sort,
                                contentDescription = "Sort",
                                tint = TextPrimary
                            )
                        }

                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false },
                            modifier = Modifier.background(PitchDarkSurface)
                        ) {
                            MarketSortField.values().forEach { field ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = field.label,
                                            color = if (field == sortField) EmeraldAccent else TextPrimary,
                                            fontWeight = if (field == sortField) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        showSortMenu = false
                                        val newDir = if (field == sortField) {
                                            if (sortDirection == SortDirection.DESCENDING) SortDirection.ASCENDING else SortDirection.DESCENDING
                                        } else {
                                            SortDirection.DESCENDING
                                        }
                                        onSortChange(field, newDir)
                                    }
                                )
                            }
                        }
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
            // Search Input Row
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                OutlinedTextField(
                    value = searchFilter.query,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_market_search"),
                    placeholder = { Text("Search player, club, or nationality...", color = TextSecondary, fontSize = 13.sp) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchFilter.query.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = PitchDarkSurface,
                        unfocusedContainerColor = PitchDarkSurface,
                        focusedBorderColor = EmeraldAccent,
                        unfocusedBorderColor = PitchDarkCardBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            }

            // Club Transfer & Wage Budget Overview
            if (userClub != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp)
                        .testTag("transfer_market_budget_summary"),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "TRANSFER BUDGET",
                                color = TextSecondary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = PlayerMarketValueCalculator.formatCurrency(userClub.transferBudget),
                                color = EmeraldAccent,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "WAGE BUDGET",
                                color = TextSecondary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = "${PlayerMarketValueCalculator.formatCurrency(userClub.weeklyWageBudget)}/w",
                                color = PositiveGreen,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = { onOpenTransferCentre?.invoke() },
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.6f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("btn_market_to_transfers")
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = null,
                                tint = EmeraldAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Deals",
                                color = EmeraldAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Regional Scouting Quick Banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(PitchDarkSurfaceVariant)
                    .clickable { showScoutNetworkDialog = true }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("banner_scouting_network"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Public,
                        contentDescription = null,
                        tint = EmeraldAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    val activeCount = scoutMissions.count { !it.isCompleted }
                    Text(
                        text = if (activeCount > 0) "Scout Network: $activeCount active mission${if (activeCount > 1) "s" else ""}" else "Global Scouting: Dispatch scouts to find talent",
                        color = if (activeCount > 0) PositiveGreen else TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = "Manage ➔",
                    color = EmeraldAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Quick Filter Chips Bar
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = searchFilter.isDefault,
                        onClick = onResetFilter,
                        label = { Text("All Players", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldAccent.copy(alpha = 0.2f),
                            selectedLabelColor = EmeraldAccent,
                            containerColor = PitchDarkSurface,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = searchFilter.isDefault,
                            borderColor = if (searchFilter.isDefault) EmeraldAccent else PitchDarkCardBorder
                        ),
                        modifier = Modifier.testTag("chip_filter_all")
                    )
                }

                item {
                    FilterChip(
                        selected = searchFilter.revealedTalentsOnly,
                        onClick = {
                            onFilterChange(searchFilter.copy(revealedTalentsOnly = !searchFilter.revealedTalentsOnly))
                        },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "✨ Revealed",
                                    fontSize = 11.sp,
                                    fontWeight = if (searchFilter.revealedTalentsOnly) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldAccent.copy(alpha = 0.25f),
                            selectedLabelColor = EmeraldAccent,
                            containerColor = PitchDarkSurface,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = searchFilter.revealedTalentsOnly,
                            borderColor = if (searchFilter.revealedTalentsOnly) EmeraldAccent else PitchDarkCardBorder
                        ),
                        modifier = Modifier.testTag("chip_filter_revealed_talents")
                    )
                }

                item {
                    FilterChip(
                        selected = searchFilter.shortlistedOnly,
                        onClick = {
                            onFilterChange(searchFilter.copy(shortlistedOnly = !searchFilter.shortlistedOnly))
                        },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = "Shortlist",
                                    tint = if (searchFilter.shortlistedOnly) WarningAmber else TextSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Shortlisted", fontSize = 11.sp)
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = WarningAmber.copy(alpha = 0.2f),
                            selectedLabelColor = WarningAmber,
                            containerColor = PitchDarkSurface,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = searchFilter.shortlistedOnly,
                            borderColor = if (searchFilter.shortlistedOnly) WarningAmber else PitchDarkCardBorder
                        ),
                        modifier = Modifier.testTag("chip_filter_shortlist")
                    )
                }

                item {
                    FilterChip(
                        selected = searchFilter.contractFilter == ContractStatusFilter.FREE_AGENTS_ONLY,
                        onClick = {
                            val newContract = if (searchFilter.contractFilter == ContractStatusFilter.FREE_AGENTS_ONLY)
                                ContractStatusFilter.ALL else ContractStatusFilter.FREE_AGENTS_ONLY
                            onFilterChange(searchFilter.copy(contractFilter = newContract))
                        },
                        label = { Text("Free Agents", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PositiveGreen.copy(alpha = 0.2f),
                            selectedLabelColor = PositiveGreen,
                            containerColor = PitchDarkSurface,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = searchFilter.contractFilter == ContractStatusFilter.FREE_AGENTS_ONLY,
                            borderColor = if (searchFilter.contractFilter == ContractStatusFilter.FREE_AGENTS_ONLY) PositiveGreen else PitchDarkCardBorder
                        ),
                        modifier = Modifier.testTag("chip_filter_free_agents")
                    )
                }

                item {
                    FilterChip(
                        selected = searchFilter.contractFilter == ContractStatusFilter.EXPIRING_THIS_SEASON,
                        onClick = {
                            val newContract = if (searchFilter.contractFilter == ContractStatusFilter.EXPIRING_THIS_SEASON)
                                ContractStatusFilter.ALL else ContractStatusFilter.EXPIRING_THIS_SEASON
                            onFilterChange(searchFilter.copy(contractFilter = newContract))
                        },
                        label = { Text("Expiring (<=1yr)", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = WarningAmber.copy(alpha = 0.2f),
                            selectedLabelColor = WarningAmber,
                            containerColor = PitchDarkSurface,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = searchFilter.contractFilter == ContractStatusFilter.EXPIRING_THIS_SEASON,
                            borderColor = if (searchFilter.contractFilter == ContractStatusFilter.EXPIRING_THIS_SEASON) WarningAmber else PitchDarkCardBorder
                        ),
                        modifier = Modifier.testTag("chip_filter_expiring")
                    )
                }

                item {
                    FilterChip(
                        selected = searchFilter.goalkeepersOnly,
                        onClick = {
                            onFilterChange(searchFilter.copy(
                                goalkeepersOnly = !searchFilter.goalkeepersOnly,
                                positionCategory = if (!searchFilter.goalkeepersOnly) PositionCategory.GOALKEEPER else null
                            ))
                        },
                        label = { Text("Goalkeepers", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PositionGK.copy(alpha = 0.2f),
                            selectedLabelColor = PositionGK,
                            containerColor = PitchDarkSurface,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = searchFilter.goalkeepersOnly,
                            borderColor = if (searchFilter.goalkeepersOnly) PositionGK else PitchDarkCardBorder
                        ),
                        modifier = Modifier.testTag("chip_filter_gk")
                    )
                }

                item {
                    val isDefSelected = searchFilter.positionCategory == PositionCategory.DEFENDER
                    FilterChip(
                        selected = isDefSelected,
                        onClick = {
                            onFilterChange(searchFilter.copy(
                                positionCategory = if (isDefSelected) null else PositionCategory.DEFENDER,
                                goalkeepersOnly = false
                            ))
                        },
                        label = { Text("Defenders", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PositionDEF.copy(alpha = 0.2f),
                            selectedLabelColor = PositionDEF,
                            containerColor = PitchDarkSurface,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isDefSelected,
                            borderColor = if (isDefSelected) PositionDEF else PitchDarkCardBorder
                        ),
                        modifier = Modifier.testTag("chip_filter_def")
                    )
                }

                item {
                    val isMidSelected = searchFilter.positionCategory == PositionCategory.MIDFIELDER
                    FilterChip(
                        selected = isMidSelected,
                        onClick = {
                            onFilterChange(searchFilter.copy(
                                positionCategory = if (isMidSelected) null else PositionCategory.MIDFIELDER,
                                goalkeepersOnly = false
                            ))
                        },
                        label = { Text("Midfielders", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PositionMID.copy(alpha = 0.2f),
                            selectedLabelColor = PositionMID,
                            containerColor = PitchDarkSurface,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isMidSelected,
                            borderColor = if (isMidSelected) PositionMID else PitchDarkCardBorder
                        ),
                        modifier = Modifier.testTag("chip_filter_mid")
                    )
                }

                item {
                    val isFwdSelected = searchFilter.positionCategory == PositionCategory.FORWARD
                    FilterChip(
                        selected = isFwdSelected,
                        onClick = {
                            onFilterChange(searchFilter.copy(
                                positionCategory = if (isFwdSelected) null else PositionCategory.FORWARD,
                                goalkeepersOnly = false
                            ))
                        },
                        label = { Text("Forwards", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PositionFWD.copy(alpha = 0.2f),
                            selectedLabelColor = PositionFWD,
                            containerColor = PitchDarkSurface,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isFwdSelected,
                            borderColor = if (isFwdSelected) PositionFWD else PitchDarkCardBorder
                        ),
                        modifier = Modifier.testTag("chip_filter_fwd")
                    )
                }

                item {
                    FilterChip(
                        selected = searchFilter.maxAge <= 21,
                        onClick = {
                            val newAge = if (searchFilter.maxAge <= 21) 45 else 21
                            onFilterChange(searchFilter.copy(maxAge = newAge))
                        },
                        label = { Text("Youth (U21)", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldAccent.copy(alpha = 0.2f),
                            selectedLabelColor = EmeraldAccent,
                            containerColor = PitchDarkSurface,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = searchFilter.maxAge <= 21,
                            borderColor = if (searchFilter.maxAge <= 21) EmeraldAccent else PitchDarkCardBorder
                        )
                    )
                }
            }

            // Results Summary & Sort Status
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$totalResultsCount players found",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )

                Text(
                    text = "Sorted by: ${sortField.label} (${sortDirection.label})",
                    color = EmeraldAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Players List
            if (marketPlayers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "No players",
                            tint = TextSecondary,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No players match your search criteria",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Try adjusting filters, clearing position restrictions, or resetting.",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        OutlinedButton(
                            onClick = onResetFilter,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldAccent)
                        ) {
                            Text("Reset All Filters")
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("list_market_players"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(marketPlayers, key = { it.id }) { mp ->
                        MarketPlayerCard(
                            marketPlayer = mp,
                            onToggleShortlist = { onToggleShortlist(mp.id) },
                            onClick = { onPlayerClick(mp) },
                            onInitiateBid = {
                                if (onInitiateBid != null) {
                                    onInitiateBid(mp)
                                } else {
                                    playerForBid = mp
                                }
                            }
                        )
                    }

                    // Pagination Control at end of list
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
                            border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { onPageChange(currentPage - 1) },
                                    enabled = currentPage > 0,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PitchDarkSurfaceVariant,
                                        contentColor = TextPrimary,
                                        disabledContainerColor = PitchDarkSurfaceVariant.copy(alpha = 0.5f)
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("btn_market_page_prev")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Previous Page",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Prev", fontSize = 12.sp)
                                }

                                Text(
                                    text = "Page ${currentPage + 1} of $totalPages",
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                Button(
                                    onClick = { onPageChange(currentPage + 1) },
                                    enabled = currentPage < totalPages - 1,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PitchDarkSurfaceVariant,
                                        contentColor = TextPrimary,
                                        disabledContainerColor = PitchDarkSurfaceVariant.copy(alpha = 0.5f)
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("btn_market_page_next")
                                ) {
                                    Text("Next", fontSize = 12.sp)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "Next Page",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilterDialog) {
        DetailedFilterDialog(
            currentFilter = searchFilter,
            onApply = { newFilter ->
                onFilterChange(newFilter)
                showFilterDialog = false
            },
            onDismiss = { showFilterDialog = false },
            onReset = {
                onResetFilter()
                showFilterDialog = false
            }
        )
    }

    if (showScoutNetworkDialog) {
        ScoutNetworkDialog(
            missions = scoutMissions,
            userBalance = userBalance,
            onDismiss = { showScoutNetworkDialog = false },
            onDeploy = { regionId, cat, weeks ->
                onDeployScout?.invoke(regionId, cat, weeks)
                showScoutNetworkDialog = false
            },
            onRecall = { mId ->
                onRecallScout?.invoke(mId)
            },
            onScoutWithCurrency = { regionId, tier, cat ->
                val result = onScoutRegionWithCurrency?.invoke(regionId, tier, cat)
                if (result != null) {
                    showScoutNetworkDialog = false
                    revealedTalentsModalResult = result
                }
            }
        )
    }

    revealedTalentsModalResult?.let { revealResult ->
        RevealedTalentCelebrationDialog(
            result = revealResult,
            onDismiss = { revealedTalentsModalResult = null },
            onFilterRevealedOnly = {
                onFilterChange(searchFilter.copy(revealedTalentsOnly = true))
                revealedTalentsModalResult = null
            }
        )
    }

    // Direct Transfer Bid Dialog from Transfer Market Screen
    val targetBid = playerForBid
    if (targetBid != null && userClub != null) {
        TransferBidDialog(
            player = targetBid.originalPlayer,
            fromClubName = targetBid.clubName,
            userClub = userClub,
            initialType = if (targetBid.isFreeAgent) TransferType.FREE_AGENT else TransferType.PERMANENT,
            onDismiss = { playerForBid = null },
            onSubmitBid = { offer, type ->
                onSubmitBid?.invoke(
                    targetBid.originalPlayer,
                    targetBid.clubId,
                    targetBid.clubName,
                    offer,
                    type
                )
                bidSuccessSnackbar = "Transfer bid submitted for ${targetBid.name} (${targetBid.clubName})!"
                playerForBid = null
            }
        )
    }

    if (bidSuccessSnackbar != null) {
        AlertDialog(
            onDismissRequest = { bidSuccessSnackbar = null },
            title = {
                Text(
                    text = "Bid Submitted",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = bidSuccessSnackbar ?: "",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        bidSuccessSnackbar = null
                        onOpenTransferCentre?.invoke()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldAccent,
                        contentColor = PitchDarkBg
                    ),
                    modifier = Modifier.testTag("btn_alert_go_to_transfers")
                ) {
                    Text("View in Transfer Centre", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { bidSuccessSnackbar = null }) {
                    Text("Continue Scouting", color = TextSecondary)
                }
            },
            containerColor = PitchDarkSurface
        )
    }
}

@Composable
private fun MarketPlayerCard(
    marketPlayer: MarketPlayer,
    onToggleShortlist: () -> Unit,
    onClick: () -> Unit,
    onInitiateBid: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val positionColor = when (marketPlayer.position.category) {
        PositionCategory.GOALKEEPER -> PositionGK
        PositionCategory.DEFENDER -> PositionDEF
        PositionCategory.MIDFIELDER -> PositionMID
        PositionCategory.FORWARD -> PositionFWD
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("card_market_player_${marketPlayer.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = PitchDarkSurface),
        border = androidx.compose.foundation.BorderStroke(
            if (marketPlayer.isRevealedTalent) 1.5.dp else 1.dp,
            if (marketPlayer.isRevealedTalent) EmeraldAccent.copy(alpha = 0.85f)
            else if (marketPlayer.isShortlisted) WarningAmber.copy(alpha = 0.6f)
            else PitchDarkCardBorder
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Position Badge
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(positionColor.copy(alpha = 0.18f))
                        .border(1.5.dp, positionColor, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = marketPlayer.position.shortName,
                        color = positionColor,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Name, Age, Club, Division
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = marketPlayer.name,
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "(${marketPlayer.age})",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                        if (marketPlayer.isRevealedTalent) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(EmeraldAccent.copy(alpha = 0.2f))
                                    .border(0.8.dp, EmeraldAccent, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                                    .testTag("badge_revealed_talent_${marketPlayer.id}")
                            ) {
                                Text(
                                    text = "✨ REVEALED",
                                    color = EmeraldAccent,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }

                    Text(
                        text = "${marketPlayer.nationality} • ${marketPlayer.clubName}",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = marketPlayer.divisionName,
                        color = TextSecondary.copy(alpha = 0.7f),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Shortlist Star Button
                IconButton(
                    onClick = onToggleShortlist,
                    modifier = Modifier.testTag("btn_shortlist_${marketPlayer.id}")
                ) {
                    Icon(
                        imageVector = if (marketPlayer.isShortlisted) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = if (marketPlayer.isShortlisted) "Remove from Shortlist" else "Add to Shortlist",
                        tint = if (marketPlayer.isShortlisted) WarningAmber else TextSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Stat & Valuation Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(PitchDarkSurfaceVariant)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // CA Display
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "CA: ", color = TextSecondary, fontSize = 11.sp)
                    Text(
                        text = marketPlayer.scoutVisibleCa,
                        color = EmeraldAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Potential Display
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "PA: ", color = TextSecondary, fontSize = 11.sp)
                    Text(
                        text = marketPlayer.scoutVisiblePotential,
                        color = if (marketPlayer.isScouted) PositiveGreen else WarningAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Estimated Value
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = marketPlayer.estimatedValueFormatted,
                        color = if (marketPlayer.isFreeAgent) PositiveGreen else TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (marketPlayer.isFreeAgent) "Free Agent" else "Exp: ${marketPlayer.contractExpiryYear}",
                        color = if (marketPlayer.isFreeAgent) PositiveGreen else TextSecondary,
                        fontSize = 9.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Action & Bid Initiation Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "MARKET VALUE",
                        color = TextSecondary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = marketPlayer.estimatedValueFormatted,
                        color = if (marketPlayer.isFreeAgent) PositiveGreen else EmeraldAccent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onClick,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                        border = androidx.compose.foundation.BorderStroke(1.dp, PitchDarkCardBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("btn_view_profile_${marketPlayer.id}")
                    ) {
                        Text(text = "View", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = { onInitiateBid?.invoke() },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldAccent,
                            contentColor = PitchDarkBg
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("btn_bid_${marketPlayer.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AttachMoney,
                            contentDescription = "Bid",
                            modifier = Modifier.size(15.dp),
                            tint = PitchDarkBg
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = if (marketPlayer.isFreeAgent) "Sign Player" else "Make Bid",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailedFilterDialog(
    currentFilter: PlayerSearchFilter,
    onApply: (PlayerSearchFilter) -> Unit,
    onDismiss: () -> Unit,
    onReset: () -> Unit
) {
    var minCa by remember { mutableStateOf(currentFilter.minCa.toFloat()) }
    var minPa by remember { mutableStateOf(currentFilter.minPa.toFloat()) }
    var selectedCategory by remember { mutableStateOf(currentFilter.positionCategory) }
    var selectedPosition by remember { mutableStateOf(currentFilter.specificPosition) }
    var contractFilter by remember { mutableStateOf(currentFilter.contractFilter) }
    var goalkeepersOnly by remember { mutableStateOf(currentFilter.goalkeepersOnly) }
    var minGkDefending by remember { mutableStateOf(currentFilter.minGkDefending.toFloat()) }
    var minGkStamina by remember { mutableStateOf(currentFilter.minGkStamina.toFloat()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Filter Transfer Market", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                // Position Category Filter
                Text("Position Category", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null && !goalkeepersOnly,
                            onClick = {
                                selectedCategory = null
                                selectedPosition = null
                                goalkeepersOnly = false
                            },
                            label = { Text("All", fontSize = 10.sp) }
                        )
                    }
                    items(PositionCategory.values()) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = {
                                selectedCategory = if (selectedCategory == cat) null else cat
                                selectedPosition = null
                                if (selectedCategory == PositionCategory.GOALKEEPER) goalkeepersOnly = true
                            },
                            label = { Text(cat.name.take(3), fontSize = 10.sp) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Contract Status
                Text("Contract Status", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ContractStatusFilter.values()) { cs ->
                        FilterChip(
                            selected = contractFilter == cs,
                            onClick = { contractFilter = cs },
                            label = { Text(cs.label, fontSize = 10.sp) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Min CA Slider
                Text("Minimum Current Ability: ${minCa.toInt()}", color = TextSecondary, fontSize = 11.sp)
                Slider(
                    value = minCa,
                    onValueChange = { minCa = it },
                    valueRange = 0f..95f,
                    steps = 18,
                    colors = SliderDefaults.colors(thumbColor = EmeraldAccent, activeTrackColor = EmeraldAccent)
                )

                // Min Potential Slider
                Text("Minimum Potential Ability: ${minPa.toInt()}", color = TextSecondary, fontSize = 11.sp)
                Slider(
                    value = minPa,
                    onValueChange = { minPa = it },
                    valueRange = 0f..95f,
                    steps = 18,
                    colors = SliderDefaults.colors(thumbColor = PositiveGreen, activeTrackColor = PositiveGreen)
                )

                // Goalkeeper Specialist Filter Section
                if (goalkeepersOnly || selectedCategory == PositionCategory.GOALKEEPER) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Goalkeeper Attributes", color = PositionGK, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Min Reflexes / Defending: ${minGkDefending.toInt()}", color = TextSecondary, fontSize = 10.sp)
                    Slider(
                        value = minGkDefending,
                        onValueChange = { minGkDefending = it },
                        valueRange = 0f..90f,
                        steps = 17,
                        colors = SliderDefaults.colors(thumbColor = PositionGK, activeTrackColor = PositionGK)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onApply(
                        currentFilter.copy(
                            minCa = minCa.toInt(),
                            minPa = minPa.toInt(),
                            positionCategory = selectedCategory,
                            specificPosition = selectedPosition,
                            contractFilter = contractFilter,
                            goalkeepersOnly = goalkeepersOnly || (selectedCategory == PositionCategory.GOALKEEPER),
                            minGkDefending = minGkDefending.toInt(),
                            minGkStamina = minGkStamina.toInt()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = Color.Black)
            ) {
                Text("Apply Filters", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onReset) {
                    Text("Reset", color = TextSecondary)
                }
                Spacer(modifier = Modifier.width(4.dp))
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        },
        containerColor = PitchDarkSurface
    )
}

@Composable
fun ScoutNetworkDialog(
    missions: List<ScoutAssignment>,
    userBalance: Long,
    onDismiss: () -> Unit,
    onDeploy: (regionId: String, category: PositionCategory?, durationWeeks: Int) -> Unit,
    onRecall: (String) -> Unit,
    onScoutWithCurrency: ((regionId: String, tier: ScoutingPackageTier, category: PositionCategory?) -> Unit)? = null
) {
    val regions = RegionalScoutingData.allRegions
    var selectedRegionId by remember { mutableStateOf(regions.first().id) }
    var selectedCategory by remember { mutableStateOf<PositionCategory?>(null) }
    var selectedDurationWeeks by remember { mutableIntStateOf(4) }
    var selectedTier by remember { mutableStateOf(ScoutingPackageTier.WONDERKID_EXPEDITION) }
    var activeTab by remember { mutableIntStateOf(1) } // Default to instant scouting to discover talent

    val selectedRegion = regions.firstOrNull { it.id == selectedRegionId } ?: regions.first()
    val weeklyCost = selectedRegion.weeklyCost * selectedDurationWeeks
    val instantCost = (selectedRegion.instantCost * selectedTier.costMultiplier).toLong()
    val canAffordWeekly = userBalance >= weeklyCost
    val canAffordInstant = userBalance >= instantCost
    val activeCount = missions.count { !it.isCompleted }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Global Scouting Network",
                    color = TextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                // 3-Tab switcher: Missions vs Instant Scout vs Weekly Deploy
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(PitchDarkSurfaceVariant)
                        .padding(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1.1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (activeTab == 1) EmeraldAccent else Color.Transparent)
                            .clickable { activeTab = 1 }
                            .padding(vertical = 6.dp)
                            .testTag("tab_scout_instant"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "✨ Instant Scout",
                            color = if (activeTab == 1) PitchDarkBg else TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(0.9f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (activeTab == 0) EmeraldAccent else Color.Transparent)
                            .clickable { activeTab = 0 }
                            .padding(vertical = 6.dp)
                            .testTag("tab_scout_active"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Missions (${missions.size})",
                            color = if (activeTab == 0) PitchDarkBg else TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(0.9f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (activeTab == 2) EmeraldAccent else Color.Transparent)
                            .clickable { activeTab = 2 }
                            .padding(vertical = 6.dp)
                            .testTag("tab_scout_deploy"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Weekly Deploy",
                            color = if (activeTab == 2) PitchDarkBg else TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (activeTab == 0) {
                    // Active Missions Tab
                    if (missions.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No active missions.\nDeploy scouts to worldwide regions to discover hidden wonderkids and talent.",
                                color = TextSecondary,
                                fontSize = 12.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                lineHeight = 16.sp
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(270.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(missions, key = { it.id }) { m ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurfaceVariant),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = m.regionName,
                                                color = TextPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = if (m.isCompleted) "COMPLETED" else "IN PROGRESS",
                                                color = if (m.isCompleted) PositiveGreen else WarningAmber,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(2.dp))

                                        Text(
                                            text = "Scout: ${m.scoutName} • Target: ${m.focusCategory?.name ?: "All Positions"}",
                                            color = TextSecondary,
                                            fontSize = 11.sp
                                        )

                                        Spacer(modifier = Modifier.height(4.dp))

                                        Text(
                                            text = "Discovered: ${m.discoveredPlayerIds.size} players scouted",
                                            color = EmeraldAccent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )

                                        if (m.summaryReport.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = m.summaryReport,
                                                color = TextSecondary,
                                                fontSize = 10.sp,
                                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                                            )
                                        }

                                        if (!m.isCompleted) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.End
                                            ) {
                                                TextButton(
                                                    onClick = { onRecall(m.id) },
                                                    colors = ButtonDefaults.textButtonColors(contentColor = NegativeRed),
                                                    modifier = Modifier.testTag("btn_recall_${m.id}")
                                                ) {
                                                    Text("Recall Scout", fontSize = 11.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (activeTab == 1) {
                    // Instant Scouting with Virtual Currency Tab
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Text(text = "1. Choose Scouting Region", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                for (reg in regions) {
                                    val isSel = reg.id == selectedRegionId
                                    val baseCost = (reg.instantCost * selectedTier.costMultiplier).toLong()
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedRegionId = reg.id }
                                            .testTag("region_instant_${reg.id}"),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isSel) EmeraldAccent.copy(alpha = 0.15f) else PitchDarkSurfaceVariant
                                        ),
                                        border = if (isSel) androidx.compose.foundation.BorderStroke(1.dp, EmeraldAccent) else null,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(text = "${reg.name} (${reg.continent})", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                Text(text = reg.specialBonus, color = EmeraldAccent, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                            Text(
                                                text = "£${"%,d".format(baseCost)}",
                                                color = if (isSel) EmeraldAccent else TextPrimary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Text(text = "2. Select Scouting Package Tier", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                ScoutingPackageTier.values().forEach { tier ->
                                    val isSel = selectedTier == tier
                                    val cost = (selectedRegion.instantCost * tier.costMultiplier).toLong()
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedTier = tier }
                                            .testTag("tier_select_${tier.name}"),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isSel) EmeraldAccent.copy(alpha = 0.18f) else PitchDarkSurfaceVariant
                                        ),
                                        border = if (isSel) androidx.compose.foundation.BorderStroke(1.2.dp, EmeraldAccent) else null,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(text = tier.title, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(4.dp))
                                                            .background(if (tier == ScoutingPackageTier.ELITE_MASTERCLASS) WarningAmber.copy(alpha = 0.2f) else EmeraldAccent.copy(alpha = 0.2f))
                                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                                    ) {
                                                        Text(
                                                            text = "${tier.guaranteedCountMin}-${tier.guaranteedCountMax} Talents",
                                                            color = if (tier == ScoutingPackageTier.ELITE_MASTERCLASS) WarningAmber else EmeraldAccent,
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                                Text(text = tier.description, color = TextSecondary, fontSize = 10.sp, lineHeight = 13.sp)
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "£${"%,d".format(cost)}",
                                                color = if (isSel) EmeraldAccent else TextPrimary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Text(text = "3. Positional Focus", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(
                                    null to "Any",
                                    PositionCategory.GOALKEEPER to "GK",
                                    PositionCategory.DEFENDER to "DEF",
                                    PositionCategory.MIDFIELDER to "MID",
                                    PositionCategory.FORWARD to "FWD"
                                ).forEach { (cat, label) ->
                                    val isSel = selectedCategory == cat
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (isSel) EmeraldAccent else PitchDarkSurfaceVariant)
                                            .clickable { selectedCategory = cat }
                                            .padding(vertical = 6.dp)
                                            .testTag("instant_focus_${label.lowercase()}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (isSel) PitchDarkBg else TextPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = PitchDarkSurfaceVariant),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(text = "Total Investment Fee", color = TextSecondary, fontSize = 10.sp)
                                        Text(
                                            text = "£${"%,d".format(instantCost)}",
                                            color = if (canAffordInstant) PositiveGreen else NegativeRed,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(text = "Club Funds Balance", color = TextSecondary, fontSize = 10.sp)
                                        Text(
                                            text = "£${"%,d".format(userBalance)}",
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
                    // Weekly Deploy Tab
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(270.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Text(text = "Select Region", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                for (reg in regions) {
                                    val isSel = reg.id == selectedRegionId
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedRegionId = reg.id }
                                            .testTag("region_select_${reg.id}"),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isSel) EmeraldAccent.copy(alpha = 0.15f) else PitchDarkSurfaceVariant
                                        ),
                                        border = if (isSel) androidx.compose.foundation.BorderStroke(1.dp, EmeraldAccent) else null,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(text = reg.name, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                Text(text = reg.description, color = TextSecondary, fontSize = 10.sp)
                                            }
                                            Text(
                                                text = "£${reg.weeklyCost / 1000}k/wk",
                                                color = if (isSel) EmeraldAccent else TextPrimary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Text(text = "Positional Focus", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(
                                    null to "Any",
                                    PositionCategory.GOALKEEPER to "GK",
                                    PositionCategory.DEFENDER to "DEF",
                                    PositionCategory.MIDFIELDER to "MID",
                                    PositionCategory.FORWARD to "FWD"
                                ).forEach { (cat, label) ->
                                    val isSel = selectedCategory == cat
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (isSel) EmeraldAccent else PitchDarkSurfaceVariant)
                                            .clickable { selectedCategory = cat }
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (isSel) PitchDarkBg else TextPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Text(text = "Mission Duration", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(2, 4, 8).forEach { weeks ->
                                    val isSel = selectedDurationWeeks == weeks
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (isSel) EmeraldAccent else PitchDarkSurfaceVariant)
                                            .clickable { selectedDurationWeeks = weeks }
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$weeks Weeks",
                                            color = if (isSel) PitchDarkBg else TextPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = PitchDarkSurfaceVariant),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(text = "Total Mission Cost", color = TextSecondary, fontSize = 10.sp)
                                        Text(
                                            text = "£${"%,d".format(weeklyCost)}",
                                            color = if (canAffordWeekly) PositiveGreen else NegativeRed,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(text = "Club Balance", color = TextSecondary, fontSize = 10.sp)
                                        Text(
                                            text = "£${"%,d".format(userBalance)}",
                                            color = TextPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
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
            if (activeTab == 1) {
                Button(
                    onClick = {
                        onScoutWithCurrency?.invoke(selectedRegionId, selectedTier, selectedCategory)
                    },
                    enabled = canAffordInstant,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = Color.Black),
                    modifier = Modifier.testTag("btn_instant_scout_reveal")
                ) {
                    Text("✨ Spend £${"%,d".format(instantCost)} & Reveal", fontWeight = FontWeight.Bold)
                }
            } else if (activeTab == 2) {
                Button(
                    onClick = {
                        onDeploy(selectedRegionId, selectedCategory, selectedDurationWeeks)
                    },
                    enabled = canAffordWeekly && activeCount < 4,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = Color.Black),
                    modifier = Modifier.testTag("btn_confirm_deploy_scout")
                ) {
                    Text("Deploy Scout", fontWeight = FontWeight.Bold)
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("Close", color = EmeraldAccent)
                }
            }
        },
        dismissButton = {
            if (activeTab != 0) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        },
        containerColor = PitchDarkSurface
    )
}

@Composable
fun RevealedTalentCelebrationDialog(
    result: RegionalScoutInstantRevealResult,
    onDismiss: () -> Unit,
    onFilterRevealedOnly: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "✨ Hidden Talents Revealed!",
                        color = EmeraldAccent,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Text(
                    text = "${result.region.name} • ${result.tier.title}",
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Cost & Fog-of-War breakdown banner
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = PitchDarkSurfaceVariant),
                    border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "Currency Spent", color = TextSecondary, fontSize = 10.sp)
                            Text(text = "Fog-of-War Status", color = TextSecondary, fontSize = 10.sp)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "£${"%,d".format(result.currencySpent)}",
                                color = NegativeRed,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "LIFTED • 100% UNLOCKED",
                                color = PositiveGreen,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = result.headlineSummary,
                            color = TextPrimary,
                            fontSize = 11.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "DISCOVERED PROSPECTS (${result.discoveredPlayers.size})",
                    color = TextSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(result.discoveredPlayers, key = { it.id }) { p ->
                        val posColor = when (p.position.category) {
                            PositionCategory.GOALKEEPER -> PositionGK
                            PositionCategory.DEFENDER -> PositionDEF
                            PositionCategory.MIDFIELDER -> PositionMID
                            PositionCategory.FORWARD -> PositionFWD
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = PitchDarkSurfaceVariant),
                            border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Position Badge
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(posColor.copy(alpha = 0.2f))
                                            .border(1.dp, posColor, RoundedCornerShape(8.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = p.position.shortName,
                                            color = posColor,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 12.sp
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = p.name,
                                                color = TextPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "(${p.age})",
                                                color = TextSecondary,
                                                fontSize = 11.sp
                                            )
                                        }
                                        Text(
                                            text = "${p.nationality} • ${p.position.fullName}",
                                            color = TextSecondary,
                                            fontSize = 10.sp
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = p.caFullFormatted,
                                            color = EmeraldAccent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                        Text(
                                            text = "PA ${p.pa225}/225",
                                            color = WarningAmber,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                // Attributes Pill
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(PitchDarkSurface)
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = "PAC ${p.pace}", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    Text(text = "PAS ${p.passing}", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    Text(text = "SHT ${p.shooting}", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    Text(text = "DEF ${p.defending}", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    Text(text = "STM ${p.stamina}", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onFilterRevealedOnly,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = Color.Black),
                modifier = Modifier.testTag("btn_view_revealed_in_market")
            ) {
                Text("View in Market", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = TextSecondary)
            }
        },
        containerColor = PitchDarkSurface
    )
}

