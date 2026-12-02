package com.moneytrack.app

import android.app.Application
import com.moneytrack.app.data.repository.AppContainer
import com.moneytrack.app.data.repository.DefaultAppContainer

class MoneyTrackApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)
    }
}
