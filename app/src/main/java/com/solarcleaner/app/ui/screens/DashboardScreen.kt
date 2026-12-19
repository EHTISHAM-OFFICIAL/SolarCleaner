package com.solarcleaner.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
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
import com.solarcleaner.app.ui.components.InfoRow
import com.solarcleaner.app.ui.components.LimitLabels
import com.solarcleaner.app.ui.components.LogoMark
import com.solarcleaner.app.ui.components.MachineSchematic
import com.solarcleaner.app.ui.components.NoticeCard
import com.solarcleaner.app.ui.components.RowDivider
import com.solarcleaner.app.ui.components.ScreenHeader
import com.solarcleaner.app.ui.components.SegmentedSwitch
import com.solarcleaner.app.ui.components.SolarCard
import com.solarcleaner.app.ui.components.StatusChip
import com.solarcleaner.app.ui.components.StatusDot
import com.solarcleaner.app.ui.components.buildMachineView
import com.solarcleaner.app.ui.formatAgo
import com.solarcleaner.app.ui.theme.SolarColors
import com.solarcleaner.app.ui.theme.SolarShapes
import com.solarcleaner.app.ui.theme.Spacing
import com.solarcleaner.app.ui.viewmodel.MachineViewModel

/**
 * Dashboard order: header, machine hero (state, live diagram, limit switches, motor, pump,
 * last update), water pump switch, machine information, recent activity.
 * Start and Stop are pinned in the dock below (see ControlDock), not repeated here.
 */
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

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screenPadding, vertical = Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ScreenHeader(
            title = "Solar Cleaner",
            leading = { LogoMark(32.dp) },
            trailing = {
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Filled.Settings, "Settings", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
        )

        view.banner?.let {
            NoticeCard(it, if (snap.link == LinkState.OFFLINE) SolarColors.Danger else SolarColors.Warning)
        }

        // Hero: the one big element. Everything on it is real ESP32 telemetry.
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
            Text(
                view.machineLabel,
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 48.sp, lineHeight = 52.sp),
                fontWeight = FontWeight.Bold,
                color = view.machineColor,
            )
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
                LimitCaption(LimitLabels.FIRST, status?.leftLimit, view.trusted, Alignment.Start)
                LimitCaption(LimitLabels.SECOND, status?.rightLimit, view.trusted, Alignment.End)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
                HeroStat("Motor", view.motorLabel, view.motorColor, Modifier.weight(1f))
                VerticalDivider(color = MaterialTheme.colorScheme.outline)
                HeroStat("Pump", view.pumpLabel, view.pumpColor, Modifier.weight(1f), inset = true)
                VerticalDivider(color = MaterialTheme.colorScheme.outline)
                HeroStat(
                    "Updated",
                    last?.let { formatAgo(it, now) } ?: "Never",
                    MaterialTheme.colorScheme.onSurface,
                    Modifier.weight(1f),
                    inset = true,
                )
            }
        }

        // Pump: the highlighted side is what the ESP32 reports, never what was just tapped.
        SolarCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Water pump", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (view.trusted) "Currently ${view.pumpLabel.lowercase()}" else "Waiting for live data",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                SegmentedSwitch(
                    options = listOf("On", "Off"),
                    selectedIndex = if (view.trusted) (if (pumpOn) 0 else 1) else null,
                    onSelect = { vm.send(if (it == 0) Command.PUMP_ON else Command.PUMP_OFF) },
                    enabled = view.canIssueCommands,
                    pendingIndex = when {
                        Command.PUMP_ON in snap.pending -> 0
                        Command.PUMP_OFF in snap.pending -> 1
                        else -> null
                    },
                )
            }
        }

        // Machine information
        SolarCard(title = "Machine information") {
            InfoRow("ESP32 address", settings.host)
            RowDivider()
            InfoRow(
                "Phone Wi-Fi",
                if (snap.wifiConnected) "Connected" else "Not connected",
                if (snap.wifiConnected) SolarColors.Ok else SolarColors.Danger,
            )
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
                recent.take(3).forEach {
                    RowDivider()
                    RecentLine(it, now)
                }
            }
        }
        Spacer(Modifier.height(Spacing.sm))
    }
}

/** Name and state of one limit switch, shown under its end stop in the diagram. */
@Composable
private fun LimitCaption(label: String, active: Boolean?, trusted: Boolean, align: Alignment.Horizontal) {
    val (text, color) = when {
        !trusted || active == null -> "Unknown" to SolarColors.Unknown
        active -> "Active" to SolarColors.Warning
        else -> "Inactive" to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(horizontalAlignment = align) {
        Text(label.replace(" switch", ""), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text, style = MaterialTheme.typography.labelLarge, color = color, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun HeroStat(label: String, value: String, color: Color, modifier: Modifier = Modifier, inset: Boolean = false) {
    Column(modifier.padding(start = if (inset) 14.dp else 0.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, color = color)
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
