package com.anto426.glo.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.anto426.glo.R
import com.anto426.glo.ui.component.card.GloActionButton
import com.anto426.glo.ui.component.card.GloCard
import com.anto426.glo.ui.component.card.GloCardAction
import com.anto426.glo.ui.component.card.GloCardActionStyle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.anto426.glo.viewmodel.DisplayPhase
import com.anto426.glo.viewmodel.DisplayFailure
import com.anto426.glo.viewmodel.DisplayTransferStage
import com.anto426.glo.viewmodel.DisplayViewModel

private data class DisplayMessage(
    val id: DisplayPhase,
    val phase: String,
    val text: String,
    val description: String,
)

@Composable
fun GreetingsScreen(
    onAccount: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DisplayViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val startupPhase = stringResource(R.string.phase_startup)
    val readyPhase = stringResource(R.string.phase_ready)
    val endPhase = stringResource(R.string.phase_end)
    val unavailableMessage = stringResource(R.string.not_available)
    val startupDescription = stringResource(R.string.startup_description)
    val readyDescription = stringResource(R.string.ready_description)
    val endDescription = stringResource(R.string.end_description)
    val messages = listOf(
        DisplayMessage(DisplayPhase.Startup, startupPhase, state.overrides[DisplayPhase.Startup] ?: unavailableMessage, startupDescription),
        DisplayMessage(DisplayPhase.Ready, readyPhase, state.overrides[DisplayPhase.Ready] ?: unavailableMessage, readyDescription),
        DisplayMessage(DisplayPhase.SessionEnd, endPhase, state.overrides[DisplayPhase.SessionEnd] ?: unavailableMessage, endDescription),
    )
    val selected = messages.first { it.id == state.selectedPhase }
    val displayError = state.error

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        GloCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = Color(0xFF101112),
            contentPadding = PaddingValues(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    modifier = Modifier.size(44.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                    contentColor = MaterialTheme.colorScheme.primary,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.TextFields, contentDescription = null)
                    }
                }
                Column {
                    Text(stringResource(R.string.display_preview), color = Color.White, fontWeight = FontWeight.Bold)
                    Text(selected.phase, color = Color.White.copy(alpha = 0.62f), style = MaterialTheme.typography.bodyMedium)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .background(Color.Black, RoundedCornerShape(22.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = state.customText,
                    color = MaterialTheme.colorScheme.primary,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 34.sp,
                    letterSpacing = 2.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Text(
            stringResource(R.string.device_messages),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        messages.forEach { message ->
            val isSelected = message.id == state.selectedPhase
            GloCard(
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isApplying,
                onClick = { viewModel.selectPhase(message.id) },
                border = if (isSelected) {
                    androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                } else {
                    null
                },
                contentPadding = PaddingValues(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(
                        modifier = Modifier.size(42.dp),
                        shape = CircleShape,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(if (isSelected) Icons.Rounded.Check else Icons.Rounded.Edit, contentDescription = null)
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(message.phase, fontWeight = FontWeight.Bold)
                        Text(
                            message.description,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Text(
                        message.text,
                        color = MaterialTheme.colorScheme.primary,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        GloCard(modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.customize_phase, selected.phase), fontWeight = FontWeight.Bold)
            Text(
                stringResource(R.string.display_char_limit, state.maxCodePoints),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedTextField(
                value = state.customText,
                onValueChange = viewModel::setCustomText,
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isApplying,
                singleLine = true,
                label = { Text(stringResource(R.string.message)) },
                supportingText = {
                    Text(
                        stringResource(
                            R.string.character_count,
                            state.codePointCount,
                            state.maxCodePoints,
                        ),
                    )
                },
            )
            GloActionButton(
                action = GloCardAction(
                    text = stringResource(R.string.save_to_device),
                    style = GloCardActionStyle.Primary,
                    onClick = viewModel::applyToDevice,
                    enabled = state.canApply,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            if (state.canSaveDraft) {
                GloActionButton(
                    action = GloCardAction(
                        text = stringResource(R.string.save_draft),
                        style = GloCardActionStyle.Secondary,
                        onClick = viewModel::saveDraft,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (state.needsCloudLogin || state.needsVaultPin) {
                GloActionButton(
                    action = GloCardAction(
                        text = stringResource(
                            if (state.needsVaultPin) R.string.complete_vault_access
                            else R.string.sign_in_to_apply,
                        ),
                        style = GloCardActionStyle.Secondary,
                        onClick = onAccount,
                        enabled = !state.isApplying,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (!state.isConnected) {
                Text(
                    stringResource(R.string.display_connect_to_save),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            } else if (state.isLoading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text(
                        stringResource(R.string.display_loading),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            } else if (state.isApplying) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text(
                        stringResource(state.transferStage.statusResource()),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (state.totalChunks > 0) {
                    Text(
                        stringResource(R.string.display_upload_progress, state.sentChunks, state.totalChunks),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            } else if (displayError != null) {
                Text(
                    stringResource(displayError.messageResource()),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
                if (displayError == DisplayFailure.DeviceCommunication) {
                    GloActionButton(
                        action = GloCardAction(
                            text = stringResource(R.string.retry),
                            style = GloCardActionStyle.Secondary,
                            onClick = viewModel::reload,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                val statusText = when {
                    state.appliedPhase == state.selectedPhase -> R.string.display_applied_success
                    state.locallySavedPhase == state.selectedPhase -> R.string.display_saved_locally
                    state.isSelectedPhasePending -> R.string.display_pending_sync
                    else -> R.string.display_secure_sync_info
                }
                Text(
                    stringResource(statusText),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Text(
                stringResource(R.string.display_cloud_privacy_notice),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }

        Spacer(Modifier.height(96.dp))
    }
}

private fun DisplayTransferStage.statusResource(): Int = when (this) {
    DisplayTransferStage.Idle -> R.string.display_preparing
    DisplayTransferStage.RequestingChallenge -> R.string.display_requesting_challenge
    DisplayTransferStage.RequestingSignature -> R.string.display_requesting_signature
    DisplayTransferStage.Uploading -> R.string.display_uploading
    DisplayTransferStage.Verifying -> R.string.display_verifying
    DisplayTransferStage.Confirming -> R.string.display_confirming
    DisplayTransferStage.Complete -> R.string.display_applied_success
}

private fun DisplayFailure.messageResource(): Int = when (this) {
    DisplayFailure.DeviceCommunication -> R.string.display_load_failed
    DisplayFailure.AuthenticationRequired -> R.string.display_login_required
    DisplayFailure.VaultPinRequired -> R.string.display_vault_required
    DisplayFailure.Network -> R.string.cloud_network_error
    DisplayFailure.Rejected -> R.string.display_text_rejected
    DisplayFailure.Service -> R.string.cloud_service_error
    DisplayFailure.UnsupportedDevice -> R.string.display_device_unsupported
    DisplayFailure.ConfirmationFailed -> R.string.display_confirmation_failed
}
