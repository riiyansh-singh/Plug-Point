package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.ui.components.CardBackground
import com.example.ui.components.DarkBackground
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.components.NeonBlue
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DetailScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.viewmodel.MainViewModel
import com.example.worker.StatsAggregationWorker
import java.util.concurrent.TimeUnit

sealed class Screen(val route: String, val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    object Dashboard : Screen("dashboard", "Status", Icons.Default.Bolt)
    object History : Screen("history", "Logs", Icons.Default.History)
    object Stats : Screen("stats", "Analytics", Icons.Default.BarChart)
    object Settings : Screen("settings", "Settings", Icons.Default.Tune)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize and schedule periodic WorkManager background stats aggregation
        try {
            val statsWorkRequest = PeriodicWorkRequestBuilder<StatsAggregationWorker>(
                12, TimeUnit.HOURS // aggregate twice a day for up-to-date metrics
            ).build()
            WorkManager.getInstance(applicationContext).enqueueUniquePeriodicWork(
                "StatsAggregationWork",
                ExistingPeriodicWorkPolicy.KEEP,
                statsWorkRequest
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }

        setContent {
            val mainViewModel: MainViewModel = viewModel()
            val isDarkMode by mainViewModel.isDarkMode.collectAsState()
            val themePreset by mainViewModel.themePreset.collectAsState()
            val themeStyle = com.example.ui.theme.getThemeStyle(themePreset)

            MyApplicationTheme(darkTheme = isDarkMode) {
                val navController = rememberNavController()
                
                Scaffold(
                    modifier = Modifier.fillMaxSize().background(themeStyle.background),
                    bottomBar = { BottomNavigationBar(navController, themeStyle) }
                ) { innerPadding ->
                    NavHostContainer(
                        navController = navController,
                        viewModel = mainViewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun BottomNavigationBar(navController: NavHostController, themeStyle: com.example.ui.theme.ThemeStyle) {
    val items = listOf(
        Screen.Dashboard,
        Screen.History,
        Screen.Stats,
        Screen.Settings
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Hide bottom navigation bar when viewing detailed deep dives
    if (currentRoute?.startsWith("detail") == true) return

    NavigationBar(
        containerColor = themeStyle.cardBg,
        tonalElevation = 8.dp,
        modifier = Modifier.testTag("bottom_nav_bar")
    ) {
        items.forEach { item ->
            val selected = currentRoute == item.route
            NavigationBarItem(
                selected = selected,
                onClick = {
                    if (currentRoute != item.route) {
                        navController.navigate(item.route) {
                            popUpTo(navController.graph.startDestinationId) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                icon = {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                        modifier = Modifier.size(22.dp)
                    )
                },
                label = {
                    Text(
                        text = item.title,
                        fontSize = 11.sp,
                        fontWeight = if (selected) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Medium
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = themeStyle.background,
                    unselectedIconColor = themeStyle.textSecondary,
                    selectedTextColor = themeStyle.primary,
                    unselectedTextColor = themeStyle.textSecondary,
                    indicatorColor = themeStyle.primary
                )
            )
        }
    }
}

@Composable
fun NavHostContainer(
    navController: NavHostController,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Dashboard.route,
        modifier = modifier
    ) {
        composable(Screen.Dashboard.route) {
            DashboardScreen(viewModel = viewModel, onNavigateToDetail = { id ->
                navController.navigate("detail/$id")
            })
        }
        composable(Screen.History.route) {
            HistoryScreen(viewModel = viewModel, onNavigateToDetail = { id ->
                navController.navigate("detail/$id")
            })
        }
        composable(Screen.Stats.route) {
            StatsScreen(viewModel = viewModel)
        }
        composable(Screen.Settings.route) {
            SettingsScreen(viewModel = viewModel)
        }
        composable(
            route = "detail/{sessionId}",
            arguments = listOf(navArgument("sessionId") { type = NavType.IntType })
        ) { backStackEntry ->
            val sessionId = backStackEntry.arguments?.getInt("sessionId") ?: 0
            DetailScreen(
                sessionId = sessionId,
                viewModel = viewModel,
                onNavigateBack = { navController.navigateUp() }
            )
        }
    }
}
