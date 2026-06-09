package com.localscribe.navigation

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object History : Screen("history")
    data object Settings : Screen("settings")
    data object Recording : Screen("recording")
    data object Transcribing : Screen("transcribing?filePath={filePath}") {
        fun createRoute(filePath: String) = "transcribing?filePath=$filePath"
    }
    data object Transcript : Screen("transcript/{id}") {
        fun createRoute(id: Long) = "transcript/$id"
    }
}

enum class BottomNavItem(
    val screen: Screen,
    val label: String,
) {
    Home(Screen.Home, "Home"),
    History(Screen.History, "History"),
    Settings(Screen.Settings, "Settings"),
}
