package com.anto426.glo.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.anto426.glo.GlowApplication
import com.anto426.glo.sdk.android.AndroidBlePermissions
import com.anto426.glo.sdk.model.DeviceId
import com.anto426.glo.sdk.model.DeviceSnapshot
import com.anto426.glo.sdk.model.GloDevice
import com.anto426.glo.sdk.model.GloError
import com.anto426.glo.sdk.model.GloResult
import com.anto426.glo.sdk.model.PairedGloDevice
import com.anto426.glo.sdk.model.ScanState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ManageDevicesUiState(
    val isScanning: Boolean = false,
    val isConnecting: Boolean = false,
    val connectingDeviceId: DeviceId? = null,
    val devices: List<GloDevice> = emptyList(),
    val pairedDevices: List<PairedGloDevice> = emptyList(),
    val activeDevice: GloDevice? = null,
    val snapshot: DeviceSnapshot? = null,
    val missingPermissions: Set<String> = emptySet(),
    val error: GloError? = null,
)

class ManageDevicesViewModel(application: Application) : AndroidViewModel(application) {
    private val manager = (application as GlowApplication).deviceManager
    private val _state = MutableStateFlow(
        ManageDevicesUiState(missingPermissions = AndroidBlePermissions.missing(application)),
    )
    val state: StateFlow<ManageDevicesUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            manager.scanState.collect { scanState ->
                _state.update {
                    it.copy(
                        isScanning = scanState is ScanState.Scanning,
                        error = (scanState as? ScanState.Failed)?.error ?: it.error,
                    )
                }
            }
        }
        viewModelScope.launch {
            manager.discoveredDevices.collect { devices ->
                _state.update { it.copy(devices = devices) }
            }
        }
        viewModelScope.launch {
            manager.pairedDevices.collect { devices ->
                _state.update { it.copy(pairedDevices = devices) }
            }
        }
        viewModelScope.launch {
            manager.activeSession.collectLatest { session ->
                if (session == null) {
                    _state.update {
                        it.copy(
                            activeDevice = null,
                            snapshot = null,
                            isConnecting = false,
                            connectingDeviceId = null,
                        )
                    }
                } else {
                    session.snapshot.collect { snapshot ->
                        _state.update {
                            it.copy(
                                activeDevice = session.device,
                                snapshot = snapshot,
                                isConnecting = false,
                                connectingDeviceId = null,
                                error = null,
                            )
                        }
                    }
                }
            }
        }
        refreshPairedDevices()
    }

    fun refreshPermissions() {
        val missingPermissions = AndroidBlePermissions.missing(getApplication())
        _state.update { it.copy(missingPermissions = missingPermissions) }
        if (missingPermissions.isEmpty()) {
            refreshPairedDevices()
        }
    }

    fun refreshPairedDevices() {
        if (AndroidBlePermissions.missing(getApplication()).isNotEmpty()) return
        viewModelScope.launch {
            when (val result = manager.refreshPairedDevices()) {
                is GloResult.Success -> Unit
                is GloResult.Failure -> _state.update { it.copy(error = result.error) }
            }
        }
    }

    fun startScan() {
        refreshPermissions()
        if (_state.value.missingPermissions.isNotEmpty()) {
            _state.update { it.copy(error = GloError.MissingPermission(it.missingPermissions)) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(error = null) }
            refreshPairedDevices()
            when (val result = manager.startScan()) {
                is GloResult.Success -> Unit
                is GloResult.Failure -> _state.update { it.copy(error = result.error) }
            }
        }
    }

    fun connect(deviceId: DeviceId) {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    isConnecting = true,
                    connectingDeviceId = deviceId,
                    error = null,
                )
            }
            when (val result = manager.connect(deviceId)) {
                is GloResult.Success -> Unit
                is GloResult.Failure -> _state.update {
                    it.copy(
                        isConnecting = false,
                        connectingDeviceId = null,
                        error = result.error,
                    )
                }
            }
        }
    }

    fun disconnect() {
        viewModelScope.launch {
            manager.disconnect()
            _state.update {
                it.copy(
                    activeDevice = null,
                    snapshot = null,
                    isConnecting = false,
                    connectingDeviceId = null,
                    error = null,
                )
            }
        }
    }
}
