package com.solarcleaner.app.domain

/** Fixed facts about the machine's Wi-Fi access point (from the project brief). */
object Esp32Defaults {
    const val SSID = "SolarCleaner_ESP32"
    const val PASSWORD = "Solar1234"
    const val HOST = "192.168.4.1"
}

enum class ThemeMode { SYSTEM, DARK, LIGHT }

data class AppSettings(
    val host: String = Esp32Defaults.HOST,
    val autoMonitor: Boolean = true,
    val refreshIntervalMs: Long = 2000L,
    val themeMode: ThemeMode = ThemeMode.DARK,
) {
    companion object {
        val INTERVAL_OPTIONS = listOf(1000L, 2000L, 5000L, 10000L)
    }
}

/** The four commands of the existing ESP32 API. */
enum class Command(val path: String, val label: String, val eventType: EventType) {
    MOTOR_START("/api/motor/start", "Start", EventType.MOTOR_START),
    MOTOR_STOP("/api/motor/stop", "Stop", EventType.MOTOR_STOP),
    PUMP_ON("/api/pump/on", "Pump On", EventType.PUMP_ON),
    PUMP_OFF("/api/pump/off", "Pump Off", EventType.PUMP_OFF),
}

/** Exactly the fields of GET /api/status. Nothing is invented. */
data class MachineStatus(
    val connected: Boolean,
    val motor: String,
    val pump: Boolean,
    val leftLimit: Boolean,
    val rightLimit: Boolean,
    val machine: String,
)

enum class LinkState { CHECKING, ONLINE, OFFLINE }

/** How trustworthy the numbers on screen are right now. */
enum class Freshness { NO_DATA, LIVE, STALE, UNKNOWN }

enum class FeedbackLevel { SUCCESS, WARNING, ERROR }

data class CommandFeedback(
    val command: Command,
    val level: FeedbackLevel,
    val message: String,
    val at: Long,
)

data class MachineSnapshot(
    val status: MachineStatus? = null,
    val lastSuccessAt: Long? = null,
    val link: LinkState = LinkState.CHECKING,
    val lastError: String? = null,
    val consecutiveFailures: Int = 0,
    val pending: Set<Command> = emptySet(),
    val feedback: CommandFeedback? = null,
    val wifiConnected: Boolean = false,
    val polling: Boolean = false,
)

enum class EventType(val title: String) {
    MOTOR_START("Start Command"),
    MOTOR_STOP("Stop Command"),
    PUMP_ON("Pump On"),
    PUMP_OFF("Pump Off"),
    CONNECTED("Connected"),
    DISCONNECTED("Disconnected"),
    COMMUNICATION_ERROR("Communication Error"),
    COMMAND_FAILED("Command Failed"),
    MACHINE_STATE("Machine State Change");

    companion object {
        val COMMANDS = setOf(MOTOR_START, MOTOR_STOP, PUMP_ON, PUMP_OFF)
    }
}

enum class EventFilter(val label: String, val types: Set<EventType>) {
    ALL("All", EventType.values().toSet()),
    COMMANDS("Commands", EventType.COMMANDS + EventType.COMMAND_FAILED),
    CONNECTION("Connection", setOf(EventType.CONNECTED, EventType.DISCONNECTED, EventType.MACHINE_STATE)),
    ERRORS("Errors", setOf(EventType.COMMUNICATION_ERROR, EventType.COMMAND_FAILED)),
}

object HostValidator {
    private val ipv4 = Regex("""^(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})(:(\d{1,5}))?$""")

    fun normalize(raw: String): String = raw.trim().removePrefix("http://").trimEnd('/')

    fun isValid(host: String): Boolean {
        val m = ipv4.matchEntire(host) ?: return false
        if ((1..4).any { m.groupValues[it].toInt() > 255 }) return false
        val port = m.groupValues[6]
        return port.isEmpty() || port.toInt() in 1..65535
    }
}
