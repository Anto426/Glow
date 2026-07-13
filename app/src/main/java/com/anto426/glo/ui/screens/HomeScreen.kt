package com.anto426.glo.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationSearching
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anto426.glo.R
import com.anto426.glo.ui.component.card.GloCard
import com.anto426.glo.ui.component.card.GloCardAction
import com.anto426.glo.ui.component.card.GloCardActionStyle
import com.anto426.glo.ui.component.card.GloStatusCard
import com.anto426.glo.ui.component.card.GloStatusMetric
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.anto426.glo.viewmodel.HomeViewModel
import com.anto426.glo.viewmodel.HomeUiState
import com.anto426.glo.viewmodel.HomeOperationStatus

data class DeviceColorOption(
    val name: String,
    val color: Color,
    @DrawableRes val drawableRes: Int,
)

private val DetectedDevice = DeviceColorOption(
    name = "",
    color = Color(0xFF707070),
    drawableRes = R.drawable.device_black,
)

@Composable
fun HomeScreen(
    hasPairedDevice: Boolean,
    onFindDevice: () -> Unit,
    onDisplay: () -> Unit,
    onSessions: () -> Unit,
    onDeviceSettings: () -> Unit,
    onFirmware: () -> Unit,
    onPairDevice: () -> Unit,
    onAccount: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel(),
) {
    if (!hasPairedDevice) {
        UnpairedHome(
            onPairDevice = onPairDevice,
            onAccount = onAccount,
            modifier = modifier,
        )
        return
    }

    val state by viewModel.state.collectAsStateWithLifecycle()
    val selectedDevice = DetectedDevice
    val controlsEnabled = state.isConnected && !state.isBusy

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        DeviceOverviewCard(
            selectedDevice = selectedDevice,
            state = state,
        )

        Text(
            text = stringResource(R.string.device_controls),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        GloStatusCard(
            title = stringResource(R.string.device_lock),
            statusText = stringResource(if (state.isLocked) R.string.locked else R.string.unlocked),
            statusColor = if (state.isLocked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
            icon = if (state.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
            primaryAction = if (controlsEnabled) {
                GloCardAction(
                    text = stringResource(if (state.isLocked) R.string.unlock else R.string.lock),
                    style = if (state.isLocked) GloCardActionStyle.Primary else GloCardActionStyle.Secondary,
                    onClick = viewModel::toggleLock,
                )
            } else {
                null
            },
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            GloStatusCard(
                title = stringResource(R.string.heating_mode),
                statusText = stringResource(if (state.boostEnabled) R.string.boost else R.string.standard),
                statusColor = if (state.boostEnabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                icon = Icons.Rounded.Whatshot,
                primaryAction = if (controlsEnabled) {
                    GloCardAction(
                        text = stringResource(if (state.boostEnabled) R.string.use_standard else R.string.enable_boost),
                        style = GloCardActionStyle.Secondary,
                        onClick = viewModel::toggleBoost,
                    )
                } else {
                    null
                },
            )
            Text(
                text = stringResource(R.string.heating_mode_next_session),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }

        HomeOperationFeedback(state)

        Text(
            text = stringResource(R.string.quick_actions),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            QuickActionCard(
                title = stringResource(R.string.find_my_glo),
                icon = Icons.Rounded.LocationSearching,
                accent = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
                onClick = onFindDevice,
            )
            QuickActionCard(
                title = stringResource(R.string.title_display),
                icon = Icons.Rounded.TextFields,
                accent = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
                onClick = onDisplay,
            )
        }

        GloCard(
            onClick = onSessions,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                        Icon(Icons.Rounded.History, contentDescription = null)
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.my_sessions), fontWeight = FontWeight.Bold)
                    Text(
                        stringResource(R.string.my_sessions_summary),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        GloCard(
            onClick = onDeviceSettings,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                        Icon(Icons.Rounded.Settings, contentDescription = null)
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.device_settings), fontWeight = FontWeight.Bold)
                    Text(
                        stringResource(R.string.device_settings_summary),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        GloStatusCard(
            title = stringResource(R.string.device_firmware),
            statusText = state.firmwareVersion?.let {
                stringResource(R.string.firmware_current_format, it)
            } ?: stringResource(R.string.not_available),
            statusColor = MaterialTheme.colorScheme.primary,
            icon = Icons.Rounded.SystemUpdate,
            primaryAction = GloCardAction(
                text = stringResource(R.string.open),
                style = GloCardActionStyle.Secondary,
                onClick = onFirmware,
            ),
        )

        Spacer(Modifier.height(96.dp))
    }
}

@Composable
private fun HomeOperationFeedback(state: HomeUiState) {
    val isError = state.error != null
    val message = when {
        state.isBusy -> stringResource(R.string.applying_device_setting)
        isError -> stringResource(R.string.device_setting_failed)
        state.operationStatus == HomeOperationStatus.STANDARD_APPLIED ->
            stringResource(R.string.standard_next_session_applied)
        state.operationStatus == HomeOperationStatus.BOOST_APPLIED ->
            stringResource(R.string.boost_next_session_applied)
        !state.isConnected -> stringResource(R.string.device_controls_require_connection)
        else -> null
    } ?: return

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isError) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        contentColor = if (isError) {
            MaterialTheme.colorScheme.onErrorContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun UnpairedHome(
    onPairDevice: () -> Unit,
    onAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        GloStatusCard(
            title = stringResource(R.string.no_device),
            statusText = stringResource(R.string.ready_to_configure),
            statusColor = MaterialTheme.colorScheme.onSurfaceVariant,
            icon = Icons.Rounded.Bluetooth,
            metrics = listOf(
                GloStatusMetric(stringResource(R.string.pairing), stringResource(R.string.turn_on_nearby)),
            ),
            primaryAction = GloCardAction(
                text = stringResource(R.string.pair_device),
                style = GloCardActionStyle.Primary,
                onClick = onPairDevice,
            ),
        )

        GloCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = onAccount,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                        Icon(Icons.Rounded.Settings, contentDescription = null)
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.access_account), fontWeight = FontWeight.Bold)
                    Text(
                        stringResource(R.string.account_available_without_device),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        Text(
            stringResource(R.string.configure_before_pairing),
            modifier = Modifier.padding(horizontal = 8.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(96.dp))
    }
}

@Composable
private fun DeviceOverviewCard(
    selectedDevice: DeviceColorOption,
    state: HomeUiState,
) {
    GloCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(122.dp)
                    .height(230.dp)
                    .background(
                        color = selectedDevice.color.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(28.dp),
                    )
                    .padding(8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(selectedDevice.drawableRes),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(14.dp)
                        .background(if (state.isConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error, CircleShape),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            state.deviceName ?: stringResource(R.string.device),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            stringResource(if (state.isConnected) R.string.connected else R.string.offline),
                            color = if (state.isConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.rename), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.BatteryFull, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        state.batteryPercent?.let { stringResource(R.string.percentage, it) }
                            ?: stringResource(R.string.not_available),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                state.remainingSessions?.let { remaining ->
                    Text(
                        stringResource(R.string.remaining_sessions_count, remaining),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    GloCard(
        onClick = onClick,
        modifier = modifier.height(126.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .background(accent.copy(alpha = 0.15f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = accent)
        }
        Text(
            text = title,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            lineHeight = 16.sp,
        )
    }
}
