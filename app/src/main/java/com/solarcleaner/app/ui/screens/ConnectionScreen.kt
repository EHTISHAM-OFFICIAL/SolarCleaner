package com.solarcleaner.app.ui.screens

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solarcleaner.app.data.remote.ApState
import com.solarcleaner.app.domain.Esp32Defaults
import com.solarcleaner.app.domain.LinkState
import com.solarcleaner.app.ui.components.InfoRow
import com.solarcleaner.app.ui.components.RowDivider
import com.solarcleaner.app.ui.components.ScreenHeader
import com.solarcleaner.app.ui.components.SolarCard
import com.solarcleaner.app.ui.components.StatusChip
import com.solarcleaner.app.ui.components.buildMachineView
import com.solarcleaner.app.ui.formatDateTime
import com.solarcleaner.app.ui.theme.SolarColors
import com.solarcleaner.app.ui.theme.SolarShapes
import com.solarcleaner.app.ui.theme.Spacing
import com.solarcleaner.app.ui.viewmodel.MachineViewModel
import com.solarcleaner.app.ui.viewmodel.TestResult

@Composable
fun ConnectionScreen(vm: MachineViewModel, onBack: () -> Unit) {
    val snap by vm.snapshot.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val now by vm.now.collectAsStateWithLifecycle()
    val ap by vm.apState.collectAsStateWithLifecycle()
    val test by vm.testResult.collectAsStateWithLifecycle()
    val view = buildMachineView(snap, now, settings.refreshIntervalMs)
    val context = LocalContext.current

    var hostText by remember { mutableStateOf(settings.host) }
    var hostError by remember { mutableStateOf<String?>(null) }
    var saved by remember { mutableStateOf(false) }
    // Pick up the stored value once it has loaded from DataStore.
    LaunchedEffect(settings.host) { if (!saved) hostText = settings.host }
    LaunchedEffect(Unit) { vm.clearTest() }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screenPadding, vertical = Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        ScreenHeader(
            title = "Connection",
            leading = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
            trailing = { StatusChip(view.linkLabel, view.linkColor) },
        )

        SolarCard(title = "Status", accent = view.linkColor) {
            InfoRow(
                "Phone Wi-Fi",
                if (snap.wifiConnected) "Connected" else "Not connected",
                if (snap.wifiConnected) SolarColors.Ok else SolarColors.Danger,
            )
            RowDivider()
            InfoRow("Last success", snap.lastSuccessAt?.let { formatDateTime(it) } ?: "Never")
            snap.lastError?.let {
                RowDivider()
                InfoRow("Last error", it, SolarColors.Danger)
            }
            Text(
                "The link counts as good only while valid Solar Cleaner status keeps arriving. " +
                    "One reply is not enough: repeated failures mark the link as lost.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (snap.link == LinkState.OFFLINE) {
                Button(
                    onClick = vm::refresh,
                    modifier = Modifier.fillMaxWidth().height(Spacing.minTouchTarget),
                    shape = SolarShapes.Button,
                ) { Text("Reconnect now") }
            }
        }

        SolarCard(title = "ESP32 address") {
            OutlinedTextField(
                value = hostText,
                onValueChange = { hostText = it; hostError = null; saved = false },
                label = { Text("IP address") },
                singleLine = true,
                isError = hostError != null,
                supportingText = { Text(hostError ?: "Default: ${Esp32Defaults.HOST}") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                OutlinedButton(
                    onClick = { vm.testConnection(hostText) },
                    modifier = Modifier.weight(1f).height(Spacing.minTouchTarget),
                    shape = SolarShapes.Button,
                    enabled = test != TestResult.Running,
                ) { Text("Test") }
                Button(
                    onClick = {
                        val err = vm.saveHost(hostText)
                        hostError = err
                        saved = err == null
                    },
                    modifier = Modifier.weight(1f).height(Spacing.minTouchTarget),
                    shape = SolarShapes.Button,
                    colors = ButtonDefaults.buttonColors(containerColor = SolarColors.Cyan, contentColor = SolarColors.Background),
                ) { Text(if (saved) "Saved" else "Save") }
            }
            when (val t = test) {
                TestResult.Idle -> Unit
                TestResult.Running -> Text("Testing…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                is TestResult.Success -> Text(
                    "ESP32 replied. Machine: ${t.status.machine}, motor: ${t.status.motor}.",
                    color = SolarColors.Ok,
                )
                is TestResult.Failure -> Text(t.message, color = SolarColors.Danger)
            }
        }

        SolarCard(title = "Join the machine's Wi-Fi") {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Button(
                    onClick = vm::connectToAccessPoint,
                    enabled = ap != ApState.REQUESTING,
                    modifier = Modifier.fillMaxWidth().height(Spacing.minTouchTarget),
                    shape = SolarShapes.Button,
                ) { Text(if (ap == ApState.REQUESTING) "Waiting for Android…" else "Connect to ${Esp32Defaults.SSID}") }
                when (ap) {
                    ApState.CONNECTED -> Text("Joined ${Esp32Defaults.SSID} for this app.", color = SolarColors.Ok)
                    ApState.FAILED -> Text(
                        "Android could not join the network. Make sure the machine is powered, then try again or join manually in Wi-Fi settings.",
                        color = SolarColors.Danger,
                    )
                    else -> Unit
                }
            }
            OutlinedButton(
                onClick = { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
                modifier = Modifier.fillMaxWidth().height(Spacing.minTouchTarget),
                shape = SolarShapes.Button,
            ) { Text("Open Wi-Fi settings") }

            RowDivider()
            Text("Manual steps", style = MaterialTheme.typography.titleMedium)
            listOf(
                "1. Power on the machine.",
                "2. Open Wi-Fi settings and join \"${Esp32Defaults.SSID}\".",
                "3. Password: ${Esp32Defaults.PASSWORD}",
                "4. If Android says \"No internet, stay connected?\", choose Yes or Keep connection.",
                "5. Come back here and tap Test.",
            ).forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Text(
                "The machine's network has no internet. The app sends its requests over Wi-Fi only, " +
                    "so mobile data is not used for the machine.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(Spacing.sm))
    }
}
