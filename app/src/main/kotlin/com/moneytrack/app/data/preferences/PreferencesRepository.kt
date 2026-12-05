package com.moneytrack.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.moneytrack.app.domain.model.AppLanguage
import com.moneytrack.app.domain.model.CurrencyCode
import com.moneytrack.app.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.moneyTrackDataStore: DataStore<Preferences> by preferencesDataStore(
    name = PreferencesConfig.DATASTORE_NAME
)

data class UserPreferences(
    val currency: CurrencyCode = PreferencesConfig.DEFAULT_CURRENCY,
    val themeMode: ThemeMode = PreferencesConfig.DEFAULT_THEME_MODE,
    val language: AppLanguage = PreferencesConfig.DEFAULT_LANGUAGE
)

interface PreferencesRepository {
    val userPreferences: Flow<UserPreferences>
    suspend fun setCurrency(currency: CurrencyCode)
    suspend fun setThemeMode(themeMode: ThemeMode)
    suspend fun setLanguage(language: AppLanguage) {}
    suspend fun resetToDefaults()
}

class DataStorePreferencesRepository(
    private val dataStore: DataStore<Preferences>
) : PreferencesRepository {

    constructor(context: Context) : this(context.applicationContext.moneyTrackDataStore)

    override val userPreferences: Flow<UserPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            val currencyName = preferences[CURRENCY_KEY]
            val themeName = preferences[THEME_MODE_KEY]
            val languageName = preferences[LANGUAGE_KEY]

            val currency = currencyName
                ?.let { name -> runCatching { CurrencyCode.valueOf(name) }.getOrNull() }
                ?: PreferencesConfig.DEFAULT_CURRENCY

            val themeMode = themeName
                ?.let { name -> runCatching { ThemeMode.valueOf(name) }.getOrNull() }
                ?: PreferencesConfig.DEFAULT_THEME_MODE

            val language = languageName
                ?.let { name -> runCatching { AppLanguage.valueOf(name) }.getOrNull() }
                ?: PreferencesConfig.DEFAULT_LANGUAGE

            UserPreferences(
                currency = currency,
                themeMode = themeMode,
                language = language
            )
        }

    override suspend fun setCurrency(currency: CurrencyCode) {
        dataStore.edit { preferences ->
            preferences[CURRENCY_KEY] = currency.name
        }
    }

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        dataStore.edit { preferences ->
            preferences[THEME_MODE_KEY] = themeMode.name
        }
    }

    override suspend fun setLanguage(language: AppLanguage) {
        dataStore.edit { preferences ->
            preferences[LANGUAGE_KEY] = language.name
        }
    }

    override suspend fun resetToDefaults() {
        dataStore.edit { preferences ->
            preferences.clear()
        }
    }

    private companion object {
        val CURRENCY_KEY = stringPreferencesKey("currency_code")
        val THEME_MODE_KEY = stringPreferencesKey("theme_mode")
        val LANGUAGE_KEY = stringPreferencesKey("app_language")
    }
}
