package com.moneytrack.app

import android.app.Application
import com.moneytrack.app.data.repository.AppContainer
import com.moneytrack.app.data.repository.DefaultAppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MoneyTrackApp : Application() {
    lateinit var container: AppContainer
        private set

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)
        applicationScope.launch {
            container.categoryRepository.ensureDefaultCategoriesSeeded()
        }
    }
}
