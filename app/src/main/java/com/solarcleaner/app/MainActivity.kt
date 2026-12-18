package com.solarcleaner.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solarcleaner.app.domain.AppSettings
import com.solarcleaner.app.ui.SolarCleanerRoot
import com.solarcleaner.app.ui.theme.SolarCleanerTheme
import com.solarcleaner.app.ui.viewmodel.AppViewModelFactory

class MainActivity : ComponentActivity() {
    private val container get() = (application as SolarCleanerApp).container

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val factory = AppViewModelFactory(container)
        setContent {
            val settings by container.settingsStore.settings.collectAsStateWithLifecycle(AppSettings())
            SolarCleanerTheme(themeMode = settings.themeMode) {
                SolarCleanerRoot(factory)
            }
        }
    }

    // Poll only while the app is visible: saves battery and avoids background traffic.
    override fun onStart() {
        super.onStart()
        container.machineRepository.setAppActive(true)
    }

    override fun onStop() {
        container.machineRepository.setAppActive(false)
        super.onStop()
    }
}
