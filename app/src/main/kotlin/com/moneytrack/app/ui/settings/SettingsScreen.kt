package com.moneytrack.app.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moneytrack.app.R
import com.moneytrack.app.domain.model.AppLanguage
import com.moneytrack.app.domain.model.CurrencyCode
import com.moneytrack.app.domain.model.ThemeMode
import com.moneytrack.app.ui.components.MoneyTrackCard
import com.moneytrack.app.ui.components.SectionHeader
import com.moneytrack.app.ui.model.Formatters
import com.moneytrack.app.ui.theme.MoneyTrackTheme

private val SETTINGS_ICON_TEXT_GAP = 14.dp

@Composable
fun SettingsScreen(
    settingsViewModel: SettingsViewModel,
    onManageCategoriesClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        uiState.statusMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            settingsViewModel.consumeStatusMessage()
        }
    }

    SettingsContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onOpenCurrencyDialog = { settingsViewModel.setShowCurrencyDialog(true) },
        onDismissCurrencyDialog = { settingsViewModel.setShowCurrencyDialog(false) },
        onSelectCurrency = settingsViewModel::selectCurrency,
        onSelectThemeMode = settingsViewModel::selectThemeMode,
        onSelectLanguage = settingsViewModel::selectLanguage,
        onManageCategoriesClick = onManageCategoriesClick,
        onOpenClearDataDialog = { settingsViewModel.setShowClearDataDialog(true) },
        onDismissClearDataDialog = { settingsViewModel.setShowClearDataDialog(false) },
        onConfirmClearData = settingsViewModel::confirmClearData,
        modifier = modifier
    )
}

@Composable
internal fun SettingsContent(
    uiState: SettingsUiState,
    snackbarHostState: SnackbarHostState,
    onOpenCurrencyDialog: () -> Unit,
    onDismissCurrencyDialog: () -> Unit,
    onSelectCurrency: (CurrencyCode) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onManageCategoriesClick: () -> Unit,
    onOpenClearDataDialog: () -> Unit,
    onDismissClearDataDialog: () -> Unit,
    onConfirmClearData: () -> Unit,
    modifier: Modifier = Modifier,
    onSelectLanguage: (AppLanguage) -> Unit = {}
) {
    val financeColors = MoneyTrackTheme.financeColors

    if (uiState.showCurrencyDialog) {
        AlertDialog(
            onDismissRequest = onDismissCurrencyDialog,
            title = { Text(stringResource(R.string.settings_currency_dialog_title), fontWeight = FontWeight.SemiBold) },
            text = {
                Column(
                    modifier = Modifier.selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CurrencyCode.entries.forEach { currency ->
                        val selected = uiState.currency == currency
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .selectable(
                                    selected = selected,
                                    role = Role.RadioButton,
                                    onClick = { onSelectCurrency(currency) }
                                )
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = null
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = currency.displayName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = stringResource(
                                        R.string.settings_currency_example,
                                        Formatters.formatCurrency(1_250_000.0, currency)
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissCurrencyDialog) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }

    if (uiState.showClearDataDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!uiState.isClearingData) onDismissClearDataDialog()
            },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = financeColors.expense
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.settings_clear_data_title),
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(stringResource(R.string.settings_clear_data_message))
            },
            confirmButton = {
                TextButton(
                    onClick = onConfirmClearData,
                    enabled = !uiState.isClearingData
                ) {
                    Text(
                        text = if (uiState.isClearingData) {
                            stringResource(R.string.settings_clearing_data)
                        } else {
                            stringResource(R.string.settings_clear_data_confirm)
                        },
                        color = financeColors.expense
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissClearDataDialog,
                    enabled = !uiState.isClearingData
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "header", contentType = "header") {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() }
                )
            }

            item(key = "preferences_section", contentType = "section") {
                SectionHeader(title = stringResource(R.string.settings_section_preferences))
            }

            item(key = "preferences_card", contentType = "card") {
                MoneyTrackCard(shape = MaterialTheme.shapes.large) {
                    Column {
                        SettingsActionRow(
                            icon = Icons.Outlined.AttachMoney,
                            title = stringResource(R.string.settings_currency_title),
                            subtitle = uiState.currency.displayName,
                            onClick = onOpenCurrencyDialog
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(SETTINGS_ICON_TEXT_GAP)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Palette,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.settings_appearance_title),
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                    val themeSubtitle = when (uiState.themeMode) {
                                        ThemeMode.SYSTEM -> stringResource(R.string.settings_theme_system_subtitle)
                                        ThemeMode.LIGHT -> stringResource(R.string.settings_theme_light_subtitle)
                                        ThemeMode.DARK -> stringResource(R.string.settings_theme_dark_subtitle)
                                    }
                                    Text(
                                        text = themeSubtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                val options = listOf(
                                    ThemeMode.SYSTEM to stringResource(R.string.settings_theme_system),
                                    ThemeMode.LIGHT to stringResource(R.string.settings_theme_light),
                                    ThemeMode.DARK to stringResource(R.string.settings_theme_dark)
                                )
                                options.forEachIndexed { index, (mode, label) ->
                                    SegmentedButton(
                                        selected = uiState.themeMode == mode,
                                        onClick = { onSelectThemeMode(mode) },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = index,
                                            count = options.size
                                        )
                                    ) {
                                        Text(label)
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(SETTINGS_ICON_TEXT_GAP)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Language,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.settings_language_title),
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                    val languageSubtitle = when (uiState.language) {
                                        AppLanguage.SYSTEM -> stringResource(R.string.settings_language_system_subtitle)
                                        AppLanguage.SPANISH -> stringResource(R.string.settings_language_spanish_subtitle)
                                        AppLanguage.ENGLISH -> stringResource(R.string.settings_language_english_subtitle)
                                    }
                                    Text(
                                        text = languageSubtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                val languageOptions = listOf(
                                    AppLanguage.SYSTEM to stringResource(R.string.settings_language_system),
                                    AppLanguage.SPANISH to stringResource(R.string.settings_language_spanish),
                                    AppLanguage.ENGLISH to stringResource(R.string.settings_language_english)
                                )
                                languageOptions.forEachIndexed { index, (lang, label) ->
                                    SegmentedButton(
                                        selected = uiState.language == lang,
                                        onClick = { onSelectLanguage(lang) },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = index,
                                            count = languageOptions.size
                                        )
                                    ) {
                                        Text(label)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "data_section", contentType = "section") {
                SectionHeader(title = stringResource(R.string.settings_section_data))
            }

            item(key = "data_card", contentType = "card") {
                MoneyTrackCard(shape = MaterialTheme.shapes.large) {
                    Column {
                        SettingsActionRow(
                            icon = Icons.Outlined.Category,
                            title = stringResource(R.string.settings_manage_categories_title),
                            subtitle = stringResource(R.string.settings_manage_categories_subtitle),
                            onClick = onManageCategoriesClick
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        SettingsActionRow(
                            icon = Icons.Outlined.DeleteForever,
                            title = stringResource(R.string.settings_clear_data_title),
                            subtitle = stringResource(R.string.settings_clear_data_subtitle),
                            tint = financeColors.expense,
                            onClick = onOpenClearDataDialog
                        )
                    }
                }
            }

            item(key = "about_section", contentType = "section") {
                SectionHeader(title = stringResource(R.string.settings_section_about))
            }

            item(key = "about_card", contentType = "card") {
                MoneyTrackCard(shape = MaterialTheme.shapes.large) {
                    Column {
                        SettingsInfoRow(
                            icon = Icons.Outlined.Info,
                            title = stringResource(R.string.app_name),
                            subtitle = stringResource(R.string.settings_version_subtitle, uiState.appVersion)
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        SettingsInfoRow(
                            icon = Icons.Outlined.Security,
                            title = stringResource(R.string.settings_privacy_title),
                            subtitle = stringResource(R.string.settings_privacy_subtitle)
                        )
                    }
                }
            }

            item(key = "bottom_spacer", contentType = "spacer") {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(SETTINGS_ICON_TEXT_GAP))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = if (tint == MaterialTheme.colorScheme.primary) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    tint
                }
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsInfoRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(SETTINGS_ICON_TEXT_GAP))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun SettingsScreenPreview() {
    MoneyTrackTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            SettingsContent(
                uiState = SettingsUiState(),
                snackbarHostState = remember { SnackbarHostState() },
                onOpenCurrencyDialog = {},
                onDismissCurrencyDialog = {},
                onSelectCurrency = {},
                onSelectThemeMode = {},
                onManageCategoriesClick = {},
                onOpenClearDataDialog = {},
                onDismissClearDataDialog = {},
                onConfirmClearData = {}
            )
        }
    }
}
