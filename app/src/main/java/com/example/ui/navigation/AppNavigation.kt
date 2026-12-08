package com.example.ui.navigation

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.content.ContextCompat
import androidx.core.content.PermissionChecker
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HourlyScreen
import com.example.ui.screens.LocationManagerScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.NotificationSettingsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WeeklyScreen
import com.example.ui.theme.LocalAppStrings
import com.example.ui.viewmodel.WeatherViewModel
import kotlinx.serialization.Serializable

@Serializable object HomeRoute
@Serializable object HourlyRoute
@Serializable object WeeklyRoute
@Serializable object MapRoute
@Serializable object SettingsRoute
@Serializable object LocationsRoute
@Serializable object NotificationSettingsRoute

private data class BottomTab(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

@Composable
fun NewWeatherAppRoot(
    viewModel: WeatherViewModel,
    useRailNavigation: Boolean,
) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val savedLocations by viewModel.savedLocations.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.detectGpsAndLoadWeather()
        } else {
            viewModel.detectGpsAndLoadWeather() // sets PERMISSION_DENIED UI state cleanly
        }
    }

    val requestGpsOrLaunchPermission: () -> Unit = {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PermissionChecker.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PermissionChecker.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            viewModel.detectGpsAndLoadWeather()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                )
            )
        }
    }

    val tabs = listOf(
        BottomTab(HomeRoute, strings.navHome, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
        BottomTab(HourlyRoute, strings.navHourly, Icons.Filled.Schedule, Icons.Outlined.Schedule, "nav_hourly"),
        BottomTab(WeeklyRoute, strings.navWeekly, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_weekly"),
        BottomTab(MapRoute, strings.navMap, Icons.Filled.Map, Icons.Outlined.Map, "nav_map"),
        BottomTab(SettingsRoute, strings.navSettings, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings"),
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = navBackStackEntry?.destination
    val showMainNav = currentDest?.let { dest ->
        dest.hasRoute<HomeRoute>() ||
            dest.hasRoute<HourlyRoute>() ||
            dest.hasRoute<WeeklyRoute>() ||
            dest.hasRoute<MapRoute>() ||
            dest.hasRoute<SettingsRoute>()
    } ?: true

    val navigateToTab: (Any) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (showMainNav && !useRailNavigation) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                ) {
                    tabs.forEach { tab ->
                        val selected = currentDest?.hasRoute(tab.route::class) == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateToTab(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label,
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            modifier = Modifier.testTag(tab.testTag),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (showMainNav && useRailNavigation) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                ) {
                    tabs.forEach { tab ->
                        val selected = currentDest?.hasRoute(tab.route::class) == true
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateToTab(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label,
                                )
                            },
                            label = { Text(tab.label, maxLines = 1) },
                            modifier = Modifier.testTag(tab.testTag),
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                NavHost(
                    navController = navController,
                    startDestination = HomeRoute,
                ) {
                    composable<HomeRoute> {
                        HomeScreen(
                            uiState = uiState,
                            settings = settings,
                            onRefresh = { viewModel.refreshActiveWeather(isPullRefresh = true) },
                            onRequestGps = requestGpsOrLaunchPermission,
                            onOpenLocationSearch = { navController.navigate(LocationsRoute) },
                            onOpenHourly = { navigateToTab(HourlyRoute) },
                        )
                    }
                    composable<HourlyRoute> {
                        HourlyScreen(
                            uiState = uiState,
                            settings = settings,
                            onRequestGps = requestGpsOrLaunchPermission,
                            onOpenLocationSearch = { navController.navigate(LocationsRoute) },
                        )
                    }
                    composable<WeeklyRoute> {
                        WeeklyScreen(
                            uiState = uiState,
                            settings = settings,
                            onRequestGps = requestGpsOrLaunchPermission,
                            onOpenLocationSearch = { navController.navigate(LocationsRoute) },
                        )
                    }
                    composable<MapRoute> {
                        MapScreen(
                            uiState = uiState,
                            savedLocations = savedLocations,
                            settings = settings,
                            onLoadRadar = { viewModel.loadRadarTimeline() },
                            onSelectLocation = { viewModel.selectLocation(it) },
                        )
                    }
                    composable<SettingsRoute> {
                        SettingsScreen(
                            settings = settings,
                            savedLocations = savedLocations,
                            onLanguageChange = viewModel::setLanguage,
                            onTempUnitChange = viewModel::setTemperatureUnit,
                            onWindUnitChange = viewModel::setWindSpeedUnit,
                            onThemeModeChange = viewModel::setThemeMode,
                            onAutoGpsChange = viewModel::setAutoGpsEnabled,
                            onOpenLocations = { navController.navigate(LocationsRoute) },
                            onOpenNotificationSettings = { navController.navigate(NotificationSettingsRoute) },
                        )
                    }
                    composable<LocationsRoute> {
                        LocationManagerScreen(
                            uiState = uiState,
                            savedLocations = savedLocations,
                            activeLocationKey = settings.activeLocationKey,
                            onBack = { navController.popBackStack() },
                            onQueryChange = viewModel::updateSearchQuery,
                            onSearchSubmit = viewModel::submitCitySearch,
                            onSelectLocation = viewModel::selectLocation,
                            onSetDefault = viewModel::setDefaultLocation,
                            onRemoveLocation = viewModel::removeSavedLocation,
                            onRequestGps = requestGpsOrLaunchPermission,
                        )
                    }
                    composable<NotificationSettingsRoute> {
                        NotificationSettingsScreen(
                            settings = settings,
                            onBack = { navController.popBackStack() },
                            onHourlyChange = viewModel::setHourlyNotificationsEnabled,
                            onRainChange = viewModel::setRainAlertsEnabled,
                            onWarningsChange = viewModel::setWeatherWarningsEnabled,
                            onThunderstormChange = viewModel::setThunderstormAlertsEnabled,
                            onRainThresholdChange = viewModel::setRainThresholdPercent,
                            onFrequencyHoursChange = viewModel::setNotificationFrequencyHours,
                            onQuietHoursEnabledChange = viewModel::setQuietHoursEnabled,
                            onQuietHoursRangeChange = viewModel::setQuietHoursRange,
                            onSendTestNotification = viewModel::sendTestNotification,
                        )
                    }
                }
            }
        }
    }
}
