package com.solarcleaner.app.data.repo

import com.solarcleaner.app.data.db.EventDao
import com.solarcleaner.app.data.db.EventEntity
import com.solarcleaner.app.data.prefs.SettingsStore
import com.solarcleaner.app.data.remote.Esp32Client
import com.solarcleaner.app.data.remote.NetworkBinder
import com.solarcleaner.app.domain.AppSettings
import com.solarcleaner.app.domain.Command
import com.solarcleaner.app.domain.CommandFeedback
import com.solarcleaner.app.domain.EventType
import com.solarcleaner.app.domain.FeedbackLevel
import com.solarcleaner.app.domain.Freshness
import com.solarcleaner.app.domain.LinkState
import com.solarcleaner.app.domain.MachineSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Single source of truth for the machine. Owns polling, command safety rules and
 * event logging. Only events that were actually observed or confirmed are recorded.
 *
 * Safety notes:
 *  - The ESP32 firmware stays in charge of limits and motion. This class only relays.
 *  - A failed request never marks the motor as stopped; the state becomes "unknown".
 *  - Nothing here ever sends a command on its own (no auto restart after reconnect).
 */
class MachineRepository(
    private val client: Esp32Client,
    private val eventDao: EventDao,
    private val settingsStore: SettingsStore,
    private val networkBinder: NetworkBinder,
    private val scope: CoroutineScope,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    companion object {
        /** Consecutive failed polls before the link is declared lost. */
        const val FAILURES_BEFORE_OFFLINE = 2
    }

    private val _state = MutableStateFlow(MachineSnapshot())
    val state: StateFlow<MachineSnapshot> = _state.asStateFlow()

    private val pollMutex = Mutex()
    private var pollJob: Job? = null
    private var appActive = false

    init {
        // Reflect phone Wi-Fi presence in the snapshot, and re-check right away when it changes.
        scope.launch {
            networkBinder.activeNetwork.collect { net ->
                _state.update { it.copy(wifiConnected = net != null) }
                if (net != null && appActive) refreshNow()
            }
        }
        // Restart the loop when the user edits host / monitoring / interval.
        scope.launch {
            var last: AppSettings? = null
            settingsStore.settings.collect { s ->
                val old = last
                last = s
                if (old != null && old.host != s.host) {
                    // A different machine address: old readings no longer apply.
                    _state.update { it.copy(status = null, lastSuccessAt = null, link = LinkState.CHECKING) }
                }
                restartPolling()
            }
        }
    }

    /** Called from the activity lifecycle: poll only while the app is visible. */
    fun setAppActive(active: Boolean) {
        appActive = active
        restartPolling()
    }

    private fun restartPolling() {
        pollJob?.cancel()
        pollJob = null
        if (!appActive) {
            _state.update { it.copy(polling = false) }
            return
        }
        pollJob = scope.launch {
            val settings = settingsStore.settings.first()
            if (!settings.autoMonitor) {
                _state.update { it.copy(polling = false) }
                pollOnce() // one reading so the screen is not empty
                return@launch
            }
            _state.update { it.copy(polling = true) }
            while (true) {
                pollOnce()
                delay(settingsStore.settings.first().refreshIntervalMs)
            }
        }
    }

    /** Manual refresh. Skipped if a request is already in flight (no overlapping calls). */
    fun refreshNow() {
        scope.launch { pollOnce() }
    }

    private suspend fun pollOnce() {
        if (!pollMutex.tryLock()) return
        try {
            val host = settingsStore.settings.first().host
            client.fetchStatus(host).fold(
                onSuccess = { onStatus(it) },
                onFailure = { onPollFailure(it.message ?: "Unknown error") },
            )
        } finally {
            pollMutex.unlock()
        }
    }

    private suspend fun onStatus(status: com.solarcleaner.app.domain.MachineStatus) {
        val now = clock()
        val before = _state.value
        _state.update {
            it.copy(
                status = status,
                lastSuccessAt = now,
                link = LinkState.ONLINE,
                lastError = null,
                consecutiveFailures = 0,
            )
        }
        if (before.link != LinkState.ONLINE) {
            log(EventType.CONNECTED, "ESP32 responded. Machine: ${status.machine}, motor: ${status.motor}.")
        }
        val prev = before.status
        if (prev != null && before.link == LinkState.ONLINE &&
            (prev.machine != status.machine || prev.motor != status.motor)
        ) {
            log(
                EventType.MACHINE_STATE,
                "Machine ${prev.machine} → ${status.machine}, motor ${prev.motor} → ${status.motor}.",
            )
        }
    }

    private suspend fun onPollFailure(message: String) {
        val before = _state.value
        val failures = before.consecutiveFailures + 1
        val goOffline = failures >= FAILURES_BEFORE_OFFLINE
        _state.update {
            it.copy(
                consecutiveFailures = failures,
                lastError = message,
                link = if (goOffline) LinkState.OFFLINE else it.link,
            )
        }
        // Log once per outage, not once per poll, so history stays readable.
        if (goOffline && before.link != LinkState.OFFLINE) {
            log(EventType.DISCONNECTED, "Lost communication with the ESP32. Machine state is unknown.")
            log(EventType.COMMUNICATION_ERROR, message)
        }
    }

    /**
     * Sends a command. Duplicate taps of the same command are ignored while it is in flight.
     * STOP is never blocked by other commands.
     */
    fun send(command: Command) {
        val current = _state.value
        if (command in current.pending) return
        if (command == Command.MOTOR_START && Command.MOTOR_STOP in current.pending) return
        _state.update { it.copy(pending = it.pending + command, feedback = null) }
        scope.launch {
            val host = settingsStore.settings.first().host
            val result = client.send(host, command)
            val now = clock()
            result.fold(
                onSuccess = { ack ->
                    log(command.eventType, "ESP32 confirmed ${command.label} (HTTP ${ack.code}, success:true).")
                    // The reply carries the machine state after the command: real ESP32 data.
                    ack.status?.let { onStatus(it) }
                    _state.update {
                        it.copy(
                            pending = it.pending - command,
                            feedback = CommandFeedback(
                                command, FeedbackLevel.SUCCESS,
                                "ESP32 confirmed: ${command.label}. Checking machine status…", now,
                            ),
                        )
                    }
                    pollOnce()
                },
                onFailure = { e ->
                    val msg = e.message ?: "Command failed."
                    log(EventType.COMMAND_FAILED, "${command.label} not confirmed: $msg")
                    val extra = if (command == Command.MOTOR_STOP) {
                        " The machine may still be running. Use the physical emergency stop if needed."
                    } else {
                        " The machine state is unknown."
                    }
                    _state.update {
                        it.copy(
                            pending = it.pending - command,
                            feedback = CommandFeedback(
                                command, FeedbackLevel.ERROR, "${command.label} NOT confirmed. $msg$extra", now,
                            ),
                        )
                    }
                },
            )
        }
    }

    /** One-off connection test of an address (does not touch the live snapshot or history). */
    suspend fun testHost(host: String) = client.fetchStatus(host)

    fun dismissFeedback() {
        _state.update { it.copy(feedback = null) }
    }

    private suspend fun log(type: EventType, message: String) {
        eventDao.insert(EventEntity(timestamp = clock(), type = type.name, message = message))
        eventDao.prune()
    }

    /** Freshness of the displayed values given the current time. */
    fun freshness(snapshot: MachineSnapshot, now: Long, intervalMs: Long): Freshness = freshnessOf(snapshot, now, intervalMs)
}

/** Pure function so it can be unit-tested. */
fun freshnessOf(snapshot: MachineSnapshot, now: Long, intervalMs: Long): Freshness {
    val last = snapshot.lastSuccessAt ?: return Freshness.NO_DATA
    if (snapshot.link == LinkState.OFFLINE) return Freshness.UNKNOWN
    val staleAfter = maxOf(intervalMs * 3, 6000L)
    return if (now - last > staleAfter) Freshness.STALE else Freshness.LIVE
}
