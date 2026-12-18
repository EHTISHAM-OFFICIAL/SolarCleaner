package com.solarcleaner.app.ui.components

import androidx.compose.ui.graphics.Color
import com.solarcleaner.app.data.repo.freshnessOf
import com.solarcleaner.app.domain.Freshness
import com.solarcleaner.app.domain.LinkState
import com.solarcleaner.app.domain.MachineSnapshot
import com.solarcleaner.app.ui.capitalizeWords
import com.solarcleaner.app.ui.theme.SolarColors

/**
 * Labels for the two limit switches. The firmware reports "leftLimit" / "rightLimit".
 * The brief calls them upper / lower, but the mapping is NOT confirmed by firmware,
 * so the app shows the API names. Change these two strings once the mapping is known.
 */
object LimitLabels {
    const val FIRST = "Left limit switch"
    const val FIRST_API = "leftLimit"
    const val SECOND = "Right limit switch"
    const val SECOND_API = "rightLimit"
}

/** Everything the UI needs to render machine data honestly. */
data class MachineView(
    val freshness: Freshness,
    val linkLabel: String,
    val linkColor: Color,
    val machineLabel: String,
    val machineColor: Color,
    val motorLabel: String,
    val motorColor: Color,
    val pumpLabel: String,
    val pumpColor: Color,
    /** True when values on screen are real and recent. */
    val trusted: Boolean,
    /** True when it is reasonable to allow START / pump commands. STOP ignores this. */
    val canIssueCommands: Boolean,
    val banner: String?,
)

fun buildMachineView(s: MachineSnapshot, now: Long, intervalMs: Long): MachineView {
    val freshness = freshnessOf(s, now, intervalMs)
    val trusted = freshness == Freshness.LIVE && s.status != null
    val st = s.status

    val (linkLabel, linkColor) = when {
        s.link == LinkState.OFFLINE -> "Disconnected" to SolarColors.Danger
        s.link == LinkState.CHECKING && st == null -> "Connecting…" to SolarColors.Warning
        freshness == Freshness.STALE -> "Stale" to SolarColors.Warning
        else -> "Connected" to SolarColors.Ok
    }

    val unknown = "Unknown" to SolarColors.Unknown
    val machine = if (!trusted || st == null) unknown else {
        val m = st.machine.lowercase()
        st.machine.capitalizeWords() to when (m) {
            "error" -> SolarColors.Danger
            "busy", "running", "cleaning" -> SolarColors.Cyan
            "idle", "ready" -> SolarColors.Ok
            else -> SolarColors.Warning
        }
    }
    val motor = if (!trusted || st == null) unknown else {
        st.motor.capitalizeWords() to (if (st.motor.equals("stopped", true)) SolarColors.Ok else SolarColors.Cyan)
    }
    val pump = if (!trusted || st == null) unknown else {
        (if (st.pump) "On" else "Off") to (if (st.pump) SolarColors.Cyan else SolarColors.TextMuted)
    }

    val banner = when {
        s.link == LinkState.OFFLINE ->
            "Communication lost. Machine state is UNKNOWN. A failed request does not mean the motor stopped."
        freshness == Freshness.STALE -> "No recent update. Values shown may be outdated."
        st == null && s.link != LinkState.OFFLINE -> null
        st != null && !st.connected -> "ESP32 reports the machine side as not connected."
        else -> null
    }

    return MachineView(
        freshness = freshness,
        linkLabel = linkLabel,
        linkColor = linkColor,
        machineLabel = machine.first,
        machineColor = machine.second,
        motorLabel = motor.first,
        motorColor = motor.second,
        pumpLabel = pump.first,
        pumpColor = pump.second,
        trusted = trusted,
        canIssueCommands = trusted,
        banner = banner,
    )
}
