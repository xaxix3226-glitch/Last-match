package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.graphics.vector.ImageVector

enum class NavTab(
    val title: String,
    val icon: ImageVector,
    val testTag: String
) {
    HOME("Home", Icons.Default.Home, "nav_tab_home"),
    SQUAD("Squad", Icons.Default.Groups, "nav_tab_squad"),
    TACTICS("Tactics", Icons.Default.DashboardCustomize, "nav_tab_tactics"),
    SCOUTING("Scouting", Icons.Default.Search, "nav_tab_scouting"),
    LEAGUE("League", Icons.Default.Leaderboard, "nav_tab_league"),
    WORLD("World", Icons.Default.Public, "nav_tab_world")
}

sealed class Screen {
    data class Main(val tab: NavTab = NavTab.HOME) : Screen()
    object Match : Screen()
    data class PlayerProfile(val player: com.example.data.model.Player, val clubName: String) : Screen()
    object CareerSetup : Screen()
    object SquadManager : Screen()
    object TransferCentre : Screen()
    object NewsFeed : Screen()
    object DressingRoom : Screen()
    object TacticalPitch : Screen()
    object YouthAcademy : Screen()
    object BackroomStaff : Screen()
}

