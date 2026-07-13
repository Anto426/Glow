package com.anto426.glo.ui.screens


import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.anto426.glo.R
import com.anto426.glo.ui.component.card.GloActionButton
import com.anto426.glo.ui.component.OfficialLoginWebView
import com.anto426.glo.ui.component.VaultAccessContent
import com.anto426.glo.ui.component.card.GloCard
import com.anto426.glo.ui.component.card.GloCardAction
import com.anto426.glo.ui.component.card.GloCardActionStyle
import com.anto426.glo.ui.component.card.GloStatusCard
import com.anto426.glo.ui.component.card.GloStatusMetric
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.anto426.glo.viewmodel.WelcomeAuthViewModel
import com.anto426.glo.viewmodel.DeviceSettingsViewModel
import com.anto426.glo.viewmodel.LanguageViewModel
import com.anto426.glo.viewmodel.ManageDevicesViewModel

@Composable
fun LanguageScreen(
    modifier: Modifier = Modifier,
    viewModel: LanguageViewModel = viewModel(),
) {
    val selectedLanguage by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val languages = listOf(
        "it" to stringResource(R.string.italian),
        "en" to stringResource(R.string.english),
    )
    DetailColumn(modifier) {
        Text(stringResource(R.string.app_language), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        languages.forEach { (languageCode, languageLabel) ->
            GloCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { viewModel.selectLanguage(languageCode) },
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(languageLabel, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                    if (languageCode == selectedLanguage) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
fun ManageDevicesScreen(
    modifier: Modifier = Modifier,
    viewModel: ManageDevicesViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { permissions ->
        viewModel.refreshPermissions()
        if (permissions.values.all { it }) viewModel.startScan()
    }
    val startScan = {
        if (state.missingPermissions.isEmpty()) {
            viewModel.startScan()
        } else {
            permissionLauncher.launch(state.missingPermissions.toTypedArray())
        }
    }

    DetailColumn(modifier) {
        val activeDevice = state.activeDevice
        if (activeDevice != null) {
            val snapshot = state.snapshot
            val info = snapshot?.info
            val title = activeDevice.name?.takeIf(String::isNotBlank)
                ?: listOfNotNull(activeDevice.model.productName, info?.serialNumber?.takeLast(4))
                    .joinToString(" ")
            GloStatusCard(
                title = title,
                statusText = stringResource(R.string.connected),
                statusColor = MaterialTheme.colorScheme.primary,
                icon = Icons.Rounded.Bluetooth,
                metrics = listOf(
                    GloStatusMetric(stringResource(R.string.model), activeDevice.model.productName),
                    GloStatusMetric(
                        stringResource(R.string.battery),
                        snapshot?.battery?.levelPercent?.let { stringResource(R.string.percentage, it) }
                            ?: stringResource(R.string.not_available),
                    ),
                    GloStatusMetric(
                        stringResource(R.string.firmware),
                        info?.firmwareVersion ?: stringResource(R.string.not_available),
                    ),
                ),
                primaryAction = GloCardAction(
                    stringResource(R.string.disconnect),
                    viewModel::disconnect,
                    style = GloCardActionStyle.Secondary,
                ),
            )
        } else {
            if (state.pairedDevices.isNotEmpty()) {
                Text(
                    stringResource(R.string.paired_devices),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                state.pairedDevices.forEach { device ->
                    DeviceConnectionCard(
                        title = device.name?.takeIf(String::isNotBlank) ?: device.model.productName,
                        supportingText = stringResource(
                            R.string.paired_device_summary,
                            device.model.productName,
                        ),
                        isConnecting = state.connectingDeviceId == device.id,
                        isConnectionInProgress = state.isConnecting,
                        onConnect = { viewModel.connect(device.id) },
                    )
                }
            }

            GloCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Surface(
                        modifier = Modifier.size(48.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Add, contentDescription = null) } }
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(
                                if (state.pairedDevices.isEmpty()) R.string.pair_your_device
                                else R.string.add_another_device,
                            ),
                            fontWeight = FontWeight.Bold,
                        )
                        Text(stringResource(R.string.enable_bluetooth), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                GloActionButton(
                    action = GloCardAction(
                        stringResource(if (state.isScanning) R.string.scanning else R.string.search_devices),
                        startScan,
                        style = GloCardActionStyle.Primary,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            val pairedIds = state.pairedDevices.mapTo(mutableSetOf()) { it.id }
            val nearbyDevices = state.devices.filterNot { it.id in pairedIds }
            if (nearbyDevices.isNotEmpty()) {
                Text(
                    stringResource(R.string.nearby_devices),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                nearbyDevices.forEach { device ->
                    DeviceConnectionCard(
                        title = device.name?.takeIf(String::isNotBlank) ?: device.model.productName,
                        supportingText = stringResource(
                            R.string.device_signal_format,
                            device.model.productName,
                            device.rssi,
                        ),
                        isConnecting = state.connectingDeviceId == device.id,
                        isConnectionInProgress = state.isConnecting,
                        onConnect = { viewModel.connect(device.id) },
                    )
                }
            }

            state.error?.let { error ->
                Text(
                    text = error.toString(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun DeviceConnectionCard(
    title: String,
    supportingText: String,
    isConnecting: Boolean,
    isConnectionInProgress: Boolean,
    onConnect: () -> Unit,
) {
    GloCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                Icons.Rounded.Bluetooth,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold)
                Text(
                    supportingText,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        GloActionButton(
            action = GloCardAction(
                stringResource(if (isConnecting) R.string.connecting else R.string.connect_device),
                { if (!isConnectionInProgress) onConnect() },
                style = GloCardActionStyle.Secondary,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun AccountScreen(
    modifier: Modifier = Modifier,
    viewModel: WelcomeAuthViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    state.browserUrl?.let { browserUrl ->
        OfficialLoginWebView(
            url = browserUrl,
            onCallback = viewModel::completeBrowserLogin,
            onClose = viewModel::closeBrowser,
            modifier = modifier,
        )
        return
    }
    DetailColumn(modifier) {
        if (state.isAuthenticated) {
            GloCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Surface(
                        modifier = Modifier.size(58.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Person, contentDescription = null) } }
                    Column {
                        Text(stringResource(R.string.your_account), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.myglo_account_connected), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            GloCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.Email, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(stringResource(R.string.official_myglo_account), fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.account_data_protected), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            GloActionButton(
                action = GloCardAction(
                    stringResource(R.string.sign_out),
                    viewModel::signOut,
                    style = GloCardActionStyle.Secondary,
                    enabled = !state.isBusy,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        } else if (state.needsVaultAccess) {
            GloCard(modifier = Modifier.fillMaxWidth()) {
                VaultAccessContent(state = state, viewModel = viewModel)
            }
        } else {
            GloCard(modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.sign_in_to_myglo), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                Text(
                    stringResource(R.string.official_login_description),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                GloActionButton(
                    action = GloCardAction(
                        stringResource(R.string.sign_in_on_myglo),
                        { viewModel.openLogin() },
                        enabled = state.loginUrl != null && !state.isBusy,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                GloActionButton(
                    action = GloCardAction(
                        stringResource(R.string.create_account),
                        { viewModel.openLogin(createAccount = true) },
                        style = GloCardActionStyle.Secondary,
                        enabled = state.signUpUrl != null && !state.isBusy,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    stringResource(R.string.credentials_official_page_notice),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        if (state.isBusy) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
        }
        state.error?.let {
            Text(stringResource(R.string.account_auth_error), color = MaterialTheme.colorScheme.error)
        }
        state.attemptsRemaining?.let { attempts ->
            Text(
                stringResource(R.string.pin_attempts_remaining, attempts),
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
fun AppInfoScreen(modifier: Modifier = Modifier) {
    DetailColumn(modifier) {
        GloCard(modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
            Text(stringResource(R.string.version_name), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text(
                stringResource(R.string.app_description),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        listOf(
            stringResource(R.string.open_source_licenses),
            stringResource(R.string.privacy_policy),
            stringResource(R.string.terms_of_use),
        ).forEach { label ->
            GloCard(modifier = Modifier.fillMaxWidth(), onClick = {}) { Text(label, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
fun DeviceSettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: DeviceSettingsViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    DetailColumn(modifier) {
        GloCard(modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.smart_features), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            DeviceSwitch(stringResource(R.string.auto_start), stringResource(R.string.auto_start_summary), state.autoStart, viewModel::setAutoStart, state.isAvailable && !state.isBusy)
            DeviceSwitch(stringResource(R.string.auto_stop), stringResource(R.string.auto_stop_summary), state.autoStop, viewModel::setAutoStop, state.isAvailable && !state.isBusy)
            DeviceSwitch(stringResource(R.string.session_end_warning), stringResource(R.string.session_end_warning_summary), state.endWarning, viewModel::setEndWarning, state.isAvailable && !state.isBusy)
        }
        GloCard(modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.display_brightness), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Slider(
                value = state.brightness,
                onValueChange = viewModel::setBrightness,
                onValueChangeFinished = viewModel::commitBrightness,
                valueRange = 0f..100f,
                enabled = state.isAvailable && !state.isBusy,
            )
            Text(
                if (state.isAvailable) stringResource(R.string.percentage, state.brightness.toInt())
                else stringResource(R.string.not_available),
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun DeviceSwitch(
    title: String,
    description: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}

@Composable
private fun DetailColumn(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        content()
        Spacer(Modifier.height(32.dp))
    }
}
