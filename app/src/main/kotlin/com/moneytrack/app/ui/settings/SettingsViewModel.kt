package com.moneytrack.app.ui.settings

import androidx.lifecycle.ViewModel
import com.moneytrack.app.BuildConfig
import com.moneytrack.app.data.preferences.PreferencesConfig
import com.moneytrack.app.domain.model.CurrencyCode
import com.moneytrack.app.domain.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class SettingsUiState(
    val currency: CurrencyCode = PreferencesConfig.DEFAULT_CURRENCY,
    val themeMode: ThemeMode = PreferencesConfig.DEFAULT_THEME_MODE,
    val appVersion: String = BuildConfig.VERSION_NAME,
    val showCurrencyDialog: Boolean = false,
    val showClearDataDialog: Boolean = false,
    val statusMessage: String? = null
)

class SettingsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    fun selectCurrency(currency: CurrencyCode) {
        _uiState.update {
            it.copy(
                currency = currency,
                showCurrencyDialog = false,
                statusMessage = "Moneda cambiada a ${currency.code}"
            )
        }
    }

    fun selectThemeMode(themeMode: ThemeMode) {
        _uiState.update { it.copy(themeMode = themeMode) }
    }

    fun setShowCurrencyDialog(show: Boolean) {
        _uiState.update { it.copy(showCurrencyDialog = show) }
    }

    fun setShowClearDataDialog(show: Boolean) {
        _uiState.update { it.copy(showClearDataDialog = show) }
    }

    fun confirmClearDataPreview() {
        _uiState.update {
            it.copy(
                showClearDataDialog = false,
                statusMessage = "Acción disponible al conectar la base de datos local (Tarea 9)"
            )
        }
    }

    fun consumeStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
