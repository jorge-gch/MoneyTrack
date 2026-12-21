package com.moneytrack.app.ui.settings

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moneytrack.app.BuildConfig
import com.moneytrack.app.data.preferences.PreferencesConfig
import com.moneytrack.app.data.preferences.PreferencesRepository
import com.moneytrack.app.domain.model.AppLanguage
import com.moneytrack.app.domain.model.CurrencyCode
import com.moneytrack.app.domain.model.ThemeMode
import com.moneytrack.app.domain.util.runCatchingCancellable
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

@Immutable
data class SettingsUiState(
    val currency: CurrencyCode = PreferencesConfig.DEFAULT_CURRENCY,
    val themeMode: ThemeMode = PreferencesConfig.DEFAULT_THEME_MODE,
    val language: AppLanguage = PreferencesConfig.DEFAULT_LANGUAGE,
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
            language = preferences.language,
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
            runCatchingCancellable {
                preferencesRepository.setCurrency(currency)
            }.onSuccess {
                draftState.update {
                    it.copy(
                        showCurrencyDialog = false,
                        statusMessage = "Moneda cambiada a ${currency.code}"
                    )
                }
            }.onFailure {
                draftState.update {
                    it.copy(
                        showCurrencyDialog = false,
                        statusMessage = "No se pudo actualizar la moneda"
                    )
                }
            }
        }
    }

    fun selectThemeMode(themeMode: ThemeMode) {
        viewModelScope.launch {
            runCatchingCancellable {
                preferencesRepository.setThemeMode(themeMode)
            }.onFailure {
                draftState.update {
                    it.copy(statusMessage = "No se pudo actualizar el tema")
                }
            }
        }
    }

    fun selectLanguage(language: AppLanguage) {
        viewModelScope.launch {
            runCatchingCancellable {
                preferencesRepository.setLanguage(language)
            }.onFailure {
                draftState.update {
                    it.copy(statusMessage = "No se pudo actualizar el idioma")
                }
            }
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
            runCatchingCancellable {
                clearAllUserDataAction()
            }.onSuccess {
                draftState.update {
                    it.copy(
                        showClearDataDialog = false,
                        isClearingData = false,
                        statusMessage = "Todos los datos locales fueron eliminados"
                    )
                }
            }.onFailure {
                draftState.update {
                    it.copy(
                        showClearDataDialog = false,
                        isClearingData = false,
                        statusMessage = "No se pudieron eliminar los datos locales"
                    )
                }
            }
        }
    }

    fun consumeStatusMessage() {
        draftState.update { it.copy(statusMessage = null) }
    }
}
