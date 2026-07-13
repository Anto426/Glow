package com.anto426.glo.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.anto426.glo.GlowApplication
import com.anto426.glo.sdk.api.GloDeviceSession
import com.anto426.glo.sdk.model.DeviceId
import com.anto426.glo.sdk.model.GloDeviceLocation
import com.anto426.glo.sdk.model.GloError
import com.anto426.glo.sdk.model.GloResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FindDeviceUiState(
    val isRinging: Boolean = false,
    val deviceName: String? = null,
    val isConnected: Boolean = false,
    val isBusy: Boolean = false,
    val isLocating: Boolean = false,
    val location: GloDeviceLocation? = null,
    val locationError: GloError? = null,
    val error: GloError? = null,
)

class FindDeviceViewModel(application: Application) : AndroidViewModel(application) {
    private val manager = (application as GlowApplication).deviceManager
    private val _state = MutableStateFlow(FindDeviceUiState())
    val state: StateFlow<FindDeviceUiState> = _state.asStateFlow()
    private var currentDeviceId: DeviceId? = null

    init {
        viewModelScope.launch {
            manager.findMyGlo.locations.collect { locations ->
                val deviceId = currentDeviceId ?: return@collect
                _state.update { it.copy(location = locations[deviceId] ?: it.location) }
            }
        }
        viewModelScope.launch {
            manager.pairedDevices.collect { pairedDevices ->
                if (manager.activeSession.value != null) return@collect
                val paired = pairedDevices.firstOrNull() ?: return@collect
                currentDeviceId = paired.id
                _state.update {
                    it.copy(
                        deviceName = paired.name ?: paired.model.productName,
                        location = manager.findMyGlo.lastKnownLocation(paired.id),
                    )
                }
            }
        }
        viewModelScope.launch {
            manager.activeSession.collectLatest { session ->
                if (session == null) {
                    _state.update {
                        it.copy(
                            isRinging = false,
                            isConnected = false,
                            isBusy = false,
                        )
                    }
                } else {
                    currentDeviceId = session.device.id
                    session.snapshot.collect { snapshot ->
                        val info = snapshot?.info
                        val name = session.device.name?.takeIf { it.isNotBlank() && !it.equals("glo", true) }
                            ?: listOfNotNull(
                                session.device.model.productName,
                                info?.serialNumber?.takeLast(4),
                            ).joinToString(" ")
                        _state.update {
                            it.copy(
                                isRinging = snapshot?.findState?.enabled == true,
                                deviceName = name,
                                isConnected = true,
                                location = manager.findMyGlo.lastKnownLocation(session.device.id),
                            )
                        }
                    }
                }
            }
        }
    }

    fun refreshLocation() {
        val deviceId = currentDeviceId
            ?: manager.activeSession.value?.device?.id
            ?: manager.pairedDevices.value.firstOrNull()?.id
            ?: return
        currentDeviceId = deviceId
        viewModelScope.launch {
            _state.update { it.copy(isLocating = true, locationError = null) }
            when (val result = manager.findMyGlo.captureCurrentLocation(deviceId)) {
                is GloResult.Success -> _state.update {
                    it.copy(isLocating = false, location = result.value, locationError = null)
                }
                is GloResult.Failure -> _state.update {
                    it.copy(isLocating = false, locationError = result.error)
                }
            }
        }
    }

    fun toggleRinging() {
        val session = manager.activeSession.value ?: return
        execute(session) {
            if (_state.value.isRinging) session.stopFind() else session.startFind()
        }
    }

    private fun execute(session: GloDeviceSession, block: suspend () -> GloResult<*>) {
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, error = null) }
            when (val result = block()) {
                is GloResult.Success -> _state.update { it.copy(isBusy = false) }
                is GloResult.Failure -> _state.update { it.copy(isBusy = false, error = result.error) }
            }
        }
    }
}

data class OtaUiState(val installedVersion: String? = null)

class OtaViewModel(application: Application) : AndroidViewModel(application) {
    private val manager = (application as GlowApplication).deviceManager
    private val _state = MutableStateFlow(OtaUiState())
    val state: StateFlow<OtaUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            manager.activeSession.collectLatest { session ->
                if (session == null) {
                    _state.value = OtaUiState()
                } else {
                    session.snapshot.collect { snapshot ->
                        _state.value = OtaUiState(snapshot?.info?.firmwareVersion)
                    }
                }
            }
        }
    }
}

data class DeviceSettingsUiState(
    val autoStart: Boolean = false,
    val autoStop: Boolean = false,
    val endWarning: Boolean = false,
    val hasEndWarningValue: Boolean = false,
    val brightness: Float = 0f,
    val isAvailable: Boolean = false,
    val isBusy: Boolean = false,
    val error: GloError? = null,
)

class DeviceSettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val manager = (application as GlowApplication).deviceManager
    private val _state = MutableStateFlow(DeviceSettingsUiState())
    val state: StateFlow<DeviceSettingsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            manager.activeSession.collectLatest { session ->
                if (session == null) {
                    _state.value = DeviceSettingsUiState()
                } else {
                    session.snapshot.collect { snapshot ->
                        _state.update { current ->
                            current.copy(
                                autoStart = snapshot?.sessionStatus?.autoStart ?: false,
                                autoStop = snapshot?.sessionStatus?.autoStop ?: false,
                                brightness = snapshot?.brightnessPercent?.toFloat() ?: 0f,
                                isAvailable = snapshot != null,
                            )
                        }
                    }
                }
            }
        }
    }

    fun setAutoStart(enabled: Boolean) {
        execute { it.setAutoStart(enabled) }
    }

    fun setAutoStop(enabled: Boolean) {
        execute { it.setAutoStop(enabled) }
    }

    fun setEndWarning(enabled: Boolean) {
        execute(onSuccess = {
            _state.update { it.copy(endWarning = enabled, hasEndWarningValue = true) }
        }) { it.setEndOfSessionWarning(enabled) }
    }

    fun setBrightness(value: Float) {
        _state.update { it.copy(brightness = value.coerceIn(0f, 100f)) }
    }

    fun commitBrightness() {
        val brightness = _state.value.brightness.toInt()
        execute { it.setBrightness(brightness) }
    }

    private fun execute(
        onSuccess: () -> Unit = {},
        block: suspend (GloDeviceSession) -> GloResult<*>,
    ) {
        val session = manager.activeSession.value ?: return
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, error = null) }
            when (val result = block(session)) {
                is GloResult.Success -> {
                    onSuccess()
                    _state.update { it.copy(isBusy = false) }
                }
                is GloResult.Failure -> _state.update { it.copy(isBusy = false, error = result.error) }
            }
        }
    }
}
