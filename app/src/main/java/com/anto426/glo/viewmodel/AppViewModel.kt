package com.anto426.glo.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import com.anto426.glo.ui.component.GloNavigationBarStyle
import com.anto426.glo.ui.theme.GlowPalette
import com.anto426.glo.ui.theme.GlowThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AppUiState(
    val themeMode: GlowThemeMode = GlowThemeMode.System,
    val palette: GlowPalette = GlowPalette.Glo,
    val navigationBarStyle: GloNavigationBarStyle = GloNavigationBarStyle.Floating,
    val navigationBarOpacity: Int = 100,
    val hasCompletedWelcome: Boolean = false,
)

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = application.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(
        AppUiState(
            themeMode = enumPreference(KEY_THEME_MODE, GlowThemeMode.System),
            palette = enumPreference(KEY_PALETTE, GlowPalette.Glo),
            navigationBarStyle = enumPreference(KEY_NAVIGATION_STYLE, GloNavigationBarStyle.Floating),
            navigationBarOpacity = preferences.getInt(KEY_NAVIGATION_OPACITY, 100),
            hasCompletedWelcome = preferences.getBoolean(KEY_WELCOME_COMPLETE, false),
        ),
    )
    val state: StateFlow<AppUiState> = _state.asStateFlow()

    init {
        // Remove the obsolete simulated-login flag left by earlier development builds.
        preferences.edit().remove("cloud_account").apply()
    }

    fun completeWelcome() {
        mutate { it.copy(hasCompletedWelcome = true) }
    }

    fun setThemeMode(mode: GlowThemeMode) {
        mutate { it.copy(themeMode = mode) }
    }

    fun setPalette(palette: GlowPalette) {
        mutate { it.copy(palette = palette) }
    }

    fun setNavigationBarStyle(style: GloNavigationBarStyle) {
        mutate { it.copy(navigationBarStyle = style) }
    }

    fun setNavigationBarOpacity(opacity: Int) {
        mutate { it.copy(navigationBarOpacity = opacity.coerceIn(60, 100)) }
    }

    private fun mutate(transform: (AppUiState) -> AppUiState) {
        _state.update(transform)
        persist(_state.value)
    }

    private fun persist(state: AppUiState) {
        preferences.edit()
            .putString(KEY_THEME_MODE, state.themeMode.name)
            .putString(KEY_PALETTE, state.palette.name)
            .putString(KEY_NAVIGATION_STYLE, state.navigationBarStyle.name)
            .putInt(KEY_NAVIGATION_OPACITY, state.navigationBarOpacity)
            .putBoolean(KEY_WELCOME_COMPLETE, state.hasCompletedWelcome)
            .apply()
    }

    private inline fun <reified T : Enum<T>> enumPreference(key: String, fallback: T): T {
        val stored = preferences.getString(key, null) ?: return fallback
        return enumValues<T>().firstOrNull { it.name == stored } ?: fallback
    }

    private companion object {
        const val PREFERENCES_NAME = "glow_app_state"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_PALETTE = "palette"
        const val KEY_NAVIGATION_STYLE = "navigation_style"
        const val KEY_NAVIGATION_OPACITY = "navigation_opacity"
        const val KEY_WELCOME_COMPLETE = "welcome_complete"
    }
}
