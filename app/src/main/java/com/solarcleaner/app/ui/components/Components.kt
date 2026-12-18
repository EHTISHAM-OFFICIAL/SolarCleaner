package com.solarcleaner.app.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.solarcleaner.app.domain.CommandFeedback
import com.solarcleaner.app.domain.FeedbackLevel
import com.solarcleaner.app.ui.theme.SolarColors
import com.solarcleaner.app.ui.theme.SolarShapes
import com.solarcleaner.app.ui.theme.Spacing

@Composable
fun SolarCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    accent: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = SolarShapes.Card,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent?.copy(alpha = 0.55f) ?: MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            if (title != null) {
                Text(
                    title.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
        t.animateFloat(
            initialValue = 1f, targetValue = 0.3f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "alpha",
        ).value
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

@Composable
fun InfoRow(label: String, value: String, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(Spacing.md))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = valueColor)
    }
}

/**
 * Command button. Shows a spinner while the ESP32 has not answered yet,
 * and ignores taps while pending (duplicate-command protection in the UI;
 * the repository enforces it again).
 */
@Composable
fun CommandButton(
    text: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    pending: Boolean = false,
    prominent: Boolean = false,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !pending,
        modifier = modifier.height(if (prominent) 64.dp else Spacing.minTouchTarget),
        shape = SolarShapes.Button,
        colors = ButtonDefaults.buttonColors(
            containerColor = color,
            contentColor = Color(0xFF0A1220),
            disabledContainerColor = color.copy(alpha = if (pending) 0.6f else 0.25f),
            disabledContentColor = Color(0xFF0A1220).copy(alpha = 0.7f),
        ),
    ) {
        if (pending) {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.5.dp, color = Color(0xFF0A1220))
        } else {
            Icon(icon, contentDescription = null, modifier = Modifier.size(if (prominent) 28.dp else 22.dp))
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text,
            style = if (prominent) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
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
            .background(color.copy(alpha = 0.12f), SolarShapes.Button)
            .padding(start = Spacing.md, top = Spacing.xs, bottom = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Icon(icon, null, tint = color)
        Text(feedback.message, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, "Dismiss", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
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
        val grid = Stroke(width = w * 0.018f)
        drawLine(cyan.copy(alpha = 0.55f), Offset(w * 0.41f, h * 0.40f), Offset(w * 0.37f, h * 0.72f), grid.width)
        drawLine(cyan.copy(alpha = 0.55f), Offset(w * 0.59f, h * 0.40f), Offset(w * 0.63f, h * 0.72f), grid.width)
        drawLine(cyan.copy(alpha = 0.55f), Offset(w * 0.18f, h * 0.56f), Offset(w * 0.82f, h * 0.56f), grid.width)
        drawCircle(green, radius = w * 0.075f, center = Offset(w * 0.5f, h * 0.2f))
        val sweep = Path().apply {
            moveTo(w * 0.2f, h * 0.84f)
            quadraticTo(w * 0.5f, h * 0.97f, w * 0.8f, h * 0.84f)
        }
        drawPath(sweep, green, style = Stroke(width = w * 0.045f, cap = StrokeCap.Round))
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier.padding(top = Spacing.sm),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
    )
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
