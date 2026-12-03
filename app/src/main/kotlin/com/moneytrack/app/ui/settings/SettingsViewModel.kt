package com.moneytrack.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moneytrack.app.BuildConfig
import com.moneytrack.app.data.preferences.PreferencesConfig
import com.moneytrack.app.data.preferences.PreferencesRepository
import com.moneytrack.app.domain.model.CurrencyCode
import com.moneytrack.app.domain.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private data class SettingsDraftState(
    val showCurrencyDialog: Boolean = false,
    val showClearDataDialog: Boolean = false,
    val isClearingData: Boolean = false,
    val statusMessage: String? = null
)

data class SettingsUiState(
    val currency: CurrencyCode = PreferencesConfig.DEFAULT_CURRENCY,
    val themeMode: ThemeMode = PreferencesConfig.DEFAULT_THEME_MODE,
    val appVersion: String = BuildConfig.VERSION_NAME,
    val showCurrencyDialog: Boolean = false,
    val showClearDataDialog: Boolean = false,
    val isClearingData: Boolean = false,
    val statusMessage: String? = null
)

class SettingsViewModel(
    private val preferencesRepository: PreferencesRepository,
    private val clearAllUserDataAction: suspend () -> Unit = {}
) : ViewModel() {

    private val draftState = MutableStateFlow(SettingsDraftState())

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.userPreferences,
        draftState
    ) { preferences, draft ->
        SettingsUiState(
            currency = preferences.currency,
            themeMode = preferences.themeMode,
            appVersion = BuildConfig.VERSION_NAME,
            showCurrencyDialog = draft.showCurrencyDialog,
            showClearDataDialog = draft.showClearDataDialog,
            isClearingData = draft.isClearingData,
            statusMessage = draft.statusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun selectCurrency(currency: CurrencyCode) {
        viewModelScope.launch {
            preferencesRepository.setCurrency(currency)
            draftState.update {
                it.copy(
                    showCurrencyDialog = false,
                    statusMessage = "Moneda cambiada a ${currency.code}"
                )
            }
        }
    }

    fun selectThemeMode(themeMode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(themeMode)
        }
    }

    fun setShowCurrencyDialog(show: Boolean) {
        draftState.update { it.copy(showCurrencyDialog = show) }
    }

    fun setShowClearDataDialog(show: Boolean) {
        if (draftState.value.isClearingData) return
        draftState.update { it.copy(showClearDataDialog = show) }
    }

    fun confirmClearData() {
        if (draftState.value.isClearingData) return
        draftState.update { it.copy(isClearingData = true) }
        viewModelScope.launch {
            clearAllUserDataAction()
            draftState.update {
                it.copy(
                    showClearDataDialog = false,
                    isClearingData = false,
                    statusMessage = "Todos los datos locales fueron eliminados"
                )
            }
        }
    }

    fun consumeStatusMessage() {
        draftState.update { it.copy(statusMessage = null) }
    }
}
