package com.moneytrack.app.data.preferences

import com.moneytrack.app.domain.model.AppLanguage
import com.moneytrack.app.domain.model.CurrencyCode
import com.moneytrack.app.domain.model.ThemeMode

object PreferencesConfig {
    const val DATASTORE_NAME = "moneytrack_preferences"
    val DEFAULT_CURRENCY = CurrencyCode.COP
    val DEFAULT_THEME_MODE = ThemeMode.SYSTEM
    val DEFAULT_LANGUAGE = AppLanguage.SYSTEM
}
