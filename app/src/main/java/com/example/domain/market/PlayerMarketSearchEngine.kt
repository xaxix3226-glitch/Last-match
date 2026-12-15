package com.example.domain.market

import com.example.data.model.GameState
import com.example.data.model.Player
import com.example.data.model.Position
import com.example.data.model.PositionCategory
import com.example.world.model.WorldDatabase
import com.example.world.model.WorldPlayer

object PlayerMarketSearchEngine {

    /**
     * Resolves all unique players across all clubs, divisions, and background leagues
     * in the shared persistent WorldDatabase, avoiding duplicates by reusing stable player IDs.
     */
    fun buildMarketPlayerList(
        worldDatabase: WorldDatabase,
        gameState: GameState
    ): List<MarketPlayer> {
        val currentSeason = gameState.seasonYear
        val userClubId = gameState.userClubId
        val shortlistedSet = gameState.shortlistedPlayerIds.toSet()
        val scoutReports = gameState.scoutReports
        val revealedSet = gameState.revealedTalentPlayerIds.toSet()

        // Fast lookup for clubs and competitions
        val clubsMap = worldDatabase.clubs
        val compMap = worldDatabase.competitions
        val countryMap = worldDatabase.countries
        val natMap = worldDatabase.nationalities

        // Quick map of active game state squad players to prioritize latest player object
        val activePlayersMap = mutableMapOf<String, Player>()
        for (club in gameState.clubs) {
            for (p in club.squad) {
                activePlayersMap[p.id] = p
            }
        }

        val resultList = ArrayList<MarketPlayer>(worldDatabase.players.size)

        for ((pId, wp) in worldDatabase.players) {
            // Check if player has updated active in-game state
            val activePlayer = activePlayersMap[pId]
            val natDemonym = natMap[wp.nationalityId]?.demonym ?: "English"
            val player = activePlayer ?: wp.toPlayer(natDemonym)

            val worldClub = clubsMap[wp.clubId]
            val comp = worldClub?.let { compMap[it.competitionId] }
            val country = comp?.let { countryMap[it.countryId] }

            val clubName = when {
                wp.clubId == userClubId -> gameState.userClub.name
                worldClub != null -> worldClub.name
                wp.clubId.isEmpty() || wp.clubId == "free_agents" -> "Free Agent"
                else -> "Free Agent"
            }

            val divisionName = comp?.name ?: "Independent / Unattached"
            val countryName = country?.name ?: "International"

            val isFreeAgent = wp.clubId.isEmpty() || wp.clubId == "free_agents" || player.contractExpiryYear <= currentSeason
            val isShortlisted = shortlistedSet.contains(pId)
            val scoutReport = scoutReports[pId]
            val isUserPlayer = wp.clubId == userClubId

            val estimatedValue = PlayerMarketValueCalculator.calculateForPlayer(
                player = player,
                currentSeasonYear = currentSeason,
                isFreeAgent = isFreeAgent
            )
            val estimatedValueFormatted = PlayerMarketValueCalculator.formatCurrency(estimatedValue)

            // Calculate scout-visible CA and PA estimates
            val (scoutVisibleCa, scoutVisiblePa) = when {
                isUserPlayer -> {
                    Pair("${player.ca}", "${player.pa}")
                }
                scoutReport != null -> {
                    Pair(
                        scoutReport.currentAbilityRangeDisplay,
                        "${scoutReport.potentialRangeDisplay} (${"★".repeat(scoutReport.starRating.toInt())})"
                    )
                }
                else -> {
                    // Fog-of-war for unscouted players: raw PA hidden, general tier shown
                    val approximateCaMin = ((player.ca / 5) * 5 - 2).coerceAtLeast(1)
                    val approximateCaMax = (approximateCaMin + 6).coerceAtMost(99)
                    val stars = when {
                        player.pa >= 88 -> "★★★★½ - ★★★★★"
                        player.pa >= 80 -> "★★★★☆ - ★★★★½"
                        player.pa >= 72 -> "★★★☆☆ - ★★★★☆"
                        else -> "★★☆☆☆ - ★★★☆☆"
                    }
                    Pair("$approximateCaMin - $approximateCaMax", "$stars (Scout for details)")
                }
            }

            resultList.add(
                MarketPlayer(
                    id = pId,
                    name = player.name,
                    age = player.calculateAgeAt(currentSeason),
                    position = player.position,
                    nationality = player.nationality,
                    clubId = wp.clubId,
                    clubName = clubName,
                    divisionName = divisionName,
                    countryName = countryName,
                    ca = player.ca,
                    pa = player.pa,
                    estimatedValue = estimatedValue,
                    estimatedValueFormatted = estimatedValueFormatted,
                    contractExpiryYear = player.contractExpiryYear,
                    isFreeAgent = isFreeAgent,
                    isShortlisted = isShortlisted,
                    isScouted = scoutReport != null || isUserPlayer,
                    isRevealedTalent = revealedSet.contains(pId),
                    scoutReport = scoutReport,
                    scoutVisiblePotential = scoutVisiblePa,
                    scoutVisibleCa = scoutVisibleCa,
                    originalPlayer = player
                )
            )
        }

        return resultList
    }

    /**
     * Filters and sorts the list of market players efficiently.
     */
    fun searchAndFilter(
        allPlayers: List<MarketPlayer>,
        filter: PlayerSearchFilter,
        sortField: MarketSortField = MarketSortField.VALUE,
        sortDirection: SortDirection = SortDirection.DESCENDING
    ): List<MarketPlayer> {
        val trimmedQuery = filter.query.trim().lowercase()

        val filtered = allPlayers.filter { mp ->
            // Search Query
            if (trimmedQuery.isNotEmpty()) {
                val matchesName = mp.name.lowercase().contains(trimmedQuery)
                val matchesClub = mp.clubName.lowercase().contains(trimmedQuery)
                val matchesNationality = mp.nationality.lowercase().contains(trimmedQuery)
                if (!matchesName && !matchesClub && !matchesNationality) return@filter false
            }

            // Shortlist filter
            if (filter.shortlistedOnly && !mp.isShortlisted) return@filter false

            // Revealed Talents filter (from scouting expeditions)
            if (filter.revealedTalentsOnly && !mp.isRevealedTalent) return@filter false

            // Position & Goalkeeper specialist filter
            if (filter.goalkeepersOnly && mp.position != Position.GK) return@filter false
            if (filter.positionCategory != null && mp.position.category != filter.positionCategory) return@filter false
            if (filter.specificPosition != null && mp.position != filter.specificPosition) return@filter false

            // Goalkeeper specialist attributes
            if (filter.minGkDefending > 0 && mp.originalPlayer.defending < filter.minGkDefending) return@filter false
            if (filter.minGkStamina > 0 && mp.originalPlayer.stamina < filter.minGkStamina) return@filter false

            // Age filter
            if (mp.age < filter.minAge || mp.age > filter.maxAge) return@filter false

            // Ability filters
            if (filter.minCa > 0 && mp.ca < filter.minCa) return@filter false
            if (filter.minPa > 0 && mp.pa < filter.minPa) return@filter false

            // Value filter
            if (mp.estimatedValue > filter.maxValue) return@filter false

            // Contract Status filter
            when (filter.contractFilter) {
                ContractStatusFilter.ALL -> {}
                ContractStatusFilter.FREE_AGENTS_ONLY -> {
                    if (!mp.isFreeAgent) return@filter false
                }
                ContractStatusFilter.EXPIRING_THIS_SEASON -> {
                    // Contract expiring in <= 1 season or already free agent
                    if (!mp.isFreeAgent && mp.contractExpiryYear > 2027) return@filter false
                }
                ContractStatusFilter.UNDER_CONTRACT -> {
                    if (mp.isFreeAgent) return@filter false
                }
            }

            // Nationality filter
            if (filter.nationality != null && !mp.nationality.equals(filter.nationality, ignoreCase = true)) {
                return@filter false
            }

            // Competition/Division filter
            if (filter.competitionId != null && !mp.divisionName.equals(filter.competitionId, ignoreCase = true)) {
                return@filter false
            }

            // Club filter
            if (filter.clubId != null && mp.clubId != filter.clubId) {
                return@filter false
            }

            true
        }

        // Sorting
        val comparator = when (sortField) {
            MarketSortField.VALUE -> compareBy<MarketPlayer> { it.estimatedValue }
            MarketSortField.CA -> compareBy { it.ca }
            MarketSortField.POTENTIAL -> compareBy { it.pa }
            MarketSortField.AGE -> compareBy { it.age }
            MarketSortField.NAME -> compareBy { it.name.lowercase() }
            MarketSortField.CONTRACT_EXPIRY -> compareBy { it.contractExpiryYear }
        }

        val sorted = if (sortDirection == SortDirection.DESCENDING) {
            filtered.sortedWith(comparator.reversed())
        } else {
            filtered.sortedWith(comparator)
        }

        return sorted
    }

    /**
     * Paginates a list for fast 60fps Compose LazyColumn rendering.
     */
    fun paginate(
        players: List<MarketPlayer>,
        pageIndex: Int,
        pageSize: Int = 25
    ): List<MarketPlayer> {
        val safeIndex = pageIndex.coerceAtLeast(0)
        val fromIndex = safeIndex * pageSize
        if (fromIndex >= players.size) return emptyList()
        val toIndex = (fromIndex + pageSize).coerceAtMost(players.size)
        return players.subList(fromIndex, toIndex)
    }

    fun getTotalPages(totalItems: Int, pageSize: Int = 25): Int {
        if (totalItems <= 0) return 1
        return (totalItems + pageSize - 1) / pageSize
    }
}
