package com.solarcleaner.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.solarcleaner.app.domain.CommandFeedback
import com.solarcleaner.app.domain.FeedbackLevel
import com.solarcleaner.app.ui.theme.SolarColors
import com.solarcleaner.app.ui.theme.SolarShapes
import com.solarcleaner.app.ui.theme.Spacing

/**
 * The basic surface. Title (sentence case, no shouting) on the left and an optional
 * status [trailing] element on the right; content below.
 */
@Composable
fun SolarCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    accent: Color? = null,
    shape: Shape = SolarShapes.Card,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent?.copy(alpha = 0.6f) ?: MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            if (title != null || trailing != null) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        title.orEmpty(),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    trailing?.invoke()
                }
            }
            content()
        }
    }
}

/** Coloured dot that gently pulses when [pulse] is true (used for the live indicator). */
@Composable
fun StatusDot(color: Color, pulse: Boolean = false, size: Dp = 10.dp) {
    val alpha = if (pulse) {
        val t = rememberInfiniteTransition(label = "pulse")
        val a by t.animateFloat(
            initialValue = 1f,
            targetValue = 0.3f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
            label = "alpha",
        )
        a
    } else 1f
    Box(Modifier.size(size).alpha(alpha).background(color, CircleShape))
}

@Composable
fun StatusChip(text: String, color: Color, pulse: Boolean = false) {
    Row(
        Modifier
            .background(color.copy(alpha = 0.14f), SolarShapes.Chip)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StatusDot(color, pulse, 8.dp)
        Text(text, style = MaterialTheme.typography.labelLarge, color = color)
    }
}

/** One label/value line. Put [RowDivider] between lines. */
@Composable
fun InfoRow(label: String, value: String, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(Spacing.md))
        Text(
            value,
            modifier = Modifier.weight(1f, fill = false),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = valueColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun RowDivider() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
}

/**
 * Command button. Shows a spinner while the ESP32 has not answered yet, and ignores taps
 * while pending (duplicate-command protection in the UI; the repository enforces it again).
 */
@Composable
fun CommandButton(
    text: String,
    icon: ImageVector?,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    pending: Boolean = false,
    prominent: Boolean = false,
    contentColor: Color = Color(0xFF06101F),
) {
    Button(
        onClick = onClick,
        enabled = enabled && !pending,
        modifier = modifier.height(if (prominent) 64.dp else Spacing.minTouchTarget),
        shape = SolarShapes.Button,
        colors = ButtonDefaults.buttonColors(
            containerColor = color,
            contentColor = contentColor,
            disabledContainerColor = color.copy(alpha = if (pending) 0.65f else 0.22f),
            disabledContentColor = contentColor.copy(alpha = 0.7f),
        ),
    ) {
        if (pending) {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.5.dp, color = contentColor)
            Spacer(Modifier.width(8.dp))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(if (prominent) 28.dp else 22.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text,
            style = if (prominent) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun FeedbackBanner(feedback: CommandFeedback, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val (color, icon) = when (feedback.level) {
        FeedbackLevel.SUCCESS -> SolarColors.Ok to Icons.Filled.CheckCircle
        FeedbackLevel.WARNING -> SolarColors.Warning to Icons.Filled.WarningAmber
        FeedbackLevel.ERROR -> SolarColors.Danger to Icons.Filled.ErrorOutline
    }
    Row(
        modifier
            .fillMaxWidth()
            .background(color.copy(alpha = 0.13f), SolarShapes.Button)
            .padding(start = Spacing.md, top = Spacing.xs, bottom = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Icon(icon, null, tint = color)
        Text(
            feedback.message,
            Modifier.weight(1f).padding(vertical = Spacing.xs),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        IconButton(onClick = onDismiss) {
            Icon(Icons.Filled.Close, "Dismiss", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** A calm inline notice (warnings, stale data). */
@Composable
fun NoticeCard(text: String, color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .background(color.copy(alpha = 0.12f), SolarShapes.Card)
            .padding(Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(Icons.Filled.WarningAmber, null, tint = color)
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

/** Custom vector logo: solar panel, sun and a cleaning sweep. Drawn with Canvas, no image files. */
@Composable
fun LogoMark(size: Dp, modifier: Modifier = Modifier) {
    val cyan = SolarColors.Cyan
    val green = SolarColors.Green
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val panel = Path().apply {
            moveTo(w * 0.22f, h * 0.40f)
            lineTo(w * 0.78f, h * 0.40f)
            lineTo(w * 0.86f, h * 0.72f)
            lineTo(w * 0.14f, h * 0.72f)
            close()
        }
        drawPath(panel, Color(0xFF13233B))
        drawPath(panel, cyan, style = Stroke(width = w * 0.035f))
        val gridWidth = w * 0.018f
        drawLine(cyan.copy(alpha = 0.55f), Offset(w * 0.41f, h * 0.40f), Offset(w * 0.37f, h * 0.72f), gridWidth)
        drawLine(cyan.copy(alpha = 0.55f), Offset(w * 0.59f, h * 0.40f), Offset(w * 0.63f, h * 0.72f), gridWidth)
        drawLine(cyan.copy(alpha = 0.55f), Offset(w * 0.18f, h * 0.56f), Offset(w * 0.82f, h * 0.56f), gridWidth)
        drawCircle(green, radius = w * 0.075f, center = Offset(w * 0.5f, h * 0.2f))
        val sweep = Path().apply {
            moveTo(w * 0.2f, h * 0.84f)
            quadraticTo(w * 0.5f, h * 0.97f, w * 0.8f, h * 0.84f)
        }
        drawPath(sweep, green, style = Stroke(width = w * 0.045f, cap = StrokeCap.Round))
    }
}

@Composable
fun EmptyState(title: String, message: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        LogoMark(72.dp, Modifier.alpha(0.6f))
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Live diagram of the machine. Everything that moves reflects real ESP32 telemetry:
 *  - the lead-screw threads turn only while the motor is reported running,
 *  - droplets fall only while the pump is reported on,
 *  - an end stop lights up only while its limit switch is reported active.
 * When [live] is false (no fresh data) the drawing is dimmed and nothing moves.
 */
@Composable
fun MachineSchematic(
    live: Boolean,
    motorRunning: Boolean,
    pumpOn: Boolean,
    leftActive: Boolean,
    rightActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "rig")
    val thread by transition.animateFloat(
        initialValue = 0f,
        targetValue = 14f,
        animationSpec = infiniteRepeatable(tween(550, easing = LinearEasing)),
        label = "thread",
    )
    val drop by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing)),
        label = "drop",
    )
    val body = MaterialTheme.colorScheme.surfaceVariant
    val line = MaterialTheme.colorScheme.outline
    val faint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    val cells = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val water = MaterialTheme.colorScheme.primary
    val amber = SolarColors.Warning

    Canvas(
        modifier
            .fillMaxWidth()
            .aspectRatio(600f / 170f)
            .alpha(if (live) 1f else 0.4f),
    ) {
        val s = size.width / 600f
        // panel body with cell grid
        drawRoundRect(body, Offset(22f * s, 6f * s), Size(556f * s, 112f * s), CornerRadius(12f * s))
        var gx = 22f + 112f
        while (gx < 578f) {
            drawLine(cells, Offset(gx * s, 6f * s), Offset(gx * s, 118f * s), 1.5f * s)
            gx += 112f
        }
        drawLine(cells, Offset(22f * s, 62f * s), Offset(578f * s, 62f * s), 1.5f * s)
        // water droplets (pump on)
        if (live && pumpOn) {
            val xs = floatArrayOf(110f, 190f, 270f, 350f, 430f, 500f)
            val offsets = floatArrayOf(0f, 0.17f, 0.4f, 0.07f, 0.57f, 0.3f)
            for (i in xs.indices) {
                val p = (drop + offsets[i]) % 1f
                val a = when {
                    p < 0.15f -> p / 0.15f
                    p > 0.85f -> (1f - p) / 0.15f
                    else -> 1f
                }
                drawCircle(water.copy(alpha = 0.9f * a), 5.5f * s, Offset(xs[i] * s, (16f + 94f * p) * s))
            }
        }
        // lead screw with threads
        drawRoundRect(line, Offset(48f * s, 138f * s), Size(504f * s, 14f * s), CornerRadius(7f * s))
        val clip = Path().apply {
            addRoundRect(RoundRect(48f * s, 138f * s, 552f * s, 152f * s, 7f * s, 7f * s))
        }
        clipPath(clip) {
            val shift = if (live && motorRunning) thread else 0f
            var x = 34f
            while (x < 566f) {
                val x0 = (x + shift) * s
                drawLine(faint, Offset(x0, 154f * s), Offset(x0 + 14f * s, 136f * s), 2.2f * s)
                x += 14f
            }
        }
        // end stops (limit switches)
        val stops = listOf(20f to leftActive, 558f to rightActive)
        for ((x, active) in stops) {
            val lit = live && active
            drawRoundRect(if (lit) amber else line, Offset(x * s, 126f * s), Size(22f * s, 38f * s), CornerRadius(6f * s))
            drawRoundRect(
                if (lit) amber else faint, Offset(x * s, 126f * s), Size(22f * s, 38f * s), CornerRadius(6f * s),
                style = Stroke(width = 1.5f * s),
            )
        }
    }
}
