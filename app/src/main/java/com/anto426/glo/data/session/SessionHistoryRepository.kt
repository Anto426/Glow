package com.anto426.glo.data.session

import android.content.Context
import android.util.Base64
import com.anto426.glo.sdk.model.DeviceId
import com.anto426.glo.sdk.model.GloBytes
import com.anto426.glo.sdk.model.GloSessionRecord
import com.anto426.glo.sdk.model.SessionExitReason
import com.anto426.glo.sdk.model.SessionHeatingMode
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * App-owned session archive. The BLE SDK remains transport-only; records are stored per device
 * and deduplicated by the monotonically increasing counter reported by the device.
 */
class SessionHistoryRepository(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    private val streams = ConcurrentHashMap<String, MutableStateFlow<List<GloSessionRecord>>>()
    private val lock = Any()

    fun records(deviceId: DeviceId): StateFlow<List<GloSessionRecord>> =
        streamFor(deviceId).asStateFlow()

    fun merge(deviceId: DeviceId, incoming: Collection<GloSessionRecord>): List<GloSessionRecord> {
        if (incoming.isEmpty()) return streamFor(deviceId).value
        synchronized(lock) {
            val stream = streamFor(deviceId)
            val merged = (stream.value + incoming)
                .associateBy(GloSessionRecord::count)
                .values
                .sortedWith(
                    compareByDescending<GloSessionRecord> { it.startedAtEpochSeconds }
                        .thenByDescending { it.count },
                )
            preferences.edit()
                .putString(storageKey(deviceId), merged.joinToString("\n", transform = ::encode))
                .apply()
            stream.value = merged
            return merged
        }
    }

    private fun streamFor(deviceId: DeviceId): MutableStateFlow<List<GloSessionRecord>> =
        streams.getOrPut(deviceId.value) {
            MutableStateFlow(load(deviceId))
        }

    private fun load(deviceId: DeviceId): List<GloSessionRecord> =
        preferences.getString(storageKey(deviceId), null)
            ?.lineSequence()
            ?.mapNotNull(::decode)
            ?.associateBy(GloSessionRecord::count)
            ?.values
            ?.sortedWith(
                compareByDescending<GloSessionRecord> { it.startedAtEpochSeconds }
                    .thenByDescending { it.count },
            )
            .orEmpty()

    private fun storageKey(deviceId: DeviceId): String {
        val encoded = Base64.encodeToString(
            deviceId.value.toByteArray(StandardCharsets.UTF_8),
            Base64.NO_WRAP or Base64.URL_SAFE or Base64.NO_PADDING,
        )
        return "device_$encoded"
    }

    private fun encode(record: GloSessionRecord): String = listOf(
        STORAGE_VERSION,
        record.count,
        record.startedAtEpochSeconds,
        record.durationSeconds,
        record.exitCode,
        record.modeCode,
        record.zone1MaxTemperatureRaw,
        record.zone2MaxTemperatureRaw,
        record.batteryMaxTemperatureRaw,
        if (record.trusted) 1 else 0,
        record.raw.toHex(separator = ""),
    ).joinToString(SEPARATOR)

    private fun decode(line: String): GloSessionRecord? = runCatching {
        val parts = line.split(SEPARATOR)
        require(parts.size == FIELD_COUNT && parts[0] == STORAGE_VERSION)
        val exitCode = parts[4].toInt()
        val modeCode = parts[5].toInt()
        GloSessionRecord(
            count = parts[1].toLong(),
            startedAtEpochSeconds = parts[2].toLong(),
            durationSeconds = parts[3].toInt(),
            exitCode = exitCode,
            exitReason = SessionExitReason.fromProtocolCode(exitCode),
            modeCode = modeCode,
            heatingMode = SessionHeatingMode.fromProtocolCode(modeCode),
            zone1MaxTemperatureRaw = parts[6].toInt(),
            zone2MaxTemperatureRaw = parts[7].toInt(),
            batteryMaxTemperatureRaw = parts[8].toInt(),
            trusted = parts[9] == "1",
            raw = GloBytes.fromHex(parts[10]),
        )
    }.getOrNull()

    private companion object {
        const val PREFERENCES_NAME = "session_history"
        const val STORAGE_VERSION = "1"
        const val SEPARATOR = "|"
        const val FIELD_COUNT = 11
    }
}
