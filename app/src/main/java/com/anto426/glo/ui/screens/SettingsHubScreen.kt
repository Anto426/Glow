package com.anto426.glo.ui.screens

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.anto426.glo.R
import com.anto426.glo.ui.component.card.GloCard
import com.anto426.glo.sdk.api.cloud.GloCloudAuthState

@Composable
fun SettingsScreen(
    hasPairedDevice: Boolean,
    cloudAuthState: GloCloudAuthState,
    onTheme: () -> Unit,
    onLanguage: () -> Unit,
    onManageDevices: () -> Unit,
    onAccount: () -> Unit,
    onAppInfo: () -> Unit,
    onDeviceSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val manageDeviceSummary = stringResource(
        if (hasPairedDevice) R.string.device_connected_summary else R.string.no_device_paired,
    )
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SettingsGroup(
            items = listOf(
                SettingsHubItem(stringResource(R.string.title_theme), stringResource(R.string.settings_theme_summary), Icons.Rounded.Palette, onTheme),
                SettingsHubItem(stringResource(R.string.title_language), stringResource(R.string.italian), Icons.Rounded.Language, onLanguage),
            ),
        )
        SettingsGroup(
            items = buildList {
                add(SettingsHubItem(
                    stringResource(R.string.title_manage_devices),
                    manageDeviceSummary,
                    Icons.Rounded.Devices,
                    onManageDevices,
                ))
                if (hasPairedDevice) {
                    add(SettingsHubItem(stringResource(R.string.title_device_settings), stringResource(R.string.device_settings_hub_summary), Icons.Rounded.Tune, onDeviceSettings))
                }
            },
        )
        SettingsGroup(
            items = listOf(
                SettingsHubItem(
                    stringResource(R.string.title_account),
                    stringResource(
                        when (cloudAuthState) {
                            GloCloudAuthState.Authenticated -> R.string.cloud_sync_active
                            GloCloudAuthState.VaultPinRequired -> R.string.cloud_pin_required
                            GloCloudAuthState.VaultSetupRequired -> R.string.cloud_vault_setup_required
                            GloCloudAuthState.SignedOut -> R.string.guest_local_data
                        },
                    ),
                    Icons.Rounded.AccountCircle,
                    onAccount,
                ),
                SettingsHubItem(stringResource(R.string.title_app_info), stringResource(R.string.app_info_summary), Icons.Rounded.Info, onAppInfo),
            ),
        )
        Spacer(Modifier.height(96.dp))
    }
}

private data class SettingsHubItem(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

@Composable
private fun SettingsGroup(items: List<SettingsHubItem>) {
    GloCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 6.dp),
    ) {
        items.forEach { item ->
            SettingsHubRow(item)
        }
    }
}

@Composable
private fun SettingsHubRow(item: SettingsHubItem) {
    Surface(onClick = item.onClick, color = androidx.compose.ui.graphics.Color.Transparent) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(item.icon, contentDescription = null)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(item.title, fontWeight = FontWeight.Bold)
                Text(
                    item.description,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Icon(
                Icons.AutoMirrored.Rounded.ArrowForwardIos,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
