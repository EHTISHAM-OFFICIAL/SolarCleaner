package com.solarcleaner.app.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solarcleaner.app.BuildConfig
import com.solarcleaner.app.domain.AppSettings
import com.solarcleaner.app.domain.Esp32Defaults
import com.solarcleaner.app.domain.ThemeMode
import com.solarcleaner.app.ui.components.InfoRow
import com.solarcleaner.app.ui.components.RowDivider
import com.solarcleaner.app.ui.components.ScreenHeader
import com.solarcleaner.app.ui.components.SolarCard
import com.solarcleaner.app.ui.theme.SolarColors
import com.solarcleaner.app.ui.theme.Spacing
import com.solarcleaner.app.ui.viewmodel.MachineViewModel

@Composable
fun SettingsScreen(vm: MachineViewModel, onOpenConnection: () -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    var confirmClear by remember { mutableStateOf(false) }
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primary,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
    )

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screenPadding, vertical = Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        ScreenHeader(title = "Settings")

        SolarCard(title = "Machine connection") {
            Column(Modifier.clickable(onClick = onOpenConnection), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                InfoRow("ESP32 address", settings.host)
                RowDivider()
                InfoRow("Wi-Fi network", Esp32Defaults.SSID)
                RowDivider()
                InfoRow("Wi-Fi password", Esp32Defaults.PASSWORD)
            }
            OutlinedButton(onClick = onOpenConnection, modifier = Modifier.fillMaxWidth()) {
                Text("Edit address and test connection")
            }
        }

        SolarCard(title = "Monitoring") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text("Automatic status monitoring", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Checks the machine only while the app is open.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = settings.autoMonitor, onCheckedChange = { vm.setAutoMonitor(it) })
            }
            RowDivider()
            Text("Refresh interval", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                AppSettings.INTERVAL_OPTIONS.forEach { ms ->
                    FilterChip(
                        selected = settings.refreshIntervalMs == ms,
                        onClick = { vm.setInterval(ms) },
                        enabled = settings.autoMonitor,
                        label = { Text("${ms / 1000} s") },
                        colors = chipColors,
                    )
                }
            }
        }

        SolarCard(title = "Appearance") {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                ThemeMode.values().forEach { mode ->
                    FilterChip(
                        selected = settings.themeMode == mode,
                        onClick = { vm.setTheme(mode) },
                        label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) },
                        colors = chipColors,
                    )
                }
            }
        }

        SolarCard(title = "Data") {
            OutlinedButton(onClick = { confirmClear = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Clear operation history", color = SolarColors.Danger)
            }
        }

        SolarCard(title = "About") {
            InfoRow("Application", "Solar Cleaner")
            RowDivider()
            InfoRow("Version", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            Text(
                "Works fully offline. The ESP32 firmware controls the motor, limits and safety. " +
                    "This app sends commands and shows what the ESP32 reports. It is not an emergency stop.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(Spacing.sm))
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear history?") },
            text = { Text("All recorded events will be permanently deleted from this phone.") },
            confirmButton = {
                TextButton(onClick = { vm.clearHistory(); confirmClear = false }) { Text("Clear", color = SolarColors.Danger) }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } },
        )
    }
}
