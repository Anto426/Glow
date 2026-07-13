package com.anto426.glo.navigation

sealed interface AppRoute {
    val id: String

    data object Home : AppRoute {
        override val id = "home"
    }

    data object Greetings : AppRoute {
        override val id = "greetings"
    }

    data object Sessions : AppRoute {
        override val id = "sessions"
    }

    data object Settings : AppRoute {
        override val id = "settings"
    }

    data object FindDevice : AppRoute {
        override val id = "find-device"
    }

    data object Theme : AppRoute { override val id = "theme" }
    data object Language : AppRoute { override val id = "language" }
    data object ManageDevices : AppRoute { override val id = "manage-devices" }
    data object Account : AppRoute { override val id = "account" }
    data object AppInfo : AppRoute { override val id = "app-info" }
    data object DeviceSettings : AppRoute { override val id = "device-settings" }
    data object Firmware : AppRoute { override val id = "firmware" }
}
