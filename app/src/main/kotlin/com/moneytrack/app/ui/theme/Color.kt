package com.moneytrack.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

// Light Color Scheme - Paleta financiera moderna y minimalista
val PrimaryLight = Color(0xFF0F766E)
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFCCFBF1)
val OnPrimaryContainerLight = Color(0xFF042F2E)

val SecondaryLight = Color(0xFF475569)
val OnSecondaryLight = Color(0xFFFFFFFF)
val SecondaryContainerLight = Color(0xFFE2E8F0)
val OnSecondaryContainerLight = Color(0xFF0F172A)

val TertiaryLight = Color(0xFF0369A1)
val OnTertiaryLight = Color(0xFFFFFFFF)
val TertiaryContainerLight = Color(0xFFE0F2FE)
val OnTertiaryContainerLight = Color(0xFF082F49)

val ErrorLight = Color(0xFFDC2626)
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFFEE2E2)
val OnErrorContainerLight = Color(0xFF7F1D1D)

val BackgroundLight = Color(0xFFF6F8FA)
val OnBackgroundLight = Color(0xFF0F172A)
val SurfaceLight = Color(0xFFFFFFFF)
val OnSurfaceLight = Color(0xFF0F172A)
val SurfaceVariantLight = Color(0xFFF1F5F9)
val OnSurfaceVariantLight = Color(0xFF475569)
val OutlineLight = Color(0xFFCBD5E1)
val OutlineVariantLight = Color(0xFFE2E8F0)
val SurfaceContainerLowestLight = Color(0xFFFFFFFF)
val SurfaceContainerLowLight = Color(0xFFFDFEFE)
val SurfaceContainerLight = Color(0xFFF1F5F9)
val SurfaceContainerHighLight = Color(0xFFE8EEF5)
val SurfaceContainerHighestLight = Color(0xFFE2E8F0)

// Dark Color Scheme
val PrimaryDark = Color(0xFF5EEAD4)
val OnPrimaryDark = Color(0xFF042F2E)
val PrimaryContainerDark = Color(0xFF115E59)
val OnPrimaryContainerDark = Color(0xFFCCFBF1)

val SecondaryDark = Color(0xFF94A3B8)
val OnSecondaryDark = Color(0xFF0F172A)
val SecondaryContainerDark = Color(0xFF334155)
val OnSecondaryContainerDark = Color(0xFFE2E8F0)

val TertiaryDark = Color(0xFF7DD3FC)
val OnTertiaryDark = Color(0xFF082F49)
val TertiaryContainerDark = Color(0xFF075985)
val OnTertiaryContainerDark = Color(0xFFE0F2FE)

val ErrorDark = Color(0xFFF87171)
val OnErrorDark = Color(0xFF450A0A)
val ErrorContainerDark = Color(0xFF991B1B)
val OnErrorContainerDark = Color(0xFFFEE2E2)

val BackgroundDark = Color(0xFF0B1120)
val OnBackgroundDark = Color(0xFFF8FAFC)
val SurfaceDark = Color(0xFF111827)
val OnSurfaceDark = Color(0xFFF8FAFC)
val SurfaceVariantDark = Color(0xFF1E293B)
val OnSurfaceVariantDark = Color(0xFF94A3B8)
val OutlineDark = Color(0xFF334155)
val OutlineVariantDark = Color(0xFF243044)
val SurfaceContainerLowestDark = Color(0xFF080D1A)
val SurfaceContainerLowDark = Color(0xFF121A2B)
val SurfaceContainerDark = Color(0xFF172135)
val SurfaceContainerHighDark = Color(0xFF1F2B42)
val SurfaceContainerHighestDark = Color(0xFF27354F)

// Colores semánticos financieros con contraste WCAG AA (>= 4.5:1) en claro y oscuro
val IncomeGreenLight = Color(0xFF15803D)
val OnIncomeGreenLight = Color(0xFFFFFFFF)
val IncomeContainerLight = Color(0xFFDCFCE7)
val OnIncomeContainerLight = Color(0xFF14532D)

val IncomeGreenDark = Color(0xFF4ADE80)
val OnIncomeGreenDark = Color(0xFF052E16)
val IncomeContainerDark = Color(0xFF14532D)
val OnIncomeContainerDark = Color(0xFFBBF7D0)

val ExpenseRedLight = Color(0xFFDC2626)
val OnExpenseRedLight = Color(0xFFFFFFFF)
val ExpenseContainerLight = Color(0xFFFEE2E2)
val OnExpenseContainerLight = Color(0xFF991B1B)

val ExpenseRedDark = Color(0xFFF87171)
val OnExpenseRedDark = Color(0xFF450A0A)
val ExpenseContainerDark = Color(0xFF7F1D1D)
val OnExpenseContainerDark = Color(0xFFFECACA)

val WarningAmberLight = Color(0xFFB45309)
val WarningContainerLight = Color(0xFFFEF3C7)
val OnWarningContainerLight = Color(0xFF78350F)

val WarningAmberDark = Color(0xFFFBBF24)
val WarningContainerDark = Color(0xFF451A03)
val OnWarningContainerDark = Color(0xFFFDE68A)

val AlertOrangeLight = Color(0xFFC2410C)
val AlertContainerLight = Color(0xFFFFEDD5)
val OnAlertContainerLight = Color(0xFF7C2D12)

val AlertOrangeDark = Color(0xFFFB923C)
val AlertContainerDark = Color(0xFF431407)
val OnAlertContainerDark = Color(0xFFFED7AA)

/**
 * Adapta colores de categoría oscuros para mantener legibilidad sobre superficies oscuras.
 */
fun resolveCategoryColor(colorHex: Long, isDark: Boolean): Color {
    val base = Color(colorHex)
    return if (isDark && base.luminance() < 0.28f) {
        lerp(base, Color.White, 0.38f)
    } else {
        base
    }
}
