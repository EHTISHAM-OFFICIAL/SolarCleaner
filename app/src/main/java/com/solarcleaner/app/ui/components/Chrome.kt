package com.solarcleaner.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.solarcleaner.app.domain.Command
import com.solarcleaner.app.domain.MachineSnapshot
import com.solarcleaner.app.ui.theme.SolarColors
import com.solarcleaner.app.ui.theme.Spacing

/** Page title with an optional right-hand element (status chip, buttons). */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().padding(top = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        leading?.invoke()
        Text(
            title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        trailing?.invoke()
    }
}

/**
 * Start and Stop pinned above the navigation bar on Dashboard and Control, so Stop is always
 * reachable without scrolling. Command results appear here too, right where the finger is.
 * STOP is never disabled; START needs live data from the ESP32.
 */
@Composable
fun ControlDock(
    snapshot: MachineSnapshot,
    canStart: Boolean,
    onSend: (Command) -> Unit,
    onDismissFeedback: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 10.dp) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Column(
                Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                snapshot.feedback?.let { FeedbackBanner(it, onDismiss = onDismissFeedback) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    CommandButton(
                        text = "Start",
                        icon = Icons.Filled.PlayArrow,
                        color = SolarColors.Green,
                        onClick = { onSend(Command.MOTOR_START) },
                        modifier = Modifier.weight(1f),
                        enabled = canStart,
                        pending = Command.MOTOR_START in snapshot.pending,
                    )
                    CommandButton(
                        text = "Stop",
                        icon = Icons.Filled.Stop,
                        color = SolarColors.DangerStrong,
                        onClick = { onSend(Command.MOTOR_STOP) },
                        modifier = Modifier.weight(1f),
                        pending = Command.MOTOR_STOP in snapshot.pending,
                        contentColor = Color.White,
                    )
                }
            }
        }
    }
}

/** Floating Stop for screens that do not show the dock (History, Connection, Settings). */
@Composable
fun StopFab(onClick: () -> Unit, pending: Boolean) {
    ExtendedFloatingActionButton(
        onClick = { if (!pending) onClick() },
        containerColor = SolarColors.DangerStrong,
        contentColor = Color.White,
    ) {
        Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(8.dp))
        Text(if (pending) "Stopping…" else "Stop", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}
