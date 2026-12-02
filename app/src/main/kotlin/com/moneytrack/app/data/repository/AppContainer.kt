package com.moneytrack.app.data.repository

import android.content.Context

/**
 * Contenedor de dependencias de la aplicación siguiendo el patrón MVVM.
 * En las tareas posteriores expondrá la base de datos Room, DAOs, DataStore y repositorios.
 */
interface AppContainer {
    val appContext: Context
}

class DefaultAppContainer(
    private val context: Context
) : AppContainer {
    override val appContext: Context
        get() = context.applicationContext
}
