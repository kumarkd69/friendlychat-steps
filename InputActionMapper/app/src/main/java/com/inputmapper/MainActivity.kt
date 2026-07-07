package com.inputmapper

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.inputmapper.ui.MainScreen
import com.inputmapper.ui.SettingsScreen
import com.inputmapper.ui.theme.InputActionMapperTheme
import com.inputmapper.viewmodel.ActionMappingViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: ActionMappingViewModel by viewModels {
        ActionMappingViewModel.Factory((application as InputMapperApplication).repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            InputActionMapperTheme {
                Surface {
                    AppRoot(viewModel)
                }
            }
        }
    }
}

private sealed class Screen(val route: String, val label: String) {
    data object Mappings : Screen("mappings", "Mappings")
    data object Settings : Screen("settings", "Settings")
}

@Composable
private fun AppRoot(viewModel: ActionMappingViewModel) {
    val navController = rememberNavController()
    val items = listOf(Screen.Mappings, Screen.Settings)

    Scaffold(
        bottomBar = {
            NavigationBar {
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = backStackEntry?.destination
                items.forEach { screen ->
                    val selected =
                        currentDestination?.hierarchy?.any { it.route == screen.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (screen is Screen.Mappings) Icons.Filled.List
                                else Icons.Filled.Settings,
                                contentDescription = screen.label,
                            )
                        },
                        label = { Text(screen.label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Mappings.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Screen.Mappings.route) { MainScreen(viewModel) }
            composable(Screen.Settings.route) { SettingsScreen() }
        }
    }
}
