package com.solarcleaner.app.di

import android.content.Context
import com.solarcleaner.app.data.db.AppDatabase
import com.solarcleaner.app.data.prefs.SettingsStore
import com.solarcleaner.app.data.remote.Esp32Client
import com.solarcleaner.app.data.remote.NetworkBinder
import com.solarcleaner.app.data.repo.HistoryRepository
import com.solarcleaner.app.data.repo.MachineRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Manual dependency container (no Hilt/Dagger: fewer dependencies, faster builds,
 * easier for a beginner to read).
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val database: AppDatabase = AppDatabase.build(appContext)
    val settingsStore = SettingsStore(appContext)
    val networkBinder = NetworkBinder(appContext).also { it.start() }
    private val esp32Client = Esp32Client(networkBinder)

    val machineRepository = MachineRepository(
        client = esp32Client,
        eventDao = database.eventDao(),
        settingsStore = settingsStore,
        networkBinder = networkBinder,
        scope = appScope,
    )
    val historyRepository = HistoryRepository(database.eventDao())
}
