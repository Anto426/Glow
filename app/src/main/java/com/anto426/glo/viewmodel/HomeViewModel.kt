package com.anto426.glo.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.anto426.glo.GlowApplication
import com.anto426.glo.sdk.api.GloDeviceSession
import com.anto426.glo.sdk.model.ConnectionState
import com.anto426.glo.sdk.model.DeviceSnapshot
import com.anto426.glo.sdk.model.GloError
import com.anto426.glo.sdk.model.GloResult
import com.anto426.glo.sdk.model.HeatingProfile
import com.anto426.glo.sdk.model.LockState
import com.anto426.glo.sdk.protocol.GloCommands
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val isConnected: Boolean = false,
    val isLocked: Boolean = false,
    val boostEnabled: Boolean = false,
    val batteryPercent: Int? = null,
    val remainingSessions: Int? = null,
    val deviceName: String? = null,
    val firmwareVersion: String? = null,
    val isBusy: Boolean = false,
    val error: GloError? = null,
    val operationStatus: HomeOperationStatus? = null,
)

enum class HomeOperationStatus {
    STANDARD_APPLIED,
    BOOST_APPLIED,
}

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val manager = (application as GlowApplication).deviceManager
    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            manager.activeSession.collectLatest { session ->
                if (session == null) {
                    _state.value = HomeUiState()
                } else {
                    combine(session.connectionState, session.snapshot) { connection, snapshot ->
                        mapState(session, connection, snapshot)
                    }.collect { deviceState ->
                        _state.update { current ->
                            deviceState.copy(
                                isBusy = current.isBusy,
                                error = current.error,
                                operationStatus = current.operationStatus,
                            )
                        }
                    }
                }
            }
        }
    }

    fun toggleLock() {
        execute { session ->
            session.setLock(if (_state.value.isLocked) LockState.UNLOCKED else LockState.LOCKED)
        }
    }

    fun toggleBoost() {
        val target = if (_state.value.boostEnabled) HeatingProfile.NORMAL else HeatingProfile.BOOST
        execute(
            onSuccess = { appliedProfile ->
                when (appliedProfile) {
                    HeatingProfile.NORMAL -> HomeOperationStatus.STANDARD_APPLIED
                    HeatingProfile.BOOST -> HomeOperationStatus.BOOST_APPLIED
                }
            },
        ) { session ->
            when (val result = session.setHeatingProfile(target)) {
                is GloResult.Failure -> result
                is GloResult.Success -> session.execute(GloCommands.readHeatingProfile())
            }
        }
    }

    private fun <T> execute(
        onSuccess: (T) -> HomeOperationStatus? = { null },
        block: suspend (GloDeviceSession) -> GloResult<T>,
    ) {
        val currentState = _state.value
        if (!currentState.isConnected || currentState.isBusy) return
        val session = manager.activeSession.value ?: return
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, error = null, operationStatus = null) }
            when (val result = block(session)) {
                is GloResult.Success -> _state.update {
                    it.copy(
                        isBusy = false,
                        operationStatus = onSuccess(result.value),
                    )
                }
                is GloResult.Failure -> _state.update { it.copy(isBusy = false, error = result.error) }
            }
        }
    }

    private fun mapState(
        session: GloDeviceSession,
        connection: ConnectionState,
        snapshot: DeviceSnapshot?,
    ): HomeUiState {
        val info = snapshot?.info
        val serialSuffix = info?.serialNumber?.takeLast(4)?.takeIf(String::isNotBlank)
        val modelName = session.device.model.productName
        val displayName = session.device.name?.takeIf { it.isNotBlank() && !it.equals("glo", true) }
            ?: listOfNotNull(modelName, serialSuffix).joinToString(" ")
        return HomeUiState(
            isConnected = connection is ConnectionState.Ready,
            isLocked = snapshot?.lockState == LockState.LOCKED,
            boostEnabled = snapshot?.heatingProfile == HeatingProfile.BOOST,
            batteryPercent = snapshot?.battery?.levelPercent,
            remainingSessions = snapshot?.battery?.remainingSessions,
            deviceName = displayName,
            firmwareVersion = info?.firmwareVersion,
        )
    }
}
