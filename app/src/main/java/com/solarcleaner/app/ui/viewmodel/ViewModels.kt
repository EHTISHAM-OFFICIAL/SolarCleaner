package com.solarcleaner.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.solarcleaner.app.data.db.EventEntity
import com.solarcleaner.app.di.AppContainer
import com.solarcleaner.app.domain.AppSettings
import com.solarcleaner.app.domain.Command
import com.solarcleaner.app.domain.EventFilter
import com.solarcleaner.app.domain.HostValidator
import com.solarcleaner.app.domain.MachineStatus
import com.solarcleaner.app.domain.ThemeMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface TestResult {
    data object Idle : TestResult
    data object Running : TestResult
    data class Success(val status: MachineStatus) : TestResult
    data class Failure(val message: String) : TestResult
}

/** Machine state, commands, connection and settings: shared by dashboard, control, connection, settings. */
class MachineViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.machineRepository

    val snapshot = repo.state

    val settings: StateFlow<AppSettings> = container.settingsStore.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    /** Ticks every second so "x s ago" and stale detection stay honest between polls. */
    val now: StateFlow<Long> = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1000)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), System.currentTimeMillis())

    val apState = container.networkBinder.apState

    val commandCount: StateFlow<Int> = container.historyRepository.commandCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val lastCommand: StateFlow<EventEntity?> = container.historyRepository.lastCommand()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val recent: StateFlow<List<EventEntity>> = container.historyRepository.recent(5)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _test = MutableStateFlow<TestResult>(TestResult.Idle)
    val testResult: StateFlow<TestResult> = _test.asStateFlow()

    fun send(command: Command) = container.machineRepository.send(command)
    fun refresh() = container.machineRepository.refreshNow()
    fun dismissFeedback() = container.machineRepository.dismissFeedback()

    /** Returns an error message, or null when the address was valid and saved. */
    fun saveHost(raw: String): String? {
        val host = HostValidator.normalize(raw)
        if (!HostValidator.isValid(host)) return "Enter a valid IPv4 address, for example 192.168.4.1"
        viewModelScope.launch { container.settingsStore.setHost(host) }
        return null
    }

    fun testConnection(raw: String) {
        val host = HostValidator.normalize(raw)
        if (!HostValidator.isValid(host)) {
            _test.value = TestResult.Failure("Enter a valid IPv4 address first.")
            return
        }
        _test.value = TestResult.Running
        viewModelScope.launch {
            _test.value = repo.testHost(host).fold(
                onSuccess = { TestResult.Success(it) },
                onFailure = { TestResult.Failure(it.message ?: "Test failed.") },
            )
        }
    }

    fun clearTest() { _test.value = TestResult.Idle }

    fun connectToAccessPoint() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            container.networkBinder.connectToAccessPoint()
        }
    }

    fun setAutoMonitor(on: Boolean) = viewModelScope.launch { container.settingsStore.setAutoMonitor(on) }
    fun setInterval(ms: Long) = viewModelScope.launch { container.settingsStore.setRefreshInterval(ms) }
    fun setTheme(mode: ThemeMode) = viewModelScope.launch { container.settingsStore.setTheme(mode) }
    fun clearHistory() = viewModelScope.launch { container.historyRepository.clear() }
}

class HistoryViewModel(private val container: AppContainer) : ViewModel() {
    private val _filter = MutableStateFlow(EventFilter.ALL)
    val filter: StateFlow<EventFilter> = _filter.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val events: StateFlow<List<EventEntity>?> = _filter
        .flatMapLatest { container.historyRepository.events(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun setFilter(f: EventFilter) { _filter.value = f }
    fun clear() = viewModelScope.launch { container.historyRepository.clear() }
}

class AppViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(MachineViewModel::class.java) -> MachineViewModel(container) as T
        modelClass.isAssignableFrom(HistoryViewModel::class.java) -> HistoryViewModel(container) as T
        else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
    }
}
