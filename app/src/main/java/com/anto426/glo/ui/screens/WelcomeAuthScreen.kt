package com.anto426.glo.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.anto426.glo.R
import com.anto426.glo.ui.component.OfficialLoginWebView
import com.anto426.glo.ui.component.VaultAccessContent
import com.anto426.glo.ui.component.card.GloActionButton
import com.anto426.glo.ui.component.card.GloCard
import com.anto426.glo.ui.component.card.GloCardAction
import com.anto426.glo.ui.component.card.GloCardActionStyle
import com.anto426.glo.viewmodel.CloudAuthUiError
import com.anto426.glo.viewmodel.WelcomeAuthViewModel

@Composable
fun WelcomeAuthScreen(
    onAuthenticated: () -> Unit,
    onContinueAsGuest: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WelcomeAuthViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val browserUrl = state.browserUrl

    if (browserUrl != null) {
        OfficialLoginWebView(
            url = browserUrl,
            onCallback = viewModel::completeBrowserLogin,
            onClose = viewModel::closeBrowser,
            modifier = modifier,
        )
        return
    }

    LaunchedEffect(state.isAuthenticated) {
        if (state.isAuthenticated) onAuthenticated()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(R.string.app_name),
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            stringResource(R.string.welcome_tagline),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))

        GloCard(modifier = Modifier.fillMaxWidth()) {
            if (state.needsVaultAccess) {
                VaultAccessContent(state = state, viewModel = viewModel)
            } else {
                Text(
                    stringResource(R.string.sign_in),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    stringResource(R.string.official_login_description),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                GloActionButton(
                    action = GloCardAction(
                        text = stringResource(R.string.sign_in_on_myglo),
                        onClick = { viewModel.openLogin() },
                        enabled = state.loginUrl != null && !state.isBusy,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                GloActionButton(
                    action = GloCardAction(
                        text = stringResource(R.string.create_account),
                        onClick = { viewModel.openLogin(createAccount = true) },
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

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                GloActionButton(
                    action = GloCardAction(
                        text = stringResource(R.string.continue_as_guest),
                        onClick = onContinueAsGuest,
                        style = GloCardActionStyle.Secondary,
                        enabled = !state.isBusy,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    stringResource(R.string.guest_data_notice),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (state.isBusy) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            }
            state.error?.let { error ->
                Text(
                    text = stringResource(error.messageResource()),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
                if (error == CloudAuthUiError.Configuration || error == CloudAuthUiError.Network) {
                    GloActionButton(
                        action = GloCardAction(
                            text = stringResource(R.string.retry),
                            onClick = viewModel::retryConfiguration,
                            style = GloCardActionStyle.Secondary,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            state.attemptsRemaining?.let { attempts ->
                Text(
                    stringResource(R.string.pin_attempts_remaining, attempts),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

private fun CloudAuthUiError.messageResource(): Int = when (this) {
    CloudAuthUiError.Network -> R.string.cloud_network_error
    CloudAuthUiError.Configuration -> R.string.cloud_configuration_error
    CloudAuthUiError.InvalidCallback -> R.string.login_callback_error
    CloudAuthUiError.InvalidPin -> R.string.vault_pin_error
    CloudAuthUiError.InvalidVaultSetup -> R.string.vault_setup_error
    CloudAuthUiError.Service -> R.string.cloud_service_error
}
