package com.anto426.glo.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.anto426.glo.R
import com.anto426.glo.sdk.model.GloSessionRecord
import com.anto426.glo.sdk.model.SessionExitReason
import com.anto426.glo.sdk.model.SessionHeatingMode
import com.anto426.glo.sdk.model.SessionHistorySyncState
import com.anto426.glo.ui.component.card.GloCard
import com.anto426.glo.viewmodel.SessionsUiState
import com.anto426.glo.viewmodel.SessionsViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private enum class SessionFilter {
    ALL,
    STANDARD,
    BOOST,
}

@Composable
fun SessionsScreen(
    modifier: Modifier = Modifier,
    viewModel: SessionsViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var selectedFilter by rememberSaveable { mutableStateOf(SessionFilter.ALL) }
    val zoneId = remember { ZoneId.systemDefault() }
    val today = LocalDate.now(zoneId)
    val allRecords = state.records.sortedWith(
        compareByDescending<GloSessionRecord> { it.startedAtEpochSeconds }
            .thenByDescending { it.count },
    )
    val filteredRecords = allRecords.filter { record ->
        when (selectedFilter) {
            SessionFilter.ALL -> true
            SessionFilter.STANDARD -> record.heatingMode == SessionHeatingMode.STANDARD
            SessionFilter.BOOST -> record.heatingMode == SessionHeatingMode.BOOST
        }
    }
    val datedGroups = filteredRecords
        .mapNotNull { record -> record.reliableLocalDate(zoneId, today)?.let { it to record } }
        .groupBy(keySelector = { it.first }, valueTransform = { it.second })
        .toSortedMap(reverseOrder())
    val recordsWithUnverifiedDate = filteredRecords.filter {
        it.reliableLocalDate(zoneId, today) == null
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "summary") {
            SessionSummaryCard(
                records = allRecords,
                today = today,
                zoneId = zoneId,
            )
        }

        item(key = "analytics") {
            SessionAnalyticsCard(
                records = allRecords,
                today = today,
                zoneId = zoneId,
            )
        }

        item(key = "sync") {
            SessionSyncCard(
                state = state,
                onSync = viewModel::sync,
            )
        }

        if (state.error != null) {
            item(key = "sync-error") {
                SessionNoticeCard(
                    icon = Icons.Rounded.ErrorOutline,
                    title = stringResource(R.string.sessions_sync_failed_title),
                    body = stringResource(R.string.sessions_sync_failed_body),
                    accent = MaterialTheme.colorScheme.error,
                )
            }
        } else if (!state.isConnected) {
            item(key = "offline") {
                SessionNoticeCard(
                    icon = Icons.Rounded.BluetoothDisabled,
                    title = stringResource(R.string.sessions_device_offline_title),
                    body = stringResource(R.string.sessions_device_offline_body),
                    accent = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item(key = "history-heading") {
            Text(
                text = stringResource(R.string.sessions_history),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            )
        }

        item(key = "filters") {
            SessionFilters(
                selected = selectedFilter,
                onSelected = { selectedFilter = it },
            )
        }

        if (filteredRecords.isEmpty()) {
            item(key = "empty") {
                EmptySessionsCard(
                    hasAnyRecords = allRecords.isNotEmpty(),
                    isConnected = state.isConnected,
                )
            }
        } else {
            datedGroups.forEach { (date, records) ->
                item(key = "date-$date") {
                    SessionDateHeading(sessionDateLabel(date, today))
                }
                items(
                    items = records,
                    key = { "session-${it.count}" },
                ) { record ->
                    SessionRecordCard(
                        record = record,
                        zoneId = zoneId,
                        hasReliableDate = true,
                    )
                }
            }
            if (recordsWithUnverifiedDate.isNotEmpty()) {
                item(key = "date-unverified") {
                    SessionDateHeading(stringResource(R.string.sessions_date_unverified))
                }
                items(
                    items = recordsWithUnverifiedDate,
                    key = { "session-unverified-${it.count}" },
                ) { record ->
                    SessionRecordCard(
                        record = record,
                        zoneId = zoneId,
                        hasReliableDate = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionSummaryCard(
    records: List<GloSessionRecord>,
    today: LocalDate,
    zoneId: ZoneId,
) {
    val startOfSevenDays = today.minusDays(6)
    val todayCount = records.count { it.reliableLocalDate(zoneId, today) == today }
    val sevenDayCount = records.count {
        val date = it.reliableLocalDate(zoneId, today)
        date != null && date >= startOfSevenDays && date <= today
    }

    GloCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.History, contentDescription = null)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.sessions_overview),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.sessions_overview_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SummaryMetric(
                value = todayCount,
                label = stringResource(R.string.sessions_today),
                modifier = Modifier.weight(1f),
            )
            SummaryMetric(
                value = sevenDayCount,
                label = stringResource(R.string.sessions_last_seven_days),
                modifier = Modifier.weight(1f),
            )
            SummaryMetric(
                value = records.size,
                label = stringResource(R.string.sessions_total),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SummaryMetric(
    value: Int,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SessionAnalyticsCard(
    records: List<GloSessionRecord>,
    today: LocalDate,
    zoneId: ZoneId,
) {
    val locale = LocalConfiguration.current.locales[0]
    val dayFormatter = remember(locale) {
        DateTimeFormatter.ofPattern("EEE", locale)
    }
    val accessibleDateFormatter = remember(locale) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    }
    val days: List<LocalDate> = remember(today) {
        (6 downTo 0).map { daysAgo -> today.minusDays(daysAgo.toLong()) }
    }
    val dailyCounts = days.map { day ->
        records.count { it.reliableLocalDate(zoneId, today) == day }
    }
    val completed = records.count { sessionResult(it) == SessionResult.COMPLETED }
    val interrupted = records.count { sessionResult(it) == SessionResult.INTERRUPTED }
    val errors = records.size - completed - interrupted
    val resources = LocalResources.current
    val dailyDescription = days.zip(dailyCounts).joinToString(separator = ", ") { (day, count) ->
        resources.getString(
            R.string.sessions_chart_day_value,
            day.format(accessibleDateFormatter),
            count,
        )
    }
    val trendDescription = stringResource(
        R.string.sessions_chart_trend_accessibility,
        dailyDescription,
    )
    val outcomeDescription = stringResource(
        R.string.sessions_chart_outcome_accessibility,
        completed,
        interrupted,
        errors,
    )

    GloCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
    ) {
        Text(
            text = stringResource(R.string.sessions_insights),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = stringResource(R.string.sessions_insights_summary),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (records.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
            ) {
                Text(
                    text = stringResource(R.string.sessions_charts_empty),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@GloCard
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.sessions_chart_last_seven_days),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.sessions_chart_daily_total),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SevenDaySessionChart(
            counts = dailyCounts,
            dayLabels = days.map { it.format(dayFormatter) },
            contentDescription = trendDescription,
        )

        if (dailyCounts.all { it == 0 }) {
            Text(
                text = stringResource(R.string.sessions_chart_no_recent_data),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.sessions_chart_results),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.sessions_chart_results_summary),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SessionOutcomeChart(
            completed = completed,
            interrupted = interrupted,
            errors = errors,
            contentDescription = outcomeDescription,
        )
    }
}

@Composable
private fun SevenDaySessionChart(
    counts: List<Int>,
    dayLabels: List<String>,
    contentDescription: String,
) {
    val barColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val baselineColor = MaterialTheme.colorScheme.outlineVariant
    val maxCount = counts.maxOrNull()?.coerceAtLeast(1) ?: 1

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(112.dp)
            .semantics { this.contentDescription = contentDescription },
    ) {
        val slotWidth = size.width / counts.size.coerceAtLeast(1)
        val barWidth = minOf(slotWidth * 0.48f, 28.dp.toPx())
        val cornerRadius = barWidth / 2f
        val baselineY = size.height

        drawLine(
            color = baselineColor,
            start = Offset(0f, baselineY),
            end = Offset(size.width, baselineY),
            strokeWidth = 1.dp.toPx(),
        )

        counts.forEachIndexed { index, count ->
            val left = (index * slotWidth) + ((slotWidth - barWidth) / 2f)
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(left, 0f),
                size = Size(barWidth, size.height),
                cornerRadius = CornerRadius(cornerRadius),
            )
            if (count > 0) {
                val height = (size.height * count / maxCount).coerceAtLeast(5.dp.toPx())
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(left, size.height - height),
                    size = Size(barWidth, height),
                    cornerRadius = CornerRadius(cornerRadius),
                )
            }
        }
    }

    Row(modifier = Modifier.fillMaxWidth()) {
        counts.zip(dayLabels).forEach { (count, label) ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun SessionOutcomeChart(
    completed: Int,
    interrupted: Int,
    errors: Int,
    contentDescription: String,
) {
    val completedColor = MaterialTheme.colorScheme.primary
    val interruptedColor = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val values = listOf(completed, interrupted, errors)
    val colors = listOf(completedColor, interruptedColor, errorColor)
    val total = values.sum().coerceAtLeast(1)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(18.dp)
            .semantics { this.contentDescription = contentDescription },
    ) {
        val radius = size.height / 2f
        drawRoundRect(
            color = trackColor,
            size = size,
            cornerRadius = CornerRadius(radius),
        )

        var startX = radius
        val availableWidth = (size.width - size.height).coerceAtLeast(0f)
        values.forEachIndexed { index, value ->
            if (value > 0) {
                val segmentWidth = availableWidth * value / total
                drawLine(
                    color = colors[index],
                    start = Offset(startX, radius),
                    end = Offset(startX + segmentWidth, radius),
                    strokeWidth = size.height,
                    cap = StrokeCap.Round,
                )
                startX += segmentWidth
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutcomeLegendItem(
            color = completedColor,
            label = stringResource(R.string.sessions_result_completed),
            value = completed,
            modifier = Modifier.weight(1f),
        )
        OutcomeLegendItem(
            color = interruptedColor,
            label = stringResource(R.string.sessions_result_interrupted),
            value = interrupted,
            modifier = Modifier.weight(1f),
        )
        OutcomeLegendItem(
            color = errorColor,
            label = stringResource(R.string.sessions_result_error),
            value = errors,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun OutcomeLegendItem(
    color: Color,
    label: String,
    value: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .padding(top = 4.dp)
                .size(8.dp)
                .background(color, CircleShape),
        )
        Column {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SessionSyncCard(
    state: SessionsUiState,
    onSync: () -> Unit,
) {
    val status = sessionSyncStatus(state)

    GloCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.isSyncing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(38.dp),
                    strokeWidth = 3.dp,
                )
            } else {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Sync, contentDescription = null)
                    }
                }
            }

            Column(Modifier.weight(1f)) {
                Text(
                    text = state.deviceName ?: stringResource(R.string.device),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = status,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                state.pendingCount?.let { pending ->
                    Text(
                        text = stringResource(R.string.sessions_pending_count, pending),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        Button(
            onClick = onSync,
            enabled = state.isConnected && !state.isSyncing,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = Icons.Rounded.Sync,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = stringResource(
                    if (state.isSyncing) R.string.sessions_syncing_action
                    else R.string.sessions_sync_action,
                ),
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}

@Composable
private fun sessionSyncStatus(state: SessionsUiState): String {
    if (!state.isConnected) return stringResource(R.string.sessions_sync_offline)
    return when (val syncState = state.syncState) {
        SessionHistorySyncState.Idle -> stringResource(R.string.sessions_sync_ready)
        SessionHistorySyncState.ReadingPendingCount ->
            stringResource(R.string.sessions_reading_pending)
        is SessionHistorySyncState.Receiving -> {
            val expected = syncState.expected
            if (expected != null) {
                stringResource(R.string.sessions_receiving_progress, syncState.received, expected)
            } else {
                stringResource(R.string.sessions_receiving, syncState.received)
            }
        }
        is SessionHistorySyncState.Complete ->
            stringResource(R.string.sessions_sync_complete, syncState.received)
        is SessionHistorySyncState.Failed ->
            stringResource(R.string.sessions_sync_failed_short)
    }
}

@Composable
private fun SessionNoticeCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
    accent: Color,
) {
    GloCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = if (accent == MaterialTheme.colorScheme.error) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(icon, contentDescription = null, tint = accent)
            Column {
                Text(title, fontWeight = FontWeight.Bold)
                Text(
                    body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SessionFilters(
    selected: SessionFilter,
    onSelected: (SessionFilter) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SessionFilter.entries.forEach { filter ->
            val label = when (filter) {
                SessionFilter.ALL -> stringResource(R.string.sessions_filter_all)
                SessionFilter.STANDARD -> stringResource(R.string.standard)
                SessionFilter.BOOST -> stringResource(R.string.boost)
            }
            FilterChip(
                selected = selected == filter,
                onClick = { onSelected(filter) },
                label = { Text(label) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun EmptySessionsCard(
    hasAnyRecords: Boolean,
    isConnected: Boolean,
) {
    val title = if (hasAnyRecords) {
        stringResource(R.string.sessions_filter_empty_title)
    } else {
        stringResource(R.string.sessions_empty_title)
    }
    val body = when {
        hasAnyRecords -> stringResource(R.string.sessions_filter_empty_body)
        isConnected -> stringResource(R.string.sessions_empty_connected_body)
        else -> stringResource(R.string.sessions_empty_offline_body)
    }
    GloCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 26.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                modifier = Modifier.size(52.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.History, contentDescription = null)
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SessionDateHeading(label: String) {
    Text(
        text = label,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 2.dp),
    )
}

@Composable
private fun SessionRecordCard(
    record: GloSessionRecord,
    zoneId: ZoneId,
    hasReliableDate: Boolean,
) {
    val locale = LocalConfiguration.current.locales[0]
    val timeFormatter = remember(locale) {
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)
    }
    val timeLabel = if (hasReliableDate) {
        Instant.ofEpochSecond(record.startedAtEpochSeconds).atZone(zoneId).format(timeFormatter)
    } else {
        stringResource(R.string.sessions_time_unavailable)
    }
    val result = sessionResult(record)

    GloCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                modifier = Modifier.size(42.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(22.dp))
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    SessionResultBadge(result)
                }
                Text(
                    text = stringResource(
                        R.string.sessions_record_details,
                        formatDuration(record.durationSeconds),
                        sessionModeLabel(record.heatingMode),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (record.exitReason !in setOf(SessionExitReason.COMPLETED, SessionExitReason.HEATING_STOPPED)) {
                    Text(
                        text = stringResource(R.string.sessions_device_result_code, record.exitCode),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (!record.trusted) {
                    Text(
                        text = stringResource(R.string.sessions_record_untrusted),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
        }
    }
}

private enum class SessionResult {
    COMPLETED,
    INTERRUPTED,
    ERROR,
}

private fun sessionResult(record: GloSessionRecord): SessionResult = when (record.exitReason) {
    SessionExitReason.COMPLETED -> SessionResult.COMPLETED
    SessionExitReason.HEATING_STOPPED -> SessionResult.INTERRUPTED
    else -> SessionResult.ERROR
}

@Composable
private fun SessionResultBadge(result: SessionResult) {
    val label = when (result) {
        SessionResult.COMPLETED -> stringResource(R.string.sessions_result_completed)
        SessionResult.INTERRUPTED -> stringResource(R.string.sessions_result_interrupted)
        SessionResult.ERROR -> stringResource(R.string.sessions_result_error)
    }
    val color = when (result) {
        SessionResult.COMPLETED -> MaterialTheme.colorScheme.primary
        SessionResult.INTERRUPTED -> MaterialTheme.colorScheme.tertiary
        SessionResult.ERROR -> MaterialTheme.colorScheme.error
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.13f),
        contentColor = color,
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun sessionModeLabel(mode: SessionHeatingMode): String = when (mode) {
    SessionHeatingMode.STANDARD -> stringResource(R.string.standard)
    SessionHeatingMode.BOOST -> stringResource(R.string.boost)
    SessionHeatingMode.UNKNOWN -> stringResource(R.string.not_available)
}

@Composable
private fun sessionDateLabel(date: LocalDate, today: LocalDate): String = when (date) {
    today -> stringResource(R.string.sessions_today)
    today.minusDays(1) -> stringResource(R.string.sessions_yesterday)
    else -> {
        val locale = LocalConfiguration.current.locales[0]
        val formatter = remember(locale) {
            DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
        }
        date.format(formatter)
    }
}

private fun GloSessionRecord.reliableLocalDate(zoneId: ZoneId, today: LocalDate): LocalDate? {
    val date = Instant.ofEpochSecond(startedAtEpochSeconds).atZone(zoneId).toLocalDate()
    return date.takeIf { it >= EarliestReliableSessionDate && it <= today }
}

private fun formatDuration(totalSeconds: Int): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(Locale.ROOT, minutes, seconds)
}

private val EarliestReliableSessionDate: LocalDate = LocalDate.of(2024, 1, 1)
