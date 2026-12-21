package com.moneytrack.app

import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneytrack.app.domain.model.AppLanguage
import com.moneytrack.app.domain.model.ThemeMode
import com.moneytrack.app.ui.MoneyTrackViewModelFactory
import com.moneytrack.app.ui.model.Formatters
import com.moneytrack.app.ui.navigation.MoneyTrackNavHost
import com.moneytrack.app.ui.settings.SettingsViewModel
import com.moneytrack.app.ui.theme.MoneyTrackTheme
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settingsViewModel: SettingsViewModel = viewModel(
                factory = MoneyTrackViewModelFactory.Factory
            )
            val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()

            val useDarkTheme = when (settingsState.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            val baseContext = LocalContext.current
            val baseConfig = LocalConfiguration.current
            val resolvedLocale = remember(settingsState.language, baseConfig) {
                when (settingsState.language) {
                    AppLanguage.SYSTEM -> baseConfig.locales[0] ?: Locale.getDefault()
                    AppLanguage.SPANISH -> Locale.forLanguageTag("es")
                    AppLanguage.ENGLISH -> Locale.forLanguageTag("en")
                }
            }
            val localizedConfig = remember(baseConfig, resolvedLocale) {
                Configuration(baseConfig).apply {
                    setLocale(resolvedLocale)
                }
            }
            val localizedContext = remember(baseContext, localizedConfig) {
                baseContext.createConfigurationContext(localizedConfig)
            }
            val appliedSystemBarState = remember { AppliedSystemBarState() }

            SideEffect {
                Formatters.setDisplayLocale(resolvedLocale)
                if (appliedSystemBarState.darkTheme != useDarkTheme) {
                    appliedSystemBarState.darkTheme = useDarkTheme
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.auto(
                            lightScrim = Color.TRANSPARENT,
                            darkScrim = Color.TRANSPARENT
                        ) { useDarkTheme },
                        navigationBarStyle = SystemBarStyle.auto(
                            lightScrim = Color.argb(0xe6, 0xF6, 0xF8, 0xFA),
                            darkScrim = Color.argb(0xcc, 0x0B, 0x11, 0x20)
                        ) { useDarkTheme }
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        window.isNavigationBarContrastEnforced = false
                    }
                }
            }

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedConfig
            ) {
                MoneyTrackTheme(darkTheme = useDarkTheme) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        MoneyTrackNavHost(
                            currency = settingsState.currency,
                            settingsViewModel = settingsViewModel
                        )
                    }
                }
            }
        }
    }
}

private class AppliedSystemBarState(var darkTheme: Boolean? = null)
