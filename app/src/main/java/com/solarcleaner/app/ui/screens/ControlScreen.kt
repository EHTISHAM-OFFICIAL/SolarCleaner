package com.solarcleaner.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solarcleaner.app.domain.Command
import com.solarcleaner.app.ui.components.CommandButton
import com.solarcleaner.app.ui.components.FeedbackBanner
import com.solarcleaner.app.ui.components.InfoRow
import com.solarcleaner.app.ui.components.SolarCard
import com.solarcleaner.app.ui.components.StatusChip
import com.solarcleaner.app.ui.components.buildMachineView
import com.solarcleaner.app.ui.formatAgo
import com.solarcleaner.app.ui.theme.SolarColors
import com.solarcleaner.app.ui.theme.Spacing
import com.solarcleaner.app.ui.viewmodel.MachineViewModel

@Composable
fun ControlScreen(vm: MachineViewModel) {
    val snap by vm.snapshot.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val now by vm.now.collectAsStateWithLifecycle()
    val view = buildMachineView(snap, now, settings.refreshIntervalMs)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screenPadding, vertical = Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        Text("Machine control", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)

        // STOP first and largest: always reachable, never disabled by connection state.
        SolarCard(accent = SolarColors.DangerStrong) {
            CommandButton(
                text = "STOP",
                icon = Icons.Filled.Stop,
                color = SolarColors.DangerStrong,
                onClick = { vm.send(Command.MOTOR_STOP) },
                modifier = Modifier.fillMaxWidth(),
                pending = Command.MOTOR_STOP in snap.pending,
                prominent = true,
            )
            Text(
                "STOP is always available. It is only reported as done after the ESP32 confirms it. " +
                    "Keep the physical emergency stop within reach.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        snap.feedback?.let { FeedbackBanner(it, onDismiss = vm::dismissFeedback) }
        view.banner?.let { SolarCard(accent = SolarColors.Warning) { Text(it, style = MaterialTheme.typography.bodyMedium) } }

        SolarCard(title = "Cleaning operation") {
            CommandButton(
                text = "START CLEANING",
                icon = Icons.Filled.PlayArrow,
                color = SolarColors.Green,
                onClick = { vm.send(Command.MOTOR_START) },
                modifier = Modifier.fillMaxWidth(),
                enabled = view.canIssueCommands,
                pending = Command.MOTOR_START in snap.pending,
            )
            if (!view.canIssueCommands) {
                Text(
                    "Start is disabled until live, recent data is received from the ESP32.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        SolarCard(title = "Water pump") {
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

        SolarCard(title = "Current state") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Machine", color = MaterialTheme.colorScheme.onSurfaceVariant)
                StatusChip(view.machineLabel, view.machineColor)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Motor", color = MaterialTheme.colorScheme.onSurfaceVariant)
                StatusChip(view.motorLabel, view.motorColor)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Pump", color = MaterialTheme.colorScheme.onSurfaceVariant)
                StatusChip(view.pumpLabel, view.pumpColor)
            }
            InfoRow("Last update", snap.lastSuccessAt?.let { formatAgo(it, now) } ?: "Never")
        }
    }
}
