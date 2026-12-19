package com.solarcleaner.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.solarcleaner.app.ui.theme.SolarShapes

/**
 * Two-option switch for On/Off style commands.
 *
 * [selectedIndex] must come from what the ESP32 REPORTS (null when unknown), never from what
 * the user just tapped, so the control can never claim a state the machine has not confirmed.
 * A tap sends a command; the highlight only moves once the ESP32's status shows the change.
 * [pendingIndex] shows a spinner on the option whose command is still waiting for a reply.
 */
@Composable
fun SegmentedSwitch(
    options: List<String>,
    selectedIndex: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    pendingIndex: Int? = null,
) {
    Row(
        modifier
            .background(MaterialTheme.colorScheme.background, SolarShapes.Button)
            .border(1.dp, MaterialTheme.colorScheme.outline, SolarShapes.Button)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        options.forEachIndexed { i, label ->
            val selected = selectedIndex == i
            val pending = pendingIndex == i
            Box(
                Modifier
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (selected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                    .clickable(enabled = enabled && !selected && pendingIndex == null) { onSelect(i) }
                    .alpha(if (enabled || selected) 1f else 0.45f)
                    .width(72.dp)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (pending) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
