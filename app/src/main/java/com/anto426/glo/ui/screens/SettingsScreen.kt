package com.anto426.glo.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.anto426.glo.R
import com.anto426.glo.ui.component.GloNavigationBarStyle
import com.anto426.glo.ui.component.card.GloCard
import com.anto426.glo.ui.theme.GlowPalette
import com.anto426.glo.ui.theme.GlowThemeMode

@Composable
fun ThemeSettingsScreen(
    themeMode: GlowThemeMode,
    onThemeModeChanged: (GlowThemeMode) -> Unit,
    palette: GlowPalette,
    onPaletteChanged: (GlowPalette) -> Unit,
    navigationBarStyle: GloNavigationBarStyle,
    onNavigationBarStyleChanged: (GloNavigationBarStyle) -> Unit,
    navigationBarOpacity: Int,
    onNavigationBarOpacityChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SettingsSectionTitle(Icons.Rounded.Palette, stringResource(R.string.appearance))

        GloCard(modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.theme_mode), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                stringResource(R.string.theme_mode_description),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GlowThemeMode.entries.chunked(2).forEach { rowModes ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowModes.forEach { mode ->
                            ThemeModeOption(
                                mode = mode,
                                selected = mode == themeMode,
                                modifier = Modifier.weight(1f),
                                onClick = { onThemeModeChanged(mode) },
                            )
                        }
                    }
                }
            }
        }

        GloCard(modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.palette), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                stringResource(R.string.palette_description),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                GlowPalette.entries.forEach { option ->
                    PaletteOption(
                        option = option,
                        selected = option == palette,
                        onClick = { onPaletteChanged(option) },
                    )
                }
            }
        }

        GloCard(modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.navigation_bar), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GloNavigationBarStyle.entries.forEach { style ->
                    SelectionOption(
                        label = stringResource(if (style == GloNavigationBarStyle.Floating) R.string.floating else R.string.docked),
                        selected = style == navigationBarStyle,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigationBarStyleChanged(style) },
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.opacity), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(R.string.percentage, navigationBarOpacity), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
            Slider(
                value = navigationBarOpacity.toFloat(),
                onValueChange = { onNavigationBarOpacityChanged(it.toInt()) },
                valueRange = 60f..100f,
                steps = 3,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(Modifier.height(96.dp))
    }
}

@Composable
private fun SettingsSectionTitle(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String) {
    Row(
        modifier = Modifier.padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ThemeModeOption(
    mode: GlowThemeMode,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    SelectionOption(stringResource(mode.labelRes), selected, modifier, onClick)
}

@Composable
private fun SelectionOption(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (selected) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
            }
            Text(label, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun PaletteOption(option: GlowPalette, selected: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(
            modifier = Modifier.size(if (selected) 48.dp else 44.dp),
            shape = CircleShape,
            color = option.color ?: MaterialTheme.colorScheme.surfaceContainerHighest,
            border = BorderStroke(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
            ),
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (option == GlowPalette.Dynamic) {
                    Icon(Icons.Rounded.BrightnessAuto, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                } else if (selected) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.Black.copy(alpha = 0.72f))
                }
            }
        }
        Text(stringResource(option.labelRes), style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun SettingSwitch(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
