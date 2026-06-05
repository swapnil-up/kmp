package com.localscribe.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.localscribe.features.home.HomeScreen
import com.localscribe.features.history.HistoryScreen
import com.localscribe.features.recording.RecordingScreen
import com.localscribe.features.settings.SettingsScreen
import com.localscribe.features.transcribing.TranscribingScreen
import com.localscribe.features.transcript.TranscriptScreen
import com.localscribe.theme.ThemeMode

@Composable
fun AppNavHost(
    navController: NavHostController,
    onThemeChanged: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Home.route,
        modifier = modifier,
    ) {
        composable(Screen.Home.route) {
            HomeScreen(
                onNavigateToRecording = { navController.navigate(Screen.Recording.route) },
                onNavigateToTranscribing = { path ->
                    navController.navigate(Screen.Transcribing.createRoute(path))
                },
            )
        }
        composable(Screen.History.route) {
            HistoryScreen(
                onNavigateToTranscript = { id ->
                    navController.navigate(Screen.Transcript.createRoute(id))
                },
            )
        }
        composable(Screen.Settings.route) {
            SettingsScreen(
                onThemeChanged = onThemeChanged,
            )
        }
        composable(Screen.Recording.route) {
            RecordingScreen(
                onRecordingComplete = { filePath ->
                    navController.navigate(Screen.Transcribing.createRoute(filePath))
                },
                onBack = { navController.popBackStack() },
            )
        }
        composable(
            route = Screen.Transcribing.route,
            arguments = listOf(navArgument("filePath") { type = NavType.StringType }),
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
                },
            )
        }
        composable(
            route = Screen.Transcript.route,
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
        ) { backStackEntry ->
            val id = backStackEntry.savedStateHandle["id"] ?: 0L
            TranscriptScreen(
                id = id,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
