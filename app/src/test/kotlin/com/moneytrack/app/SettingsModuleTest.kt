package com.moneytrack.app

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.moneytrack.app.data.preferences.DataStorePreferencesRepository
import com.moneytrack.app.data.preferences.PreferencesConfig
import com.moneytrack.app.data.preferences.PreferencesRepository
import com.moneytrack.app.data.preferences.UserPreferences
import com.moneytrack.app.domain.model.AppLanguage
import com.moneytrack.app.domain.model.CurrencyCode
import com.moneytrack.app.domain.model.ThemeMode
import com.moneytrack.app.ui.settings.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsModuleTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun dataStorePersistsCurrencyAndThemeAcrossRepositoryInstances() = runTest {
        val prefsFile = File(tempFolder.root, "test_moneytrack.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { prefsFile }
        )

        val repo1 = DataStorePreferencesRepository(dataStore)
        assertEquals(CurrencyCode.COP, repo1.userPreferences.first().currency)
        assertEquals(ThemeMode.SYSTEM, repo1.userPreferences.first().themeMode)
        assertEquals(AppLanguage.SYSTEM, repo1.userPreferences.first().language)

        repo1.setCurrency(CurrencyCode.USD)
        repo1.setThemeMode(ThemeMode.DARK)
        repo1.setLanguage(AppLanguage.ENGLISH)

        val repo2 = DataStorePreferencesRepository(dataStore)
        val restored = repo2.userPreferences.first()
        assertEquals(CurrencyCode.USD, restored.currency)
        assertEquals(ThemeMode.DARK, restored.themeMode)
        assertEquals(AppLanguage.ENGLISH, restored.language)

        repo2.resetToDefaults()
        val afterReset = repo2.userPreferences.first()
        assertEquals(PreferencesConfig.DEFAULT_CURRENCY, afterReset.currency)
        assertEquals(PreferencesConfig.DEFAULT_THEME_MODE, afterReset.themeMode)
        assertEquals(PreferencesConfig.DEFAULT_LANGUAGE, afterReset.language)
    }

    @Test
    fun settingsViewModelUpdatesCurrencyThemeAndClearsDataWithConfirmation() = runTest {
        val preferencesRepo = InMemoryPreferencesRepository()
        var clearDataInvocations = 0

        val vm = SettingsViewModel(
            preferencesRepository = preferencesRepo,
            clearAllUserDataAction = { clearDataInvocations++ }
        )
        val collectJob = backgroundScope.launch(testDispatcher) { vm.uiState.collect {} }

        // Default currency is COP and theme is SYSTEM
        assertEquals(CurrencyCode.COP, vm.uiState.value.currency)
        assertEquals(ThemeMode.SYSTEM, vm.uiState.value.themeMode)

        // Open currency dialog and select EUR
        vm.setShowCurrencyDialog(true)
        assertTrue(vm.uiState.value.showCurrencyDialog)
        vm.selectCurrency(CurrencyCode.EUR)
        assertFalse(vm.uiState.value.showCurrencyDialog)
        assertEquals(CurrencyCode.EUR, vm.uiState.value.currency)
        assertEquals("Moneda cambiada a EUR", vm.uiState.value.statusMessage)
        vm.consumeStatusMessage()
        assertNull(vm.uiState.value.statusMessage)

        // Change theme mode to DARK and LIGHT
        vm.selectThemeMode(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, vm.uiState.value.themeMode)
        vm.selectThemeMode(ThemeMode.LIGHT)
        assertEquals(ThemeMode.LIGHT, vm.uiState.value.themeMode)

        // Change language to ENGLISH and SPANISH
        assertEquals(AppLanguage.SYSTEM, vm.uiState.value.language)
        vm.selectLanguage(AppLanguage.ENGLISH)
        assertEquals(AppLanguage.ENGLISH, vm.uiState.value.language)
        vm.selectLanguage(AppLanguage.SPANISH)
        assertEquals(AppLanguage.SPANISH, vm.uiState.value.language)

        // Open and cancel clear data confirmation
        vm.setShowClearDataDialog(true)
        assertTrue(vm.uiState.value.showClearDataDialog)
        vm.setShowClearDataDialog(false)
        assertEquals(0, clearDataInvocations)

        // Confirm clear data
        vm.setShowClearDataDialog(true)
        vm.confirmClearData()
        assertEquals(1, clearDataInvocations)
        assertFalse(vm.uiState.value.showClearDataDialog)
        assertFalse(vm.uiState.value.isClearingData)
        assertEquals("Todos los datos locales fueron eliminados", vm.uiState.value.statusMessage)

        collectJob.cancel()
    }
}

private class InMemoryPreferencesRepository : PreferencesRepository {
    private val state = MutableStateFlow(UserPreferences())
    override val userPreferences: Flow<UserPreferences> = state

    override suspend fun setCurrency(currency: CurrencyCode) {
        state.update { it.copy(currency = currency) }
    }

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        state.update { it.copy(themeMode = themeMode) }
    }

    override suspend fun setLanguage(language: AppLanguage) {
        state.update { it.copy(language = language) }
    }

    override suspend fun resetToDefaults() {
        state.value = UserPreferences()
    }
}
