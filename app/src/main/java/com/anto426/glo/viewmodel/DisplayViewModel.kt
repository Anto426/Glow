package com.anto426.glo.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.anto426.glo.GlowApplication
import com.anto426.glo.data.display.DisplayMessageRepository
import com.anto426.glo.sdk.api.GloDeviceSession
import com.anto426.glo.sdk.api.cloud.CustomGreetingFrame
import com.anto426.glo.sdk.api.cloud.CustomGreetingRequest
import com.anto426.glo.sdk.api.cloud.GloCloudAuthState
import com.anto426.glo.sdk.api.cloud.GloCloudError
import com.anto426.glo.sdk.api.cloud.GloCloudResult
import com.anto426.glo.sdk.model.DeviceId
import com.anto426.glo.sdk.model.DeviceInfo
import com.anto426.glo.sdk.model.DeviceModel
import com.anto426.glo.sdk.model.DisplaySlot
import com.anto426.glo.sdk.model.DisplayUploadProgress
import com.anto426.glo.sdk.model.GloResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class DisplayPhase {
    Startup,
    Ready,
    SessionEnd,
}

enum class DisplayTransferStage {
    Idle,
    RequestingChallenge,
    RequestingSignature,
    Uploading,
    Verifying,
    Confirming,
    Complete,
}

enum class DisplayFailure {
    DeviceCommunication,
    AuthenticationRequired,
    VaultPinRequired,
    Network,
    Rejected,
    Service,
    UnsupportedDevice,
    ConfirmationFailed,
}

data class DisplayUiState(
    val selectedPhase: DisplayPhase = DisplayPhase.Startup,
    val customText: String = "",
    val overrides: Map<DisplayPhase, String> = emptyMap(),
    val maxCodePoints: Int = DEFAULT_DISPLAY_TEXT_LIMIT,
    val isConnected: Boolean = false,
    val hasLoadedDeviceConfiguration: Boolean = false,
    val isDirty: Boolean = false,
    val isLoading: Boolean = false,
    val pendingPhases: Set<DisplayPhase> = emptySet(),
    val locallySavedPhase: DisplayPhase? = null,
    val appliedPhase: DisplayPhase? = null,
    val cloudAuthState: GloCloudAuthState = GloCloudAuthState.SignedOut,
    val transferStage: DisplayTransferStage = DisplayTransferStage.Idle,
    val sentChunks: Int = 0,
    val totalChunks: Int = 0,
    val isApplying: Boolean = false,
    val error: DisplayFailure? = null,
) {
    val codePointCount: Int
        get() = customText.codePointCount()

    val hasPendingChange: Boolean
        get() = isDirty || selectedPhase in pendingPhases

    val canSaveDraft: Boolean
        get() = isConnected && isDirty && !isLoading && !isApplying

    val canApply: Boolean
        get() = isConnected && hasLoadedDeviceConfiguration && hasPendingChange &&
            !isLoading && !isApplying &&
            cloudAuthState == GloCloudAuthState.Authenticated

    val needsCloudLogin: Boolean
        get() = cloudAuthState == GloCloudAuthState.SignedOut

    val needsVaultPin: Boolean
        get() = cloudAuthState == GloCloudAuthState.VaultPinRequired ||
            cloudAuthState == GloCloudAuthState.VaultSetupRequired

    val isSelectedPhasePending: Boolean
        get() = selectedPhase in pendingPhases

    override fun toString(): String = "DisplayUiState(redacted)"
}

class DisplayViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as GlowApplication
    private val manager = app.deviceManager
    private val cloud = app.cloudClient
    private val repository: DisplayMessageRepository = app.displayMessageRepository
    private val _state = MutableStateFlow(DisplayUiState(cloudAuthState = cloud.authState.value))
    val state: StateFlow<DisplayUiState> = _state.asStateFlow()
    private var currentSession: GloDeviceSession? = null
    private var currentDeviceId: DeviceId? = null
    private var currentDeviceType: String? = null

    init {
        viewModelScope.launch {
            cloud.authState.collect { authState ->
                _state.update { it.copy(cloudAuthState = authState) }
            }
        }
        viewModelScope.launch {
            cloud.tenantConfiguration.collect { configuration ->
                val deviceType = currentDeviceType ?: return@collect
                val limit = configuration?.greetingLimit(deviceType) ?: DEFAULT_DISPLAY_TEXT_LIMIT
                _state.update { current ->
                    val limited = current.customText.takeCodePoints(limit)
                    current.copy(
                        maxCodePoints = limit,
                        customText = limited,
                        isDirty = limited != current.overrides[current.selectedPhase].orEmpty(),
                    )
                }
            }
        }
        viewModelScope.launch {
            manager.activeSession.collectLatest { session ->
                currentSession = session
                currentDeviceId = session?.device?.id
                currentDeviceType = session?.device?.model?.officialCloudProfile()
                if (session == null) {
                    _state.value = DisplayUiState(cloudAuthState = cloud.authState.value)
                } else {
                    val limit = currentDeviceType?.let { cloud.tenantConfiguration.value?.greetingLimit(it) }
                        ?: DEFAULT_DISPLAY_TEXT_LIMIT
                    _state.update { it.copy(maxCodePoints = limit) }
                    loadConfiguration(session)
                }
            }
        }
    }

    fun selectPhase(phase: DisplayPhase) {
        _state.update {
            if (it.isApplying) return@update it
            it.copy(
                selectedPhase = phase,
                customText = it.overrides[phase].orEmpty(),
                isDirty = false,
                locallySavedPhase = null,
                appliedPhase = null,
                transferStage = DisplayTransferStage.Idle,
                error = null,
            )
        }
    }

    fun setCustomText(value: String) {
        _state.update {
            if (it.isApplying) return@update it
            val limited = value.takeCodePoints(it.maxCodePoints)
            it.copy(
                customText = limited,
                isDirty = limited != it.overrides[it.selectedPhase].orEmpty(),
                locallySavedPhase = null,
                appliedPhase = null,
                transferStage = DisplayTransferStage.Idle,
                error = null,
            )
        }
    }

    fun saveDraft() {
        val deviceId = currentDeviceId ?: return
        val snapshot = _state.value
        if (!snapshot.canSaveDraft) return
        repository.saveDraft(deviceId, snapshot.selectedPhase.toDisplaySlot(), snapshot.customText)
        _state.update { current ->
            current.copy(
                overrides = current.overrides + (current.selectedPhase to current.customText),
                pendingPhases = current.pendingPhases + current.selectedPhase,
                locallySavedPhase = current.selectedPhase,
                appliedPhase = null,
                isDirty = false,
                error = null,
            )
        }
    }

    fun applyToDevice() {
        val session = currentSession ?: return
        val initial = _state.value
        val authFailure = when (initial.cloudAuthState) {
            GloCloudAuthState.SignedOut -> DisplayFailure.AuthenticationRequired
            GloCloudAuthState.VaultPinRequired -> DisplayFailure.VaultPinRequired
            GloCloudAuthState.VaultSetupRequired -> DisplayFailure.VaultPinRequired
            GloCloudAuthState.Authenticated -> null
        }
        if (authFailure != null) {
            _state.update { it.copy(error = authFailure) }
            return
        }
        if (!initial.canApply) return

        val phase = initial.selectedPhase
        val text = initial.customText
        val deviceId = session.device.id
        repository.saveDraft(deviceId, phase.toDisplaySlot(), text)
        val messages = initial.overrides + (phase to text)
        _state.update {
            it.copy(
                overrides = messages,
                pendingPhases = it.pendingPhases + phase,
                locallySavedPhase = phase,
                appliedPhase = null,
                isDirty = false,
                isApplying = true,
                transferStage = DisplayTransferStage.RequestingChallenge,
                sentChunks = 0,
                totalChunks = 0,
                error = null,
            )
        }

        viewModelScope.launch {
            val info = readDeviceInfo(session) ?: return@launch fail(DisplayFailure.DeviceCommunication)
            val deviceType = session.device.model.officialCloudProfile()
                ?: return@launch fail(DisplayFailure.UnsupportedDevice)

            val challenge = when (val result = session.requestDisplayChallenge()) {
                is GloResult.Success -> result.value
                is GloResult.Failure -> return@launch fail(DisplayFailure.DeviceCommunication)
            }

            _state.update { it.copy(transferStage = DisplayTransferStage.RequestingSignature) }
            val signingRequest = CustomGreetingRequest(
                challenge = challenge,
                intro = messages[DisplayPhase.Startup].orEmpty(),
                greeting = messages[DisplayPhase.Ready].orEmpty(),
                outro = messages[DisplayPhase.SessionEnd].orEmpty(),
                frame = phase.toCloudFrame(),
                firmwareVersion = "${info.firmwareMajor}.${info.firmwareMinor}.${info.softwareRevision}",
                deviceType = deviceType,
            )
            val signedPayload = when (val result = cloud.generateCustomGreeting(signingRequest)) {
                is GloCloudResult.Success -> result.value
                is GloCloudResult.Failure -> return@launch fail(result.error.toDisplayFailure())
            }

            val upload = session.uploadSignedDisplayPayload(signedPayload) { progress ->
                _state.update { current ->
                    when (progress) {
                        DisplayUploadProgress.Preparing -> current.copy(
                            transferStage = DisplayTransferStage.Uploading,
                        )
                        is DisplayUploadProgress.Sending -> current.copy(
                            transferStage = DisplayTransferStage.Uploading,
                            sentChunks = progress.sentChunks,
                            totalChunks = progress.totalChunks,
                        )
                        DisplayUploadProgress.Verifying -> current.copy(
                            transferStage = DisplayTransferStage.Verifying,
                        )
                    }
                }
            }
            if (upload is GloResult.Failure) return@launch fail(DisplayFailure.DeviceCommunication)

            _state.update { it.copy(transferStage = DisplayTransferStage.Confirming) }
            var confirmed = session.readDisplayConfiguration()
            if (confirmed is GloResult.Success && confirmed.value[phase.toDisplaySlot()] != text) {
                delay(CONFIRMATION_RETRY_DELAY_MILLIS)
                confirmed = session.readDisplayConfiguration()
            }
            val deviceMessages = (confirmed as? GloResult.Success)?.value?.messages
            val remainingDrafts = if (deviceMessages == null) {
                repository.loadDrafts(deviceId)
            } else {
                repository.reconcile(deviceId, deviceMessages)
            }
            val overrides = if (deviceMessages == null) {
                messages
            } else {
                (deviceMessages + remainingDrafts).mapKeys { (slot, _) -> slot.toUiPhase() }
            }
            _state.update { current ->
                current.copy(
                    customText = overrides[current.selectedPhase].orEmpty(),
                    overrides = overrides,
                    pendingPhases = remainingDrafts.keys.mapTo(mutableSetOf()) { it.toUiPhase() },
                    locallySavedPhase = null,
                    appliedPhase = phase,
                    isDirty = false,
                    isApplying = false,
                    transferStage = DisplayTransferStage.Complete,
                    error = null,
                )
            }
        }
    }

    fun reload() {
        val session = currentSession ?: return
        viewModelScope.launch { loadConfiguration(session) }
    }

    private suspend fun readDeviceInfo(session: GloDeviceSession): DeviceInfo? =
        session.snapshot.value?.info ?: when (val result = session.readDeviceInfo()) {
            is GloResult.Success -> result.value
            is GloResult.Failure -> null
        }

    private suspend fun loadConfiguration(session: GloDeviceSession) {
        val deviceId = session.device.id
        val draftsBeforeRead = repository.loadDrafts(deviceId)
        _state.update { current ->
            val draftOverrides = draftsBeforeRead.mapKeys { (slot, _) -> slot.toUiPhase() }
            val effective = current.overrides + draftOverrides
            current.copy(
                customText = effective[current.selectedPhase].orEmpty(),
                overrides = effective,
                isConnected = true,
                hasLoadedDeviceConfiguration = false,
                isDirty = false,
                isLoading = true,
                pendingPhases = draftOverrides.keys,
                locallySavedPhase = null,
                appliedPhase = null,
                transferStage = DisplayTransferStage.Idle,
                error = null,
            )
        }

        when (val result = session.readDisplayConfiguration()) {
            is GloResult.Success -> {
                val deviceMessages = result.value.messages
                val remainingDrafts = repository.reconcile(deviceId, deviceMessages)
                val effectiveMessages = deviceMessages + remainingDrafts
                val overrides = effectiveMessages.mapKeys { (slot, _) -> slot.toUiPhase() }
                _state.update { current ->
                    current.copy(
                        customText = overrides[current.selectedPhase].orEmpty(),
                        overrides = overrides,
                        isConnected = true,
                        hasLoadedDeviceConfiguration = true,
                        isDirty = false,
                        isLoading = false,
                        pendingPhases = remainingDrafts.keys.mapTo(mutableSetOf()) { it.toUiPhase() },
                        locallySavedPhase = null,
                        error = null,
                    )
                }
            }
            is GloResult.Failure -> _state.update { current ->
                current.copy(
                    isConnected = true,
                    hasLoadedDeviceConfiguration = false,
                    isDirty = false,
                    isLoading = false,
                    locallySavedPhase = null,
                    error = DisplayFailure.DeviceCommunication,
                )
            }
        }
    }

    private fun fail(failure: DisplayFailure) {
        _state.update {
            it.copy(
                isApplying = false,
                transferStage = DisplayTransferStage.Idle,
                sentChunks = 0,
                totalChunks = 0,
                error = failure,
            )
        }
    }

    private companion object {
        const val CONFIRMATION_RETRY_DELAY_MILLIS = 500L
    }
}

private const val DEFAULT_DISPLAY_TEXT_LIMIT: Int = 10

private fun String.codePointCount(): Int = Character.codePointCount(this, 0, length)

private fun String.takeCodePoints(maxCodePoints: Int): String {
    if (maxCodePoints <= 0 || isEmpty()) return ""
    val count = codePointCount().coerceAtMost(maxCodePoints)
    return substring(0, Character.offsetByCodePoints(this, 0, count))
}

private fun DisplaySlot.toUiPhase(): DisplayPhase = when (this) {
    DisplaySlot.STARTUP -> DisplayPhase.Startup
    DisplaySlot.READY -> DisplayPhase.Ready
    DisplaySlot.SESSION_END -> DisplayPhase.SessionEnd
}

private fun DisplayPhase.toDisplaySlot(): DisplaySlot = when (this) {
    DisplayPhase.Startup -> DisplaySlot.STARTUP
    DisplayPhase.Ready -> DisplaySlot.READY
    DisplayPhase.SessionEnd -> DisplaySlot.SESSION_END
}

private fun DisplayPhase.toCloudFrame(): CustomGreetingFrame = when (this) {
    DisplayPhase.Startup -> CustomGreetingFrame.INTRO
    DisplayPhase.Ready -> CustomGreetingFrame.GREETING
    DisplayPhase.SessionEnd -> CustomGreetingFrame.OUTRO
}

private fun DeviceModel.officialCloudProfile(): String? = when (this) {
    DeviceModel.BOREAS -> "Boreas"
    DeviceModel.ADONIS_1P -> "Adonis1P"
    DeviceModel.ADONIS_2P -> "Adonis2P"
    else -> null
}

private fun GloCloudError.toDisplayFailure(): DisplayFailure = when (this) {
    GloCloudError.AuthenticationRequired -> DisplayFailure.AuthenticationRequired
    GloCloudError.VaultPinRequired -> DisplayFailure.VaultPinRequired
    GloCloudError.NetworkUnavailable -> DisplayFailure.Network
    GloCloudError.GreetingRejected -> DisplayFailure.Rejected
    else -> DisplayFailure.Service
}
