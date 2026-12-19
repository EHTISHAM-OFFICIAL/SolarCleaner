package com.solarcleaner.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solarcleaner.app.domain.Command
import com.solarcleaner.app.domain.LinkState
import com.solarcleaner.app.ui.components.CommandButton
import com.solarcleaner.app.ui.components.InfoRow
import com.solarcleaner.app.ui.components.NoticeCard
import com.solarcleaner.app.ui.components.RowDivider
import com.solarcleaner.app.ui.components.ScreenHeader
import com.solarcleaner.app.ui.components.SolarCard
import com.solarcleaner.app.ui.components.StatusChip
import com.solarcleaner.app.ui.components.buildMachineView
import com.solarcleaner.app.ui.formatAgo
import com.solarcleaner.app.ui.theme.SolarColors
import com.solarcleaner.app.ui.theme.Spacing
import com.solarcleaner.app.ui.viewmodel.MachineViewModel

/**
 * Focused control page. Start and Stop live in the dock pinned at the bottom of this screen
 * (see ControlDock), so they are reachable from anywhere on the page.
 */
@Composable
fun ControlScreen(vm: MachineViewModel) {
    val snap by vm.snapshot.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val now by vm.now.collectAsStateWithLifecycle()
    val recent by vm.recent.collectAsStateWithLifecycle()
    val view = buildMachineView(snap, now, settings.refreshIntervalMs)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screenPadding, vertical = Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        ScreenHeader(
            title = "Control",
            trailing = { StatusChip(view.linkLabel, view.linkColor) },
        )

        view.banner?.let {
            NoticeCard(it, if (snap.link == LinkState.OFFLINE) SolarColors.Danger else SolarColors.Warning)
        }

        SolarCard(title = "Cleaning", trailing = { StatusChip(view.machineLabel, view.machineColor) }) {
            InfoRow("Motor", view.motorLabel, view.motorColor)
            RowDivider()
            InfoRow("Last update", snap.lastSuccessAt?.let { formatAgo(it, now) } ?: "Never")
            RowDivider()
            Text(
                "Use Start and Stop below. Stop is always available and counts as done only after the ESP32 confirms it. " +
                    "Keep the physical emergency stop within reach.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!view.canIssueCommands) {
                Text(
                    "Start is disabled until live, recent data arrives from the ESP32.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SolarColors.Warning,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        SolarCard(title = "Water pump", trailing = { StatusChip(view.pumpLabel, view.pumpColor) }) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                CommandButton(
                    "Pump on", Icons.Filled.WaterDrop, SolarColors.Cyan,
                    onClick = { vm.send(Command.PUMP_ON) },
                    modifier = Modifier.weight(1f),
                    enabled = view.canIssueCommands,
                    pending = Command.PUMP_ON in snap.pending,
                    prominent = true,
                )
                CommandButton(
                    "Pump off", Icons.Filled.Opacity, MaterialTheme.colorScheme.surfaceVariant,
                    onClick = { vm.send(Command.PUMP_OFF) },
                    modifier = Modifier.weight(1f),
                    enabled = view.canIssueCommands,
                    pending = Command.PUMP_OFF in snap.pending,
                    prominent = true,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        SolarCard(title = "Recent commands and events") {
            if (recent.isEmpty()) {
                Text(
                    "Nothing recorded yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                recent.forEachIndexed { i, e ->
                    if (i > 0) RowDivider()
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            e.eventType?.title ?: e.type,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            formatAgo(e.timestamp, now),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(Spacing.sm))
    }
}
