package com.solarcleaner.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solarcleaner.app.data.db.EventEntity
import com.solarcleaner.app.domain.EventFilter
import com.solarcleaner.app.domain.EventType
import com.solarcleaner.app.ui.components.EmptyState
import com.solarcleaner.app.ui.components.ScreenHeader
import com.solarcleaner.app.ui.components.StatusDot
import com.solarcleaner.app.ui.dayKey
import com.solarcleaner.app.ui.formatDay
import com.solarcleaner.app.ui.formatTime
import com.solarcleaner.app.ui.theme.SolarColors
import com.solarcleaner.app.ui.theme.Spacing
import com.solarcleaner.app.ui.viewmodel.HistoryViewModel

@Composable
fun HistoryScreen(vm: HistoryViewModel) {
    val events by vm.events.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    var confirmClear by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "History",
            modifier = Modifier.padding(horizontal = Spacing.screenPadding),
            trailing = {
                IconButton(onClick = { confirmClear = true }, enabled = !events.isNullOrEmpty()) {
                    Icon(Icons.Filled.DeleteSweep, "Clear History")
                }
            },
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = Spacing.screenPadding, vertical = Spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            items(EventFilter.values().toList()) { f ->
                FilterChip(
                    selected = f == filter,
                    onClick = { vm.setFilter(f) },
                    label = { Text(f.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                )
            }
        }

        val list = events
        when {
            list == null -> Unit
            list.isEmpty() -> EmptyState(
                "No history yet",
                if (filter == EventFilter.ALL) "Commands and connection events will appear here once they actually happen."
                else "No events match this filter.",
            )
            else -> {
                val grouped = list.groupBy { dayKey(it.timestamp) }
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = Spacing.screenPadding, vertical = Spacing.sm),
                ) {
                    grouped.forEach { (_, dayEvents) ->
                        item(key = "day-${dayEvents.first().id}") {
                            Text(
                                formatDay(dayEvents.first().timestamp),
                                Modifier.padding(top = Spacing.lg, bottom = Spacing.xs),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        items(dayEvents, key = { it.id }) { EventRow(it) }
                    }
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear History?") },
            text = { Text("All recorded events will be permanently deleted from this phone.") },
            confirmButton = {
                TextButton(onClick = { vm.clear(); confirmClear = false }) { Text("Clear", color = SolarColors.Danger) }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } },
        )
    }
}

private fun colorFor(type: EventType?): Color = when (type) {
    EventType.MOTOR_START, EventType.CONNECTED -> SolarColors.Green
    EventType.MOTOR_STOP -> SolarColors.DangerStrong
    EventType.PUMP_ON, EventType.PUMP_OFF, EventType.MACHINE_STATE -> SolarColors.Cyan
    EventType.DISCONNECTED, EventType.COMMUNICATION_ERROR, EventType.COMMAND_FAILED -> SolarColors.Danger
    null -> SolarColors.Unknown
}

/** A flat row with a divider. No card per event: the list stays light and easy to scan. */
@Composable
private fun EventRow(e: EventEntity) {
    val type = e.eventType
    Column {
        Row(
            Modifier.fillMaxWidth().padding(vertical = Spacing.md),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Column(Modifier.padding(top = 6.dp)) { StatusDot(colorFor(type), size = 9.dp) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(type?.title ?: e.type, style = MaterialTheme.typography.titleMedium)
                Text(e.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(formatTime(e.timestamp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    }
}
