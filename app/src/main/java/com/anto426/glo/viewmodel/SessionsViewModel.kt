package com.anto426.glo.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.anto426.glo.GlowApplication
import com.anto426.glo.data.session.SessionHistoryRepository
import com.anto426.glo.sdk.api.GloDeviceSession
import com.anto426.glo.sdk.model.ConnectionState
import com.anto426.glo.sdk.model.DeviceId
import com.anto426.glo.sdk.model.GloError
import com.anto426.glo.sdk.model.GloResult
import com.anto426.glo.sdk.model.GloSessionRecord
import com.anto426.glo.sdk.model.SessionHistorySyncState
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SessionsUiState(
    val deviceName: String? = null,
    val isConnected: Boolean = false,
    val records: List<GloSessionRecord> = emptyList(),
    val pendingCount: Int? = null,
    val syncState: SessionHistorySyncState = SessionHistorySyncState.Idle,
    val error: GloError? = null,
) {
    val isSyncing: Boolean
        get() = syncState is SessionHistorySyncState.ReadingPendingCount ||
            syncState is SessionHistorySyncState.Receiving
}

class SessionsViewModel(application: Application) : AndroidViewModel(application) {
    private val glowApplication = application as GlowApplication
    private val manager = glowApplication.deviceManager
    private val repository: SessionHistoryRepository = glowApplication.sessionHistoryRepository
    private val _state = MutableStateFlow(SessionsUiState())
    val state: StateFlow<SessionsUiState> = _state.asStateFlow()

    private var currentSession: GloDeviceSession? = null
    private var currentDeviceId: DeviceId? = null

    init {
        viewModelScope.launch {
            manager.activeSession.collectLatest { session ->
                currentSession = session
                if (session == null) {
                    _state.update {
                        it.copy(
                            isConnected = false,
                            pendingCount = null,
                            syncState = SessionHistorySyncState.Idle,
                        )
                    }
                    return@collectLatest
                }

                val deviceId = session.device.id
                currentDeviceId = deviceId
                _state.update {
                    it.copy(
                        deviceName = session.device.name ?: session.device.model.productName,
                        records = repository.records(deviceId).value,
                        error = null,
                    )
                }

                coroutineScope {
                    launch {
                        repository.records(deviceId).collect { records ->
                            _state.update { it.copy(records = records) }
                        }
                    }
                    launch {
                        session.connectionState.collect { connection ->
                            _state.update { it.copy(isConnected = connection is ConnectionState.Ready) }
                        }
                    }
                    launch {
                        session.pendingSessionCount.collect { pending ->
                            _state.update { it.copy(pendingCount = pending) }
                        }
                    }
                    launch {
                        session.sessionHistorySyncState.collect { syncState ->
                            _state.update {
                                it.copy(
                                    syncState = syncState,
                                    error = (syncState as? SessionHistorySyncState.Failed)?.error,
                                )
                            }
                        }
                    }
                    launch {
                        session.sessionRecords.collect { records ->
                            repository.merge(deviceId, records)
                        }
                    }
                    launch {
                        session.connectionState.filterIsInstance<ConnectionState.Ready>().first()
                        sync(session, deviceId)
                    }
                }
            }
        }
    }

    fun sync() {
        val session = currentSession ?: return
        val deviceId = currentDeviceId ?: return
        if (!_state.value.isConnected || _state.value.isSyncing) return
        viewModelScope.launch { sync(session, deviceId) }
    }

    private suspend fun sync(session: GloDeviceSession, deviceId: DeviceId) {
        _state.update { it.copy(error = null) }
        when (val result = session.syncSessionRecords()) {
            is GloResult.Success -> repository.merge(deviceId, result.value)
            is GloResult.Failure -> _state.update { it.copy(error = result.error) }
        }
    }
}
