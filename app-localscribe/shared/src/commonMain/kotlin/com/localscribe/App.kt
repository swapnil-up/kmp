package com.localscribe

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.kmp.theme.NeobrutalismTheme
import com.localscribe.navigation.AppNavHost
import com.localscribe.navigation.BottomNavItem
import com.localscribe.navigation.Screen
import com.localscribe.theme.AppPreferences
import com.localscribe.theme.ThemeMode
import org.koin.compose.koinInject

private val LOCALSCRIBE_ACCENT = Color(0xFF3D5AFE)

@Composable
fun App(pendingFilePath: MutableState<String?> = mutableStateOf(null)) {
    val appPrefs = koinInject<AppPreferences>()
    var themeMode by remember { mutableStateOf(appPrefs.themeMode) }

    NeobrutalismTheme(
        accent = LOCALSCRIBE_ACCENT,
        darkTheme = when (themeMode) {
            ThemeMode.Dark -> true
            ThemeMode.Light -> false
            ThemeMode.System -> isSystemInDarkTheme()
        }
    ) {
        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = navBackStackEntry?.destination

        LaunchedEffect(pendingFilePath.value) {
            pendingFilePath.value?.let { path ->
                navController.navigate(Screen.Transcribing.createRoute(path)) {
                    popUpTo(Screen.Home.route)
                }
                pendingFilePath.value = null
            }
        }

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
                            val selected = currentDestination?.hierarchy?.any {
                                it.route == item.screen.route
                            } == true

                            NavigationBarItem(
                                icon = {
                                    if (selected) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .padding(bottom = 2.dp),
                                        ) {
                                            Surface(
                                                modifier = Modifier.size(6.dp),
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primary,
                                            ) {}
                                        }
                                    }
                                },
                                label = {
                                    Text(
                                        item.label,
                                        style = if (selected)
                                            MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        else
                                            MaterialTheme.typography.labelSmall,
                                    )
                                },
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.screen.route) {
                                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = MaterialTheme.colorScheme.surface,
                                ),
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            AppNavHost(
                navController = navController,
                    onThemeChanged = { mode ->
                        appPrefs.themeMode = mode
                        themeMode = mode
                    },
                modifier = Modifier.padding(innerPadding),
            )
        }
    }
}
