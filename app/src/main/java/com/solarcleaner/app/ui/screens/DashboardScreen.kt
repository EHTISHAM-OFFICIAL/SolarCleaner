package com.solarcleaner.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solarcleaner.app.data.db.EventEntity
import com.solarcleaner.app.domain.Command
import com.solarcleaner.app.domain.EventType
import com.solarcleaner.app.domain.Freshness
import com.solarcleaner.app.ui.components.CommandButton
import com.solarcleaner.app.ui.components.FeedbackBanner
import com.solarcleaner.app.ui.components.InfoRow
import com.solarcleaner.app.ui.components.LimitLabels
import com.solarcleaner.app.ui.components.LogoMark
import com.solarcleaner.app.ui.components.SolarCard
import com.solarcleaner.app.ui.components.StatusChip
import com.solarcleaner.app.ui.components.buildMachineView
import com.solarcleaner.app.ui.formatAgo
import com.solarcleaner.app.ui.formatDateTime
import com.solarcleaner.app.ui.theme.SolarColors
import com.solarcleaner.app.ui.theme.Spacing
import com.solarcleaner.app.ui.viewmodel.MachineViewModel

@Composable
fun DashboardScreen(
    vm: MachineViewModel,
    onOpenSettings: () -> Unit,
    onOpenConnection: () -> Unit,
    onOpenHistory: () -> Unit,
) {
    val snap by vm.snapshot.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val now by vm.now.collectAsStateWithLifecycle()
    val count by vm.commandCount.collectAsStateWithLifecycle()
    val last by vm.lastCommand.collectAsStateWithLifecycle()
    val recent by vm.recent.collectAsStateWithLifecycle()
    val view = buildMachineView(snap, now, settings.refreshIntervalMs)
    val status = snap.status

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screenPadding, vertical = Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        // Header
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            LogoMark(40.dp)
            Column(Modifier.weight(1f).padding(start = Spacing.md)) {
                Text("Solar Cleaner", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                Text("Machine dashboard", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Box(Modifier.clickable(onClick = onOpenConnection)) {
                StatusChip(view.linkLabel, view.linkColor, pulse = view.freshness == Freshness.LIVE)
            }
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Filled.Settings, "Settings", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        view.banner?.let { SolarCard(accent = SolarColors.Warning) { Text(it, style = MaterialTheme.typography.bodyMedium) } }

        snap.feedback?.let { FeedbackBanner(it, onDismiss = vm::dismissFeedback) }

        // Machine status
        SolarCard(title = "Machine status", accent = view.machineColor.takeIf { view.trusted }) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(view.machineLabel, style = MaterialTheme.typography.headlineMedium, color = view.machineColor)
                StatusChip(view.linkLabel, view.linkColor, pulse = view.freshness == Freshness.LIVE)
            }
            InfoRow(
                "Last successful communication",
                snap.lastSuccessAt?.let { "${formatAgo(it, now)}" } ?: "Never",
            )
            InfoRow("Live updates", if (snap.polling) "Every ${settings.refreshIntervalMs / 1000} s" else "Paused")
        }

        // Motor control
        SolarCard(title = "Motor control") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Motor", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(view.motorLabel, style = MaterialTheme.typography.titleMedium, color = view.motorColor)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                CommandButton(
                    "START", Icons.Filled.PlayArrow, SolarColors.Green,
                    onClick = { vm.send(Command.MOTOR_START) },
                    modifier = Modifier.weight(1f),
                    enabled = view.canIssueCommands,
                    pending = Command.MOTOR_START in snap.pending,
                )
                // STOP is never disabled by connection state.
                CommandButton(
                    "STOP", Icons.Filled.Stop, SolarColors.DangerStrong,
                    onClick = { vm.send(Command.MOTOR_STOP) },
                    modifier = Modifier.weight(1f),
                    pending = Command.MOTOR_STOP in snap.pending,
                )
            }
        }

        // Pump
        SolarCard(title = "Water pump") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Pump", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(view.pumpLabel, style = MaterialTheme.typography.titleMedium, color = view.pumpColor)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                CommandButton(
                    "Pump ON", Icons.Filled.WaterDrop, SolarColors.Cyan,
                    onClick = { vm.send(Command.PUMP_ON) },
                    modifier = Modifier.weight(1f),
                    enabled = view.canIssueCommands,
                    pending = Command.PUMP_ON in snap.pending,
                )
                CommandButton(
                    "Pump OFF", Icons.Filled.Opacity, MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = { vm.send(Command.PUMP_OFF) },
                    modifier = Modifier.weight(1f),
                    enabled = view.canIssueCommands,
                    pending = Command.PUMP_OFF in snap.pending,
                )
            }
        }

        // Limit switches
        SolarCard(title = "Limit switches") {
            LimitRow(LimitLabels.FIRST, LimitLabels.FIRST_API, status?.leftLimit, view.trusted)
            LimitRow(LimitLabels.SECOND, LimitLabels.SECOND_API, status?.rightLimit, view.trusted)
        }

        // Machine information
        SolarCard(title = "Machine information") {
            InfoRow("ESP32 address", settings.host)
            InfoRow(
                "Phone Wi-Fi",
                if (snap.wifiConnected) "Connected" else "Not connected",
                if (snap.wifiConnected) SolarColors.Ok else SolarColors.Danger,
            )
            InfoRow("Last status update", snap.lastSuccessAt?.let { formatDateTime(it) } ?: "Never")
        }

        // Operation summary
        SolarCard(title = "Operation summary") {
            Column(Modifier.clickable(onClick = onOpenHistory), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                InfoRow("Recorded commands", count.toString())
                InfoRow("Last command", last?.let { "${it.eventType?.title ?: it.type} · ${formatAgo(it.timestamp, now)}" } ?: "None yet")
                if (recent.isEmpty()) {
                    Text("No activity recorded yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    recent.take(3).forEach { RecentLine(it, now) }
                }
            }
        }
    }
}

@Composable
private fun LimitRow(label: String, apiName: String, active: Boolean?, trusted: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text(apiName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!trusted || active == null) {
            StatusChip("UNKNOWN", SolarColors.Unknown)
        } else if (active) {
            StatusChip("ACTIVE", SolarColors.Warning)
        } else {
            StatusChip("INACTIVE", SolarColors.TextMuted)
        }
    }
}

@Composable
private fun RecentLine(e: EventEntity, now: Long) {
    val isProblem = e.eventType in setOf(EventType.COMMUNICATION_ERROR, EventType.COMMAND_FAILED, EventType.DISCONNECTED)
    val color: Color = if (isProblem) SolarColors.Danger else MaterialTheme.colorScheme.onSurface
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(e.eventType?.title ?: e.type, style = MaterialTheme.typography.bodyMedium, color = color, fontWeight = FontWeight.Medium)
        Text(formatAgo(e.timestamp, now), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
