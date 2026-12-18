package com.solarcleaner.app

import android.app.Application
import com.solarcleaner.app.di.AppContainer

class SolarCleanerApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
