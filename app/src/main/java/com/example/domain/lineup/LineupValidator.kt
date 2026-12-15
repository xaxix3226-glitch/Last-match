package com.example.domain.lineup

import com.example.data.model.Club
import com.example.data.model.Formation
import com.example.data.model.Player
import com.example.data.model.Position
import com.example.data.model.PositionCategory

data class LineupValidationResult(
    val isValid: Boolean,
    val errors: List<String>,
    val warnings: List<String>
)

object LineupValidator {

    fun validateLineup(
        club: Club,
        formation: Formation = club.formation,
        startingLineupIds: List<String> = club.startingLineupIds
    ): LineupValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        // 1. Check exact size of 11 starters
        if (startingLineupIds.size != 11) {
            errors.add("Lineup must have exactly 11 players (currently ${startingLineupIds.size}).")
        }

        // 2. Check for duplicate player IDs
        val uniqueIds = startingLineupIds.toSet()
        if (uniqueIds.size != startingLineupIds.size) {
            val duplicates = startingLineupIds.groupBy { it }.filter { it.value.size > 1 }.keys
            errors.add("Duplicate players in lineup: ${duplicates.joinToString()}.")
        }

        // 3. Check that all IDs exist in the squad
        val squadPlayerMap = club.squad.associateBy { it.id }
        val missingIds = startingLineupIds.filter { it !in squadPlayerMap }
        if (missingIds.isNotEmpty()) {
            errors.add("Players not found in club squad: ${missingIds.joinToString()}.")
        }

        // If there are fatal errors, return early without positional checks
        if (errors.isNotEmpty()) {
            return LineupValidationResult(
                isValid = false,
                errors = errors,
                warnings = warnings
            )
        }

        // 4. Positional suitability checks
        val starters = startingLineupIds.mapNotNull { squadPlayerMap[it] }

        // 4a. Unavailable players (Injured starters are fatal errors, injured subs are warnings)
        starters.forEach { player ->
            if (!player.injury.isClearedForMatch()) {
                val injName = player.injury.injuryName ?: player.injury.activeInjury?.injuryName ?: "Injured"
                val desc = player.injury.estimatedReturnDescription
                errors.add("Unavailable player: ${player.name} is not medically cleared ($injName - $desc).")
            }
        }

        // If injured players are in starting XI, lineup is invalid
        if (errors.isNotEmpty()) {
            return LineupValidationResult(
                isValid = false,
                errors = errors,
                warnings = warnings
            )
        }

        // 4b. Missing Goalkeeper checks
        val hasGkInStartingXi = starters.any { it.position == Position.GK }
        if (!hasGkInStartingXi) {
            warnings.add("Missing Goalkeeper: No natural goalkeeper selected in Starting XI.")
        }

        val gkSlotPlayer = starters.getOrNull(0)
        if (gkSlotPlayer != null && gkSlotPlayer.position != Position.GK) {
            warnings.add("Out of position: ${gkSlotPlayer.name} (${gkSlotPlayer.position.shortName}) is playing in Goal (GK).")
        }

        // 4c. Check slots against formation (Unsuitable positions)
        formation.slots.forEachIndexed { index, slot ->
            val player = starters.getOrNull(index) ?: return@forEachIndexed
            if (index == 0) return@forEachIndexed // GK handled above

            if (player.position !in slot.acceptablePositions) {
                warnings.add("Unsuitable Position: ${player.name} (${player.position.shortName}) is playing at ${slot.label}.")
            }
        }

        // 4d. Fatigue warnings (stamina < 60)
        starters.forEach { player ->
            if (player.stamina < 60) {
                warnings.add("Fatigue Warning: ${player.name} is fatigued (${player.stamina}% fitness). Consider resting.")
            }
        }

        // 4e. Substitute availability warnings
        val subs = club.substituteIds.mapNotNull { squadPlayerMap[it] }
        subs.forEach { sub ->
            if (!sub.injury.isClearedForMatch()) {
                val injName = sub.injury.injuryName ?: sub.injury.activeInjury?.injuryName ?: "Injured"
                warnings.add("Unavailable Substitute: ${sub.name} is not medically cleared ($injName).")
            }
        }

        return LineupValidationResult(
            isValid = true,
            errors = emptyList(),
            warnings = warnings
        )
    }

    /**
     * Auto-selects 7 balanced substitutes from remaining available squad members:
     * 1 backup GK, 2 Defenders, 2 Midfielders, 2 Forwards.
     */
    fun createAutoSubstitutes(
        squad: List<Player>,
        startingLineupIds: List<String>,
        targetCount: Int = 7
    ): List<String> {
        val startersSet = startingLineupIds.toSet()
        val reserves = squad.filter { it.id !in startersSet && it.injury.isClearedForMatch() }
        val subs = mutableListOf<String>()

        // 1 backup GK
        reserves.filter { it.position.category == PositionCategory.GOALKEEPER }
            .maxByOrNull { it.overall }?.let { subs.add(it.id) }

        // 2 Defenders
        reserves.filter { it.id !in subs && it.position.category == PositionCategory.DEFENDER }
            .sortedByDescending { it.effectiveOverall }.take(2).forEach { subs.add(it.id) }

        // 2 Midfielders
        reserves.filter { it.id !in subs && it.position.category == PositionCategory.MIDFIELDER }
            .sortedByDescending { it.effectiveOverall }.take(2).forEach { subs.add(it.id) }

        // 2 Forwards
        reserves.filter { it.id !in subs && it.position.category == PositionCategory.FORWARD }
            .sortedByDescending { it.effectiveOverall }.take(2).forEach { subs.add(it.id) }

        // Fill remaining if fewer than target
        if (subs.size < targetCount) {
            val remaining = reserves.filter { it.id !in subs }.sortedByDescending { it.effectiveOverall }
            subs.addAll(remaining.take(targetCount - subs.size).map { it.id })
        }

        return subs
    }

    /**
     * Auto-selects a sensible starting XI of 11 distinct players matching the chosen formation slots,
     * prioritizing medically cleared players with highest in-match effective ability (morale-adjusted).
     */
    fun createAutoLineup(squad: List<Player>, formation: Formation): List<String> {
        val selectedIds = mutableListOf<String>()
        val clearedPlayers = squad.filter { it.injury.isClearedForMatch() }
        val availablePlayers = (if (clearedPlayers.size >= 11) clearedPlayers else squad).toMutableList()

        formation.slots.forEach { slot ->
            // Try preferred position first, picking highest effective ability
            var candidate = availablePlayers.filter { it.position == slot.preferredPosition }.maxByOrNull { it.effectiveOverall }
            // Then try acceptable positions
            if (candidate == null) {
                candidate = availablePlayers.filter { it.position in slot.acceptablePositions }.maxByOrNull { it.effectiveOverall }
            }
            // Then try same category
            if (candidate == null) {
                candidate = availablePlayers.filter { it.position.category == slot.preferredPosition.category }.maxByOrNull { it.effectiveOverall }
            }
            // Fallback to highest rated available player
            if (candidate == null) {
                candidate = availablePlayers.maxByOrNull { it.effectiveOverall }
            }

            if (candidate != null) {
                selectedIds.add(candidate.id)
                availablePlayers.remove(candidate)
            }
        }

        return selectedIds
    }
}
