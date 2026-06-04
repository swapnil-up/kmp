package com.localscribe

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.localscribe.features.home.HomeScreen
import com.localscribe.features.history.HistoryScreen
import com.localscribe.features.recording.RecordingScreen
import com.localscribe.features.settings.SettingsScreen
import com.localscribe.features.transcribing.TranscribingScreen
import com.localscribe.features.transcript.TranscriptScreen
import com.localscribe.navigation.BottomNavItem
import com.localscribe.navigation.Screen

@Composable
fun App() {
    MaterialTheme {
        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = navBackStackEntry?.destination

        val bottomNavItems = listOf(
            BottomNavItem.Home,
            BottomNavItem.History,
            BottomNavItem.Settings,
        )

        val showBottomBar = bottomNavItems.any { item ->
            currentDestination?.hierarchy?.any { it.route == item.screen.route } == true
        }

        Scaffold(
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar {
                        bottomNavItems.forEach { item ->
                            NavigationBarItem(
                                icon = {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = when (item) {
                                                    BottomNavItem.Home -> "H"
                                                    BottomNavItem.History -> "R"
                                                    BottomNavItem.Settings -> "S"
                                                },
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    }
                                },
                                label = { Text(item.label) },
                                selected = currentDestination?.hierarchy?.any { it.route == item.screen.route } == true,
                                onClick = {
                                    navController.navigate(item.screen.route) {
                                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Screen.Home.route,
                modifier = Modifier.padding(innerPadding)
            ) {
                composable(Screen.Home.route) {
                    HomeScreen(
                        onNavigateToRecording = { navController.navigate(Screen.Recording.route) }
                    )
                }
                composable(Screen.History.route) {
                    HistoryScreen(
                        onNavigateToTranscript = { id ->
                            navController.navigate(Screen.Transcript.createRoute(id))
                        }
                    )
                }
                composable(Screen.Settings.route) {
                    SettingsScreen()
                }
                composable(Screen.Recording.route) {
                    RecordingScreen(
                        onRecordingComplete = { filePath ->
                            navController.navigate(Screen.Transcribing.createRoute(filePath))
                        },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(
                    route = Screen.Transcribing.route,
                    arguments = listOf(navArgument("filePath") { type = NavType.StringType })
                ) { backStackEntry ->
                    val filePath = backStackEntry.savedStateHandle["filePath"] ?: ""
                    TranscribingScreen(
                        filePath = filePath,
                        onComplete = { id ->
                            navController.navigate(Screen.Transcript.createRoute(id)) {
                                popUpTo(Screen.Home.route)
                            }
                        },
                        onCancel = {
                            navController.navigate(Screen.Home.route) {
                                popUpTo(0) { inclusive = true }
                            }
                        },
                        onGoToSettings = {
                            navController.navigate(Screen.Settings.route) {
                                popUpTo(Screen.Home.route)
                            }
                        }
                    )
                }
                composable(
                    route = Screen.Transcript.route,
                    arguments = listOf(navArgument("id") { type = NavType.LongType })
                ) { backStackEntry ->
                    val id = backStackEntry.savedStateHandle["id"] ?: 0L
                    TranscriptScreen(
                        id = id,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
