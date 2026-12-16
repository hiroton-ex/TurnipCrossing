package com.example.turnipcrossing

import android.app.Application
import com.example.turnipcrossing.data.AppContainer

class TurnipApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.settings.applySavedLanguage()
    }
}
