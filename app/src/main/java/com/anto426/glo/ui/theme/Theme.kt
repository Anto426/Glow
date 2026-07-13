package com.anto426.glo.ui.theme

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.anto426.glo.R

enum class GlowThemeMode(@StringRes val labelRes: Int) {
    System(R.string.mode_system),
    Light(R.string.mode_light),
    Dark(R.string.mode_dark),
    Amoled(R.string.mode_amoled),
}

enum class GlowPalette(@StringRes val labelRes: Int, val color: Color?) {
    Dynamic(R.string.palette_dynamic, null),
    Glo(R.string.palette_glow, Color(0xFF00E676)),
    Blue(R.string.palette_blue, Color(0xFF4DA3FF)),
    Violet(R.string.palette_violet, Color(0xFFC58AF9)),
    Orange(R.string.palette_orange, Color(0xFFFF9D45)),
}

@Composable
fun GlowTheme(
    themeMode: GlowThemeMode = GlowThemeMode.System,
    palette: GlowPalette = GlowPalette.Glo,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        GlowThemeMode.System -> systemDark
        GlowThemeMode.Light -> false
        GlowThemeMode.Dark, GlowThemeMode.Amoled -> true
    }
    val context = LocalContext.current
    val scheme = when {
        palette == GlowPalette.Dynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> glowColorScheme(palette.color ?: GloPrimary, darkTheme)
    }.let { colorScheme ->
        if (themeMode == GlowThemeMode.Amoled) colorScheme.toAmoledScheme() else colorScheme
    }

    MaterialTheme(
        colorScheme = scheme,
        typography = Typography,
        shapes = GlowShapes,
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = scheme.background,
            content = content,
        )
    }
}

private val GlowShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

private fun glowColorScheme(primary: Color, dark: Boolean): ColorScheme {
    val secondary = if (dark) Color(0xFFFFB15C) else Color(0xFF9A4F00)
    return if (dark) {
        darkColorScheme(
            primary = primary,
            onPrimary = Color(0xFF00210E),
            primaryContainer = blend(primary, Color.Black, 0.68f),
            onPrimaryContainer = blend(primary, Color.White, 0.25f),
            secondary = secondary,
            onSecondary = Color(0xFF2E1500),
            secondaryContainer = Color(0xFF4B2807),
            onSecondaryContainer = Color(0xFFFFDCC0),
            background = Color(0xFF101113),
            surface = Color(0xFF101113),
            surfaceContainerLowest = Color(0xFF0B0C0E),
            surfaceContainerLow = Color(0xFF161719),
            surfaceContainer = Color(0xFF1A1B1E),
            surfaceContainerHigh = Color(0xFF202125),
            surfaceContainerHighest = Color(0xFF2A2B2F),
            onSurface = Color(0xFFE5E2E6),
            onSurfaceVariant = Color(0xFFC9C5CB),
            outline = Color(0xFF928F95),
            outlineVariant = Color(0xFF47464B),
            error = Color(0xFFFFB4AB),
            errorContainer = Color(0xFF93000A),
        )
    } else {
        lightColorScheme(
            primary = blend(primary, Color.Black, 0.32f),
            onPrimary = Color.White,
            primaryContainer = blend(primary, Color.White, 0.76f),
            onPrimaryContainer = blend(primary, Color.Black, 0.66f),
            secondary = secondary,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFFFDCC0),
            onSecondaryContainer = Color(0xFF301400),
            background = Color(0xFFF9F9FC),
            surface = Color(0xFFF9F9FC),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFF3F3F6),
            surfaceContainer = Color(0xFFEDEDF0),
            surfaceContainerHigh = Color(0xFFE7E7EA),
            surfaceContainerHighest = Color(0xFFE1E1E4),
            onSurface = Color(0xFF1A1B1E),
            onSurfaceVariant = Color(0xFF46464B),
            outline = Color(0xFF77767C),
            outlineVariant = Color(0xFFC7C6CC),
            error = Color(0xFFBA1A1A),
            errorContainer = Color(0xFFFFDAD6),
        )
    }
}

private fun ColorScheme.toAmoledScheme(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF050505),
    surfaceContainer = Color(0xFF090909),
    surfaceContainerHigh = Color(0xFF0E0E0E),
    surfaceContainerHighest = Color(0xFF151515),
)

private fun blend(foreground: Color, background: Color, backgroundAmount: Float): Color {
    val amount = backgroundAmount.coerceIn(0f, 1f)
    return Color(
        red = foreground.red * (1f - amount) + background.red * amount,
        green = foreground.green * (1f - amount) + background.green * amount,
        blue = foreground.blue * (1f - amount) + background.blue * amount,
        alpha = 1f,
    )
}
