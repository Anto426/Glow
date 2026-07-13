package com.anto426.glo.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.anto426.glo.GlowApplication
import com.anto426.glo.sdk.api.cloud.GloCloudAuthState
import com.anto426.glo.sdk.api.cloud.GloCloudError
import com.anto426.glo.sdk.api.cloud.GloCloudResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val VAULT_PIN_LENGTH = 4
private const val MAX_SECURITY_ANSWER_LENGTH = 128

enum class CloudAuthUiError {
    Network,
    Configuration,
    InvalidCallback,
    InvalidPin,
    InvalidVaultSetup,
    Service,
}

enum class VaultAccessMode {
    ExistingPin,
    CreateVault,
}

data class WelcomeAuthUiState(
    val authState: GloCloudAuthState = GloCloudAuthState.SignedOut,
    val loginUrl: String? = null,
    val signUpUrl: String? = null,
    val browserUrl: String? = null,
    val vaultPin: String = "",
    val vaultPinConfirmation: String = "",
    val vaultAccessMode: VaultAccessMode = VaultAccessMode.ExistingPin,
    val vaultQuestionIds: List<String> = emptyList(),
    val securityQuestionId: String = "",
    val securityAnswer: String = "",
    val isBusy: Boolean = false,
    val error: CloudAuthUiError? = null,
    val attemptsRemaining: Int? = null,
) {
    val isAuthenticated: Boolean
        get() = authState == GloCloudAuthState.Authenticated

    val needsVaultPin: Boolean
        get() = authState == GloCloudAuthState.VaultPinRequired

    val needsVaultSetup: Boolean
        get() = authState == GloCloudAuthState.VaultSetupRequired

    val needsVaultAccess: Boolean
        get() = needsVaultPin || needsVaultSetup

    val canSubmitPin: Boolean
        get() = vaultPin.length == VAULT_PIN_LENGTH && !isBusy

    val canCreateVault: Boolean
        get() = authState == GloCloudAuthState.VaultSetupRequired &&
            vaultAccessMode == VaultAccessMode.CreateVault &&
            vaultPin.length == VAULT_PIN_LENGTH && vaultPin == vaultPinConfirmation &&
            securityQuestionId.isNotBlank() && securityAnswer.isNotBlank() && !isBusy

    override fun toString(): String = "WelcomeAuthUiState(redacted)"
}

class WelcomeAuthViewModel(application: Application) : AndroidViewModel(application) {
    private val cloud = (application as GlowApplication).cloudClient
    private val _state = MutableStateFlow(WelcomeAuthUiState(authState = cloud.authState.value))
    val state: StateFlow<WelcomeAuthUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            cloud.authState.collect { authState ->
                _state.update { current ->
                    when (authState) {
                        GloCloudAuthState.VaultPinRequired -> current.copy(
                            authState = authState,
                            vaultAccessMode = VaultAccessMode.ExistingPin,
                            vaultPin = "",
                            vaultPinConfirmation = "",
                            securityAnswer = "",
                        )
                        GloCloudAuthState.VaultSetupRequired -> current.copy(
                            authState = authState,
                            vaultAccessMode = VaultAccessMode.CreateVault,
                            vaultPin = "",
                            vaultPinConfirmation = "",
                            securityQuestionId = current.securityQuestionId.ifBlank {
                                current.vaultQuestionIds.firstOrNull().orEmpty()
                            },
                            securityAnswer = "",
                        )
                        GloCloudAuthState.SignedOut,
                        GloCloudAuthState.Authenticated,
                        -> current.copy(
                            authState = authState,
                            vaultPin = "",
                            vaultPinConfirmation = "",
                            vaultAccessMode = VaultAccessMode.ExistingPin,
                            securityAnswer = "",
                        )
                    }
                }
            }
        }
        loadConfiguration()
    }

    fun openLogin(createAccount: Boolean = false) {
        val current = _state.value
        val url = if (createAccount) current.signUpUrl else current.loginUrl
        if (url != null) {
            _state.update { it.copy(browserUrl = url, error = null) }
        } else {
            loadConfiguration(openWhenReady = if (createAccount) BrowserTarget.SignUp else BrowserTarget.Login)
        }
    }

    fun closeBrowser() {
        _state.update { it.copy(browserUrl = null) }
    }

    /** The callback is passed directly to the cloud boundary and is never retained in UI state. */
    fun completeBrowserLogin(callbackUrl: String) {
        if (_state.value.isBusy) return
        _state.update { it.copy(browserUrl = null, isBusy = true, error = null) }
        viewModelScope.launch {
            when (val result = cloud.completeWebLogin(callbackUrl)) {
                is GloCloudResult.Success -> _state.update {
                    it.copy(
                        isBusy = false,
                        vaultPin = "",
                        vaultPinConfirmation = "",
                        vaultAccessMode = if (
                            cloud.authState.value == GloCloudAuthState.VaultSetupRequired
                        ) VaultAccessMode.CreateVault else VaultAccessMode.ExistingPin,
                        securityAnswer = "",
                        error = null,
                    )
                }
                is GloCloudResult.Failure -> _state.update {
                    it.copy(
                        isBusy = false,
                        vaultPin = "",
                        vaultPinConfirmation = "",
                        securityAnswer = "",
                        error = result.error.toUiError(),
                    )
                }
            }
        }
    }

    fun setVaultPin(value: String) {
        _state.update {
            it.copy(
                vaultPin = value.filter(Char::isDigit).take(VAULT_PIN_LENGTH),
                error = null,
                attemptsRemaining = null,
            )
        }
    }

    fun setVaultPinConfirmation(value: String) {
        _state.update {
            it.copy(
                vaultPinConfirmation = value.filter(Char::isDigit).take(VAULT_PIN_LENGTH),
                error = null,
            )
        }
    }

    fun setSecurityQuestion(questionId: String) {
        _state.update { current ->
            if (questionId !in current.vaultQuestionIds) current
            else current.copy(securityQuestionId = questionId, error = null)
        }
    }

    fun setSecurityAnswer(value: String) {
        _state.update { it.copy(securityAnswer = value.take(MAX_SECURITY_ANSWER_LENGTH), error = null) }
    }

    fun submitVaultPin() {
        val pin = _state.value.vaultPin
        if (!_state.value.canSubmitPin) return
        _state.update { it.copy(isBusy = true, error = null, attemptsRemaining = null) }
        viewModelScope.launch {
            when (val result = cloud.validateVaultPin(pin)) {
                is GloCloudResult.Success -> _state.update {
                    it.copy(isBusy = false, vaultPin = "", error = null)
                }
                is GloCloudResult.Failure -> _state.update {
                    val attempts = (result.error as? GloCloudError.InvalidVaultPin)?.attemptsRemaining
                    it.copy(
                        isBusy = false,
                        vaultPin = "",
                        error = result.error.toUiError(),
                        attemptsRemaining = attempts,
                    )
                }
            }
        }
    }

    fun createVault() {
        val snapshot = _state.value
        if (!snapshot.canCreateVault) return
        val pin = snapshot.vaultPin
        val questionId = snapshot.securityQuestionId
        val answer = snapshot.securityAnswer
        _state.update {
            it.copy(
                isBusy = true,
                vaultPin = "",
                vaultPinConfirmation = "",
                securityAnswer = "",
                error = null,
                attemptsRemaining = null,
            )
        }
        viewModelScope.launch {
            when (val result = cloud.createVault(pin, questionId, answer)) {
                is GloCloudResult.Success -> _state.update {
                    it.copy(
                        isBusy = false,
                        vaultAccessMode = VaultAccessMode.ExistingPin,
                        error = null,
                    )
                }
                is GloCloudResult.Failure -> _state.update {
                    it.copy(isBusy = false, error = result.error.toUiError())
                }
            }
        }
    }

    fun signOut() {
        _state.update {
            it.copy(
                isBusy = true,
                vaultPin = "",
                vaultPinConfirmation = "",
                securityAnswer = "",
                error = null,
            )
        }
        viewModelScope.launch {
            cloud.signOut()
            _state.update {
                it.copy(
                    isBusy = false,
                    browserUrl = null,
                    vaultPin = "",
                    vaultPinConfirmation = "",
                    vaultAccessMode = VaultAccessMode.ExistingPin,
                    securityAnswer = "",
                    error = null,
                )
            }
        }
    }

    fun retryConfiguration() {
        loadConfiguration()
    }

    fun clearError() {
        _state.update { it.copy(error = null, attemptsRemaining = null) }
    }

    private fun loadConfiguration(openWhenReady: BrowserTarget? = null) {
        if (_state.value.isBusy) return
        _state.update { it.copy(isBusy = true, error = null) }
        viewModelScope.launch {
            when (val result = cloud.loadTenantConfiguration()) {
                is GloCloudResult.Success -> {
                    val browserUrl = when (openWhenReady) {
                        BrowserTarget.Login -> result.value.loginUrl
                        BrowserTarget.SignUp -> result.value.signUpUrl
                        null -> null
                    }
                    _state.update {
                        it.copy(
                            loginUrl = result.value.loginUrl,
                            signUpUrl = result.value.signUpUrl,
                            browserUrl = browserUrl,
                            vaultQuestionIds = result.value.vaultQuestionIds,
                            securityQuestionId = it.securityQuestionId.takeIf { question ->
                                question in result.value.vaultQuestionIds
                            } ?: result.value.vaultQuestionIds.firstOrNull().orEmpty(),
                            isBusy = false,
                            error = null,
                        )
                    }
                }
                is GloCloudResult.Failure -> _state.update {
                    it.copy(isBusy = false, error = result.error.toUiError())
                }
            }
        }
    }

    private enum class BrowserTarget { Login, SignUp }

}

private fun GloCloudError.toUiError(): CloudAuthUiError = when (this) {
    GloCloudError.NetworkUnavailable -> CloudAuthUiError.Network
    GloCloudError.ConfigurationUnavailable -> CloudAuthUiError.Configuration
    GloCloudError.InvalidLoginCallback -> CloudAuthUiError.InvalidCallback
    is GloCloudError.InvalidVaultPin -> CloudAuthUiError.InvalidPin
    GloCloudError.InvalidVaultSetup -> CloudAuthUiError.InvalidVaultSetup
    else -> CloudAuthUiError.Service
}
