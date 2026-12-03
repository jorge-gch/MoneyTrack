package com.moneytrack.app.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moneytrack.app.domain.model.CurrencyCode
import com.moneytrack.app.domain.model.ThemeMode
import com.moneytrack.app.ui.components.SectionHeader
import com.moneytrack.app.ui.model.Formatters
import com.moneytrack.app.ui.theme.MoneyTrackTheme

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
    modifier: Modifier = Modifier
) {
    val financeColors = MoneyTrackTheme.financeColors

    if (uiState.showCurrencyDialog) {
        AlertDialog(
            onDismissRequest = onDismissCurrencyDialog,
            title = { Text("Seleccionar moneda", fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CurrencyCode.entries.forEach { currency ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectCurrency(currency) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = uiState.currency == currency,
                                onClick = { onSelectCurrency(currency) }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = currency.displayName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Ejemplo: ${Formatters.formatCurrency(1_250_000.0, currency)}",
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
                    Text("Cerrar")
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
                    text = "Eliminar todos los datos",
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(
                    "Se eliminarán todas tus transacciones, presupuestos y categorías personalizadas almacenadas en el dispositivo. Se conservarán únicamente las categorías predeterminadas. Esta acción no se puede deshacer."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = onConfirmClearData,
                    enabled = !uiState.isClearingData
                ) {
                    Text(
                        text = if (uiState.isClearingData) "Eliminando..." else "Eliminar todo",
                        color = financeColors.expense
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissClearDataDialog,
                    enabled = !uiState.isClearingData
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Configuración",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item {
                SectionHeader(title = "Preferencias")
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                ) {
                    Column {
                        SettingsActionRow(
                            icon = Icons.Outlined.AttachMoney,
                            title = "Moneda principal",
                            subtitle = uiState.currency.displayName,
                            onClick = onOpenCurrencyDialog
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Palette,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = "Apariencia",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                    val themeSubtitle = when (uiState.themeMode) {
                                        ThemeMode.SYSTEM -> "Automático según el sistema"
                                        ThemeMode.LIGHT -> "Tema claro activo"
                                        ThemeMode.DARK -> "Tema oscuro activo"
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
                                    ThemeMode.SYSTEM to "Sistema",
                                    ThemeMode.LIGHT to "Claro",
                                    ThemeMode.DARK to "Oscuro"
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
                    }
                }
            }

            item {
                SectionHeader(title = "Datos y categorías")
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                ) {
                    Column {
                        SettingsActionRow(
                            icon = Icons.Outlined.Category,
                            title = "Gestionar categorías",
                            subtitle = "Crear, editar o eliminar categorías",
                            onClick = onManageCategoriesClick
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        SettingsActionRow(
                            icon = Icons.Outlined.DeleteForever,
                            title = "Eliminar todos los datos",
                            subtitle = "Reiniciar la base de datos local",
                            tint = financeColors.expense,
                            onClick = onOpenClearDataDialog
                        )
                    }
                }
            }

            item {
                SectionHeader(title = "Acerca de")
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                ) {
                    Column {
                        SettingsInfoRow(
                            icon = Icons.Outlined.Info,
                            title = "MoneyTrack",
                            subtitle = "Versión ${uiState.appVersion} • Gestor financiero personal"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        SettingsInfoRow(
                            icon = Icons.Outlined.Security,
                            title = "Privacidad y almacenamiento",
                            subtitle = "Todos los datos se almacenan localmente sin conexión a Internet"
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        SnackbarHost(hostState = snackbarHostState)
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
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = tint,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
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
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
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

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    MoneyTrackTheme {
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
