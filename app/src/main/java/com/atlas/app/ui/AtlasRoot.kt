package com.atlas.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.atlas.app.ui.screens.CoachScreen
import com.atlas.app.ui.screens.HistoryScreen
import com.atlas.app.ui.screens.HomeScreen
import com.atlas.app.ui.screens.MapScreen
import com.atlas.app.ui.screens.MissionsScreen
import com.atlas.app.ui.screens.SensorsScreen
import com.atlas.app.ui.theme.Accent
import com.atlas.app.ui.theme.Surface1
import com.atlas.app.ui.theme.TextSecondary

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("home", "Beranda", Icons.Filled.Home),
    Tab("map", "Peta", Icons.Filled.Map),
    Tab("missions", "Misi", Icons.Filled.Flag),
    Tab("coach", "Coach", Icons.Filled.Psychology),
    Tab("sensors", "Sensor", Icons.Filled.Sensors)
)

@Composable
fun AtlasRoot(
    locationGranted: Boolean,
    onRequestPermissions: () -> Unit
) {
    val navController: NavHostController = rememberNavController()
    val viewModel: GameViewModel = viewModel()

    LaunchedEffect(locationGranted) {
        if (locationGranted) viewModel.observeLocation()
    }

    val backStackEntry = navController.currentBackStackEntryAsState().value
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        containerColor = com.atlas.app.ui.theme.Ink,
        bottomBar = {
            NavigationBar(containerColor = Surface1) {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = {
                            if (currentRoute != tab.route) {
                                navController.navigate(tab.route) {
                                    popUpTo("home") { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label, fontSize = 10.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Accent,
                            selectedTextColor = Accent,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary,
                            indicatorColor = Accent.copy(alpha = 0.15f)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("home") {
                HomeScreen(
                    viewModel = viewModel,
                    onOpenHistory = { navController.navigate("history") },
                    onOpenMap = { navController.navigate("map") }
                )
            }
            composable("map") {
                MapScreen(
                    viewModel = viewModel,
                    locationGranted = locationGranted,
                    onRequestPermissions = onRequestPermissions
                )
            }
            composable("missions") {
                MissionsScreen(viewModel = viewModel)
            }
            composable("coach") {
                CoachScreen()
            }
            composable("sensors") {
                SensorsScreen()
            }
            composable("history") {
                HistoryScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
