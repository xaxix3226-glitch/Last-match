package com.example.world.generator

import com.example.data.model.PositionCategory
import com.example.world.model.WorldDatabase

data class WorldValidationReport(
    val isValid: Boolean,
    val errors: List<String>,
    val warnings: List<String>,
    val totalClubs: Int,
    val totalPlayers: Int,
    val totalCompetitions: Int,
    val totalNationalities: Int
)

object WorldValidator {

    fun validateWorld(world: WorldDatabase): WorldValidationReport {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        val countryIds = world.countries.keys
        val natIds = world.nationalities.keys
        val compIds = world.competitions.keys
        val clubIds = world.clubs.keys
        val playerIds = world.players.keys
        val managerIds = world.managers.keys

        // 1. Check Competitions
        world.competitions.values.forEach { comp ->
            if (comp.countryId !in countryIds) {
                errors.add("Competition ${comp.id} references non-existent country ${comp.countryId}")
            }
            if (comp.rules.promotesToCompetitionId != null && comp.rules.promotesToCompetitionId !in compIds) {
                errors.add("Competition ${comp.id} promotion target ${comp.rules.promotesToCompetitionId} does not exist")
            }
            if (comp.rules.relegatesToCompetitionId != null && comp.rules.relegatesToCompetitionId !in compIds) {
                errors.add("Competition ${comp.id} relegation target ${comp.rules.relegatesToCompetitionId} does not exist")
            }
            val clubsInComp = world.clubs.values.count { it.competitionId == comp.id }
            if (clubsInComp != comp.clubCount) {
                warnings.add("Competition ${comp.id} expects ${comp.clubCount} clubs, but found $clubsInComp")
            }
        }

        // 2. Check Clubs and Squad Composition
        val allAssignedPlayerIds = mutableSetOf<String>()

        world.clubs.values.forEach { club ->
            if (club.countryId !in countryIds) {
                errors.add("Club ${club.id} references non-existent country ${club.countryId}")
            }
            if (club.competitionId !in compIds) {
                errors.add("Club ${club.id} references non-existent competition ${club.competitionId}")
            }
            if (club.managerId != null && club.managerId !in managerIds) {
                errors.add("Club ${club.id} references non-existent manager ${club.managerId}")
            }

            // Verify players assigned to this club
            val squadPlayers = club.playerIds.mapNotNull { pId ->
                if (pId !in playerIds) {
                    errors.add("Club ${club.id} references non-existent player $pId")
                    null
                } else {
                    world.players[pId]
                }
            }

            // Check for duplicate player assignment
            club.playerIds.forEach { pId ->
                if (!allAssignedPlayerIds.add(pId)) {
                    errors.add("Player $pId is assigned to multiple clubs!")
                }
            }

            // Check balanced squad composition
            val gks = squadPlayers.count { it.position.category == PositionCategory.GOALKEEPER }
            val defs = squadPlayers.count { it.position.category == PositionCategory.DEFENDER }
            val mids = squadPlayers.count { it.position.category == PositionCategory.MIDFIELDER }
            val fwds = squadPlayers.count { it.position.category == PositionCategory.FORWARD }

            if (gks < 2) {
                errors.add("Club ${club.name} has insufficient goalkeepers ($gks)")
            }
            if (defs < 5) {
                errors.add("Club ${club.name} has insufficient defenders ($defs)")
            }
            if (mids < 5) {
                errors.add("Club ${club.name} has insufficient midfielders ($mids)")
            }
            if (fwds < 3) {
                errors.add("Club ${club.name} has insufficient forwards ($fwds)")
            }
        }

        // 3. Check Players
        world.players.values.forEach { player ->
            if (player.clubId !in clubIds) {
                errors.add("Player ${player.id} references non-existent club ${player.clubId}")
            }
            if (player.nationalityId !in natIds) {
                errors.add("Player ${player.id} references non-existent nationality ${player.nationalityId}")
            }
            // Bi-directional membership check
            val club = world.clubs[player.clubId]
            if (club != null && player.id !in club.playerIds) {
                errors.add("Player ${player.id} thinks they belong to club ${club.id}, but club playerIds does not contain them!")
            }
        }

        // 4. Check Managers
        world.managers.values.forEach { manager ->
            if (manager.clubId !in clubIds) {
                errors.add("Manager ${manager.id} references non-existent club ${manager.clubId}")
            }
            if (manager.nationalityId !in natIds) {
                errors.add("Manager ${manager.id} references non-existent nationality ${manager.nationalityId}")
            }
            val club = world.clubs[manager.clubId]
            if (club != null && club.managerId != manager.id) {
                errors.add("Manager ${manager.id} claims club ${club.id}, but club points to manager ${club.managerId}")
            }
        }

        return WorldValidationReport(
            isValid = errors.isEmpty(),
            errors = errors,
            warnings = warnings,
            totalClubs = world.clubs.size,
            totalPlayers = world.players.size,
            totalCompetitions = world.competitions.size,
            totalNationalities = world.nationalities.size
        )
    }
}
