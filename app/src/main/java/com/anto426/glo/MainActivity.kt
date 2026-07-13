package com.anto426.glo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.anto426.glo.navigation.AppNavigationConfig
import com.anto426.glo.navigation.AppRouteSpec
import com.anto426.glo.ui.component.GloNavigationBar
import com.anto426.glo.ui.component.GloNavigationBarStyle
import com.anto426.glo.ui.component.GloTopBar
import com.anto426.glo.ui.screens.FindDeviceScreen
import com.anto426.glo.ui.screens.GreetingsScreen
import com.anto426.glo.ui.screens.HomeScreen
import com.anto426.glo.ui.screens.AccountScreen
import com.anto426.glo.ui.screens.AppInfoScreen
import com.anto426.glo.ui.screens.DeviceSettingsScreen
import com.anto426.glo.ui.screens.LanguageScreen
import com.anto426.glo.ui.screens.ManageDevicesScreen
import com.anto426.glo.ui.screens.OtaScreen
import com.anto426.glo.ui.screens.SessionsScreen
import com.anto426.glo.ui.screens.SettingsScreen
import com.anto426.glo.ui.screens.ThemeSettingsScreen
import com.anto426.glo.ui.screens.WelcomeAuthScreen
import com.anto426.glo.ui.theme.GlowPalette
import com.anto426.glo.ui.theme.GlowTheme
import com.anto426.glo.ui.theme.GlowThemeMode
import com.anto426.glo.viewmodel.AppViewModel
import com.anto426.glo.sdk.api.cloud.GloCloudAuthState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val appViewModel: AppViewModel = viewModel()
            val appState by appViewModel.state.collectAsStateWithLifecycle()
            val activeSession by (application as GlowApplication)
                .deviceManager
                .activeSession
                .collectAsStateWithLifecycle()
            val cloudAuthState by (application as GlowApplication)
                .cloudClient
                .authState
                .collectAsStateWithLifecycle()

            GlowTheme(themeMode = appState.themeMode, palette = appState.palette) {
                if (!appState.hasCompletedWelcome) {
                    WelcomeAuthScreen(
                        onAuthenticated = appViewModel::completeWelcome,
                        onContinueAsGuest = appViewModel::completeWelcome,
                    )
                } else GloAppContainer(
                    themeMode = appState.themeMode,
                    onThemeModeChanged = appViewModel::setThemeMode,
                    palette = appState.palette,
                    onPaletteChanged = appViewModel::setPalette,
                    navigationBarStyle = appState.navigationBarStyle,
                    onNavigationBarStyleChanged = appViewModel::setNavigationBarStyle,
                    navigationBarOpacity = appState.navigationBarOpacity,
                    onNavigationBarOpacityChanged = appViewModel::setNavigationBarOpacity,
                    hasPairedDevice = activeSession != null,
                    cloudAuthState = cloudAuthState,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GloAppContainer(
    themeMode: GlowThemeMode,
    onThemeModeChanged: (GlowThemeMode) -> Unit,
    palette: GlowPalette,
    onPaletteChanged: (GlowPalette) -> Unit,
    navigationBarStyle: GloNavigationBarStyle,
    onNavigationBarStyleChanged: (GloNavigationBarStyle) -> Unit,
    navigationBarOpacity: Int,
    onNavigationBarOpacityChanged: (Int) -> Unit,
    hasPairedDevice: Boolean,
    cloudAuthState: GloCloudAuthState,
) {
    val navController = rememberNavController()
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentSpec = AppNavigationConfig.specForGraphKey(currentBackStackEntry?.destination?.route)
    val topBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        bottomBar = {
            if (currentSpec.isNavigationBarDestination) {
                GloNavigationBar(
                    currentSpec = currentSpec,
                    routes = if (hasPairedDevice) {
                        AppNavigationConfig.topLevelRoutes
                    } else {
                        AppNavigationConfig.topLevelRoutes.filter { it.graphKey != "greetings" }
                    },
                    onRouteSelected = { spec ->
                        navController.navigate(AppNavigationConfig.routeString(spec.route)) {
                            popUpTo(AppNavigationConfig.startGraphKey) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    style = navigationBarStyle,
                    containerOpacity = navigationBarOpacity / 100f,
                    showLabels = true,
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        val adjustedPadding = PaddingValues(
            start = innerPadding.calculateStartPadding(layoutDirection),
            top = innerPadding.calculateTopPadding(),
            end = innerPadding.calculateEndPadding(layoutDirection),
            bottom = if (currentSpec.isNavigationBarDestination) 0.dp else innerPadding.calculateBottomPadding(),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(adjustedPadding)
                .background(MaterialTheme.colorScheme.background)
                .clipToBounds(),
        ) {
            GloNavHost(
                navController = navController,
                topBarScrollBehavior = topBarScrollBehavior,
                themeMode = themeMode,
                onThemeModeChanged = onThemeModeChanged,
                palette = palette,
                onPaletteChanged = onPaletteChanged,
                navigationBarStyle = navigationBarStyle,
                onNavigationBarStyleChanged = onNavigationBarStyleChanged,
                navigationBarOpacity = navigationBarOpacity,
                onNavigationBarOpacityChanged = onNavigationBarOpacityChanged,
                hasPairedDevice = hasPairedDevice,
                cloudAuthState = cloudAuthState,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GloNavHost(
    navController: NavHostController,
    topBarScrollBehavior: androidx.compose.material3.TopAppBarScrollBehavior,
    themeMode: GlowThemeMode,
    onThemeModeChanged: (GlowThemeMode) -> Unit,
    palette: GlowPalette,
    onPaletteChanged: (GlowPalette) -> Unit,
    navigationBarStyle: GloNavigationBarStyle,
    onNavigationBarStyleChanged: (GloNavigationBarStyle) -> Unit,
    navigationBarOpacity: Int,
    onNavigationBarOpacityChanged: (Int) -> Unit,
    hasPairedDevice: Boolean,
    cloudAuthState: GloCloudAuthState,
) {
    fun NavGraphBuilder.destination(
        route: String,
        content: @Composable (NavBackStackEntry) -> Unit,
    ) {
        val topLevel = AppNavigationConfig.specForGraphKey(route).isNavigationBarDestination
        composable(
            route = route,
            enterTransition = { magiskEnterTransition(topLevel) },
            exitTransition = { magiskExitTransition(topLevel) },
            popEnterTransition = { magiskEnterTransition(topLevel, reverse = true) },
            popExitTransition = { magiskExitTransition(topLevel, reverse = true) },
        ) { entry ->
            GloDestinationScaffold(
                entry = entry,
                onBack = { navController.navigateUp() },
                scrollBehavior = topBarScrollBehavior,
            ) { content(entry) }
        }
    }

    NavHost(navController = navController, startDestination = AppNavigationConfig.startGraphKey) {
        destination("home") {
            HomeScreen(
                hasPairedDevice = hasPairedDevice,
                onFindDevice = { navController.navigate("find-device") },
                onDisplay = { navController.navigate("greetings") },
                onSessions = { navController.navigate("sessions") },
                onDeviceSettings = { navController.navigate("device-settings") },
                onFirmware = { navController.navigate("firmware") },
                onPairDevice = { navController.navigate("manage-devices") },
                onAccount = { navController.navigate("account") },
            )
        }
        destination("greetings") {
            GreetingsScreen(onAccount = { navController.navigate("account") })
        }
        destination("sessions") { SessionsScreen() }
        destination("settings") {
            SettingsScreen(
                hasPairedDevice = hasPairedDevice,
                cloudAuthState = cloudAuthState,
                onTheme = { navController.navigate("theme") },
                onLanguage = { navController.navigate("language") },
                onManageDevices = { navController.navigate("manage-devices") },
                onAccount = { navController.navigate("account") },
                onAppInfo = { navController.navigate("app-info") },
                onDeviceSettings = { navController.navigate("device-settings") },
            )
        }
        destination("theme") {
            ThemeSettingsScreen(
                themeMode = themeMode,
                onThemeModeChanged = onThemeModeChanged,
                palette = palette,
                onPaletteChanged = onPaletteChanged,
                navigationBarStyle = navigationBarStyle,
                onNavigationBarStyleChanged = onNavigationBarStyleChanged,
                navigationBarOpacity = navigationBarOpacity,
                onNavigationBarOpacityChanged = onNavigationBarOpacityChanged,
            )
        }
        destination("language") { LanguageScreen() }
        destination("manage-devices") {
            ManageDevicesScreen()
        }
        destination("account") {
            AccountScreen()
        }
        destination("app-info") { AppInfoScreen() }
        destination("device-settings") { DeviceSettingsScreen() }
        destination("firmware") { OtaScreen() }
        destination("find-device") { FindDeviceScreen() }
    }
}

private fun magiskEnterTransition(topLevel: Boolean, reverse: Boolean = false): EnterTransition {
    val duration = if (topLevel) 220 else 320
    val direction = if (reverse) -1 else 1
    return fadeIn(tween(duration, easing = EaseInOutCubic)) + if (topLevel) {
        scaleIn(initialScale = 0.985f, animationSpec = tween(duration, easing = EaseInOutCubic))
    } else {
        slideInHorizontally(
            initialOffsetX = { width -> direction * width / 5 },
            animationSpec = tween(duration, easing = EaseInOutCubic),
        )
    }
}

private fun magiskExitTransition(topLevel: Boolean, reverse: Boolean = false): ExitTransition {
    val duration = if (topLevel) 140 else 220
    val direction = if (reverse) 1 else -1
    return fadeOut(tween(duration, easing = EaseInOutCubic)) + if (topLevel) {
        scaleOut(targetScale = 0.99f, animationSpec = tween(duration, easing = EaseInOutCubic))
    } else {
        slideOutHorizontally(
            targetOffsetX = { width -> direction * width / 8 },
            animationSpec = tween(duration, easing = EaseInOutCubic),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GloDestinationScaffold(
    entry: NavBackStackEntry,
    onBack: () -> Unit,
    scrollBehavior: androidx.compose.material3.TopAppBarScrollBehavior,
    content: @Composable () -> Unit,
) {
    val spec = AppNavigationConfig.specForGraphKey(entry.destination.route)
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            GloTopBar(
                title = stringResource(spec.titleRes),
                navigationIcon = {
                    if (!spec.isNavigationBarDestination) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
                        }
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .clipToBounds(),
        ) { content() }
    }
}
