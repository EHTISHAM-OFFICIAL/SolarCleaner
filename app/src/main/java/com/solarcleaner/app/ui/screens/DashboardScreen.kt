package com.solarcleaner.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solarcleaner.app.data.db.EventEntity
import com.solarcleaner.app.domain.Command
import com.solarcleaner.app.domain.EventType
import com.solarcleaner.app.domain.Freshness
import com.solarcleaner.app.domain.LinkState
import com.solarcleaner.app.ui.components.CommandButton
import com.solarcleaner.app.ui.components.InfoRow
import com.solarcleaner.app.ui.components.LimitLabels
import com.solarcleaner.app.ui.components.LogoMark
import com.solarcleaner.app.ui.components.MachineSchematic
import com.solarcleaner.app.ui.components.NoticeCard
import com.solarcleaner.app.ui.components.RowDivider
import com.solarcleaner.app.ui.components.ScreenHeader
import com.solarcleaner.app.ui.components.SolarCard
import com.solarcleaner.app.ui.components.StatusChip
import com.solarcleaner.app.ui.components.StatusDot
import com.solarcleaner.app.ui.components.buildMachineView
import com.solarcleaner.app.ui.formatAgo
import com.solarcleaner.app.ui.theme.SolarColors
import com.solarcleaner.app.ui.theme.SolarShapes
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
    val recent by vm.recent.collectAsStateWithLifecycle()
    val view = buildMachineView(snap, now, settings.refreshIntervalMs)
    val status = snap.status
    val last = snap.lastSuccessAt

    val motorRunning = view.trusted && status != null && !status.motor.equals("stopped", ignoreCase = true)
    val pumpOn = view.trusted && status?.pump == true
    val subline = when {
        view.trusted && last != null ->
            "Motor ${view.motorLabel.lowercase()}, pump ${view.pumpLabel.lowercase()}. Updated ${formatAgo(last, now)}."
        last != null -> "No live data. Last update ${formatAgo(last, now)}."
        else -> "Waiting for the ESP32."
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screenPadding, vertical = Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        ScreenHeader(
            title = "Solar Cleaner",
            leading = { LogoMark(36.dp) },
            trailing = {
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Filled.Settings, "Settings", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
        )

        view.banner?.let {
            NoticeCard(it, if (snap.link == LinkState.OFFLINE) SolarColors.Danger else SolarColors.Warning)
        }

        // Hero: the one big, memorable element. Everything on it is real telemetry.
        SolarCard(shape = SolarShapes.Hero, accent = view.machineColor.takeIf { view.trusted }) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Machine",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Box(Modifier.clickable(onClick = onOpenConnection)) {
                    StatusChip(view.linkLabel, view.linkColor, pulse = view.freshness == Freshness.LIVE)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    view.machineLabel,
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 52.sp, lineHeight = 56.sp),
                    fontWeight = FontWeight.Bold,
                    color = view.machineColor,
                )
                Text(subline, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Box(contentAlignment = Alignment.Center) {
                MachineSchematic(
                    live = view.trusted,
                    motorRunning = motorRunning,
                    pumpOn = pumpOn,
                    leftActive = status?.leftLimit == true,
                    rightActive = status?.rightLimit == true,
                )
                if (!view.trusted) {
                    Text(
                        if (snap.link == LinkState.OFFLINE) "State unknown" else "No live data",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(LimitLabels.FIRST.replace(" switch", ""), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(LimitLabels.SECOND.replace(" switch", ""), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Pump
        SolarCard(title = "Water pump", trailing = { StatusChip(view.pumpLabel, view.pumpColor) }) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                CommandButton(
                    "Pump on", Icons.Filled.WaterDrop, SolarColors.Cyan,
                    onClick = { vm.send(Command.PUMP_ON) },
                    modifier = Modifier.weight(1f),
                    enabled = view.canIssueCommands,
                    pending = Command.PUMP_ON in snap.pending,
                )
                CommandButton(
                    "Pump off", Icons.Filled.Opacity, MaterialTheme.colorScheme.surfaceVariant,
                    onClick = { vm.send(Command.PUMP_OFF) },
                    modifier = Modifier.weight(1f),
                    enabled = view.canIssueCommands,
                    pending = Command.PUMP_OFF in snap.pending,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        // Limit switches
        SolarCard(title = "Limit switches") {
            LimitRow(LimitLabels.FIRST, status?.leftLimit, view.trusted)
            RowDivider()
            LimitRow(LimitLabels.SECOND, status?.rightLimit, view.trusted)
        }

        // Connection details
        SolarCard(title = "Connection") {
            InfoRow("ESP32 address", settings.host)
            RowDivider()
            InfoRow(
                "Phone Wi-Fi",
                if (snap.wifiConnected) "Connected" else "Not connected",
                if (snap.wifiConnected) SolarColors.Ok else SolarColors.Danger,
            )
            RowDivider()
            InfoRow("Last communication", last?.let { formatAgo(it, now) } ?: "Never")
            RowDivider()
            InfoRow("Live updates", if (snap.polling) "Every ${settings.refreshIntervalMs / 1000} s" else "Paused")
        }

        // Recent activity
        SolarCard(
            title = "Recent activity",
            trailing = { TextButton(onClick = onOpenHistory) { Text("View all") } },
        ) {
            InfoRow("Commands recorded", count.toString())
            if (recent.isEmpty()) {
                RowDivider()
                Text(
                    "Nothing recorded yet. Commands and connection changes appear here as they happen.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                recent.take(4).forEach {
                    RowDivider()
                    RecentLine(it, now)
                }
            }
        }
        Spacer(Modifier.height(Spacing.sm))
    }
}

@Composable
private fun LimitRow(label: String, active: Boolean?, trusted: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        when {
            !trusted || active == null -> StatusChip("Unknown", SolarColors.Unknown)
            active -> StatusChip("Active", SolarColors.Warning)
            else -> StatusChip("Inactive", SolarColors.TextMuted)
        }
    }
}

@Composable
private fun RecentLine(e: EventEntity, now: Long) {
    val type = e.eventType
    val problem = type == EventType.COMMUNICATION_ERROR || type == EventType.COMMAND_FAILED || type == EventType.DISCONNECTED
    val dot: Color = when {
        problem -> SolarColors.Danger
        type == EventType.CONNECTED || type == EventType.MOTOR_START -> SolarColors.Green
        else -> SolarColors.Cyan
    }
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        StatusDot(dot, size = 8.dp)
        Text(
            type?.title ?: e.type,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
        )
        Text(formatAgo(e.timestamp, now), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
