package com.anto426.glo.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.anto426.glo.R
import com.anto426.glo.ui.component.card.GloActionButton
import com.anto426.glo.ui.component.card.GloCardAction
import com.anto426.glo.ui.component.card.GloCardActionStyle
import com.anto426.glo.viewmodel.VaultAccessMode
import com.anto426.glo.viewmodel.WelcomeAuthUiState
import com.anto426.glo.viewmodel.WelcomeAuthViewModel

@Composable
fun VaultAccessContent(
    state: WelcomeAuthUiState,
    viewModel: WelcomeAuthViewModel,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (state.vaultAccessMode == VaultAccessMode.CreateVault) {
            Text(
                stringResource(R.string.vault_setup_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                stringResource(R.string.vault_setup_description),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            PinField(
                value = state.vaultPin,
                onValueChange = viewModel::setVaultPin,
                label = stringResource(R.string.choose_vault_pin),
                enabled = !state.isBusy,
            )
            PinField(
                value = state.vaultPinConfirmation,
                onValueChange = viewModel::setVaultPinConfirmation,
                label = stringResource(R.string.confirm_vault_pin),
                enabled = !state.isBusy,
            )
            if (state.vaultPinConfirmation.length == 4 &&
                state.vaultPin != state.vaultPinConfirmation
            ) {
                Text(
                    stringResource(R.string.vault_pin_mismatch),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Text(
                stringResource(R.string.security_question),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            state.vaultQuestionIds.forEach { questionId ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !state.isBusy) {
                            viewModel.setSecurityQuestion(questionId)
                        }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = state.securityQuestionId == questionId,
                        onClick = { viewModel.setSecurityQuestion(questionId) },
                        enabled = !state.isBusy,
                    )
                    Text(
                        text = vaultQuestionLabel(questionId),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            OutlinedTextField(
                value = state.securityAnswer,
                onValueChange = viewModel::setSecurityAnswer,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.security_answer)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                enabled = !state.isBusy,
            )
            Text(
                stringResource(R.string.security_answer_privacy_notice),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
            GloActionButton(
                action = GloCardAction(
                    text = stringResource(R.string.create_secure_vault),
                    onClick = viewModel::createVault,
                    enabled = state.canCreateVault,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            Text(
                stringResource(R.string.vault_pin_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                stringResource(R.string.vault_pin_description),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            PinField(
                value = state.vaultPin,
                onValueChange = viewModel::setVaultPin,
                label = stringResource(R.string.vault_pin),
                enabled = !state.isBusy,
            )
            GloActionButton(
                action = GloCardAction(
                    text = stringResource(R.string.verify_pin),
                    onClick = viewModel::submitVaultPin,
                    enabled = state.canSubmitPin,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        GloActionButton(
            action = GloCardAction(
                text = stringResource(R.string.use_another_account),
                onClick = viewModel::signOut,
                style = GloCardActionStyle.Secondary,
                enabled = !state.isBusy,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun PinField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    enabled: Boolean,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        enabled = enabled,
    )
}

@Composable
private fun vaultQuestionLabel(questionId: String): String = when (questionId) {
    "VAULT_STEP_QUESTION_1" -> stringResource(R.string.vault_question_1)
    "VAULT_STEP_QUESTION_2" -> stringResource(R.string.vault_question_2)
    "VAULT_STEP_QUESTION_3" -> stringResource(R.string.vault_question_3)
    "VAULT_STEP_QUESTION_4" -> stringResource(R.string.vault_question_4)
    else -> questionId
}
