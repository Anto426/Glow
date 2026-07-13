package com.anto426.glo.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.anto426.glo.R
import com.anto426.glo.ui.component.card.GloStatusCard
import com.anto426.glo.ui.component.card.GloStatusMetric
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.anto426.glo.viewmodel.OtaViewModel

@Composable
fun OtaScreen(
    modifier: Modifier = Modifier,
    viewModel: OtaViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        GloStatusCard(
            title = stringResource(R.string.firmware_ota),
            statusText = stringResource(R.string.ota_not_verified),
            statusColor = MaterialTheme.colorScheme.error,
            icon = Icons.Rounded.SystemUpdate,
            metrics = listOf(
                GloStatusMetric(
                    stringResource(R.string.installed_version),
                    state.installedVersion ?: stringResource(R.string.not_available),
                ),
            ),
        )
    }
}
