package com.dds.discipline.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dds.discipline.ui.screens.HomeScreen
import com.dds.discipline.ui.screens.InstalledAppsScreen
import com.dds.discipline.ui.screens.MonitoredAppsScreen
import com.dds.discipline.viewmodel.HomeViewModel
import com.dds.discipline.viewmodel.InstalledAppsViewModel

/**
 * Root navigation graph for the Digital Discipline System.
 *
 * All top-level destinations are registered here. As new screens are added in
 * future sprints they should be wired into this graph via [Screen] sealed class
 * and a new [composable] entry — no other file needs to change.
 *
 * @param navController Shared [NavHostController]. Defaults to a new remembered
 *   controller so that [NavGraph] can be used standalone in previews.
 */
@Composable
fun NavGraph(
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Home.route
    ) {
        composable(route = Screen.Home.route) {
            HomeScreen(navController = navController)
        }
        composable(route = Screen.InstalledApps.route) {
            val viewModel: InstalledAppsViewModel = viewModel()
            InstalledAppsScreen(
                navController = navController,
                viewModel = viewModel
            )
        }
        composable(route = Screen.MonitoredApps.route) {
            val viewModel: HomeViewModel = viewModel()
            MonitoredAppsScreen(
                navController = navController,
                viewModel = viewModel
            )
        }
    }
}

/**
 * Sealed class that defines every named route in the application.
 *
 * Using a sealed class (rather than raw strings) makes routes
 * refactor-safe and prevents typo-related navigation crashes.
 *
 * Add future screens here:
 * ```
 * data object Dashboard : Screen("dashboard")
 * data object AppDetail : Screen("app_detail/{packageName}")
 * ```
 */
sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object InstalledApps : Screen("installed_apps")
    data object MonitoredApps : Screen("monitored_apps")
}
