package com.anto426.glo.navigation

import androidx.annotation.StringRes
import com.anto426.glo.R

enum class AppDestinationType {
    NavigationBar,
    SubScreen
}

data class AppRouteSpec(
    val route: AppRoute,
    val graphKey: String,
    @StringRes val titleRes: Int,
    val type: AppDestinationType = AppDestinationType.SubScreen
) {
    val isNavigationBarDestination: Boolean
        get() = type == AppDestinationType.NavigationBar
}

object AppNavigationConfig {
    val startRoute: AppRoute = AppRoute.Home

    val routes: List<AppRouteSpec> = listOf(
        AppRouteSpec(AppRoute.Home, "home", R.string.nav_home, AppDestinationType.NavigationBar),
        AppRouteSpec(AppRoute.Greetings, "greetings", R.string.title_display),
        AppRouteSpec(AppRoute.Sessions, "sessions", R.string.title_sessions),
        AppRouteSpec(AppRoute.Settings, "settings", R.string.nav_settings, AppDestinationType.NavigationBar),
        AppRouteSpec(AppRoute.FindDevice, "find-device", R.string.title_find_device),
        AppRouteSpec(AppRoute.Theme, "theme", R.string.title_theme),
        AppRouteSpec(AppRoute.Language, "language", R.string.title_language),
        AppRouteSpec(AppRoute.ManageDevices, "manage-devices", R.string.title_manage_devices),
        AppRouteSpec(AppRoute.Account, "account", R.string.title_account),
        AppRouteSpec(AppRoute.AppInfo, "app-info", R.string.title_app_info),
        AppRouteSpec(AppRoute.DeviceSettings, "device-settings", R.string.title_device_settings),
        AppRouteSpec(AppRoute.Firmware, "firmware", R.string.title_firmware)
    )

    val topLevelRoutes: List<AppRouteSpec> = routes.filter { it.isNavigationBarDestination }
    val startGraphKey: String get() = routeString(startRoute)

    fun specFor(route: AppRoute): AppRouteSpec {
        return routes.first { it.route.id == route.id }
    }

    fun specForGraphKey(graphKey: String?): AppRouteSpec {
        return routes.firstOrNull { it.graphKey == graphKey } ?: specFor(startRoute)
    }

    fun isNavigationBarDestination(graphKey: String?): Boolean {
        return specForGraphKey(graphKey).isNavigationBarDestination
    }

    fun isNavigationBarRoute(route: AppRoute): Boolean {
        return specFor(route).isNavigationBarDestination
    }

    fun routeString(route: AppRoute): String = when (route) {
        AppRoute.Home -> "home"
        AppRoute.Greetings -> "greetings"
        AppRoute.Sessions -> "sessions"
        AppRoute.Settings -> "settings"
        AppRoute.FindDevice -> "find-device"
        AppRoute.Theme -> "theme"
        AppRoute.Language -> "language"
        AppRoute.ManageDevices -> "manage-devices"
        AppRoute.Account -> "account"
        AppRoute.AppInfo -> "app-info"
        AppRoute.DeviceSettings -> "device-settings"
        AppRoute.Firmware -> "firmware"
    }
}
