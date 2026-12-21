package com.moneytrack.app.ui.model

import com.moneytrack.app.domain.model.CurrencyCode
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

object Formatters {
    private val spanishLocale: Locale = Locale.Builder()
        .setLanguage("es")
        .setRegion("CO")
        .build()

    private data class CachedDateFormatters(
        val locale: Locale,
        val shortDate: DateTimeFormatter,
        val fullDate: DateTimeFormatter,
        val monthYear: DateTimeFormatter
    )

    @Volatile
    private var activeLocale: Locale = spanishLocale

    @Volatile
    private var cachedDateFormatters: CachedDateFormatters = createDateFormatters(spanishLocale)

    private fun createDateFormatters(locale: Locale): CachedDateFormatters =
        CachedDateFormatters(
            locale = locale,
            shortDate = DateTimeFormatter.ofPattern("dd MMM", locale),
            fullDate = DateTimeFormatter.ofPattern("dd MMM yyyy", locale),
            monthYear = DateTimeFormatter.ofPattern("MMMM yyyy", locale)
        )

    fun setDisplayLocale(locale: Locale) {
        if (activeLocale == locale) return
        activeLocale = locale
        cachedDateFormatters = createDateFormatters(locale)
    }

    fun currentDisplayLocale(): Locale = activeLocale

    private fun shortDateFormatter(): DateTimeFormatter = cachedDateFormatters.shortDate

    private fun fullDateFormatter(): DateTimeFormatter = cachedDateFormatters.fullDate

    private fun monthYearFormatter(): DateTimeFormatter = cachedDateFormatters.monthYear

    private val copFormatter: ThreadLocal<NumberFormat> = ThreadLocal.withInitial {
        NumberFormat.getNumberInstance(spanishLocale).apply {
            maximumFractionDigits = 0
            minimumFractionDigits = 0
        }
    }

    private val usdFormatter: ThreadLocal<NumberFormat> = ThreadLocal.withInitial {
        NumberFormat.getNumberInstance(Locale.US).apply {
            maximumFractionDigits = 2
            minimumFractionDigits = 2
        }
    }

    private val eurFormatter: ThreadLocal<NumberFormat> = ThreadLocal.withInitial {
        NumberFormat.getNumberInstance(Locale.GERMANY).apply {
            maximumFractionDigits = 2
            minimumFractionDigits = 2
        }
    }

    fun formatCurrency(
        amount: Double,
        currency: CurrencyCode,
        showPositiveSign: Boolean = false
    ): String {
        val formatter = when (currency) {
            CurrencyCode.COP -> copFormatter.get()
            CurrencyCode.USD -> usdFormatter.get()
            CurrencyCode.EUR -> eurFormatter.get()
        } ?: NumberFormat.getNumberInstance(spanishLocale)

        val formattedNumber = formatter.format(abs(amount))
        val prefix = when {
            amount < 0 -> "-"
            (showPositiveSign && amount > 0) -> "+"
            else -> ""
        }
        return "$prefix${currency.symbol}$formattedNumber"
    }

    fun formatCompactCurrency(value: Double, currency: CurrencyCode): String {
        val absValue = abs(value)
        val sign = if (value < 0) "-" else ""
        return when {
            absValue >= 1_000_000 -> {
                val millions = absValue / 1_000_000.0
                val text = if (millions % 1.0 == 0.0) {
                    "${millions.toInt()}M"
                } else {
                    String.format(Locale.US, "%.1fM", millions)
                }
                "$sign${currency.symbol}$text"
            }
            absValue >= 1_000 -> {
                val thousands = (absValue / 1_000.0).toInt()
                "$sign${currency.symbol}${thousands}k"
            }
            else -> "$sign${currency.symbol}${absValue.toInt()}"
        }
    }

    fun formatShortDate(millis: Long): String {
        val date = millisToLocalDate(millis)
        return date.format(shortDateFormatter())
    }

    fun formatFullDate(millis: Long): String {
        val date = millisToLocalDate(millis)
        return date.format(fullDateFormatter())
    }

    fun formatMonthYear(month: Int, year: Int): String {
        val date = LocalDate.of(year, month, 1)
        return date.format(monthYearFormatter()).replaceFirstChar { it.titlecase(activeLocale) }
    }

    fun formatWeekLabel(weekNumber: Int): String {
        val prefix = if (activeLocale.language.equals("en", ignoreCase = true)) "Week" else "Sem"
        return "$prefix $weekNumber"
    }

    fun millisToLocalDate(millis: Long): LocalDate {
        return Instant.ofEpochMilli(millis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
    }

    fun localDateToMillis(date: LocalDate): Long {
        return date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    /**
     * Material 3 DatePicker emite milisegundos en medianoche UTC.
     * Convierte esos milisegundos al inicio del día en la zona horaria local
     * preservando exactamente el día calendario seleccionado.
     */
    fun utcDatePickerMillisToLocalMillis(utcMillis: Long): Long {
        val localDate = Instant.ofEpochMilli(utcMillis)
            .atZone(ZoneOffset.UTC)
            .toLocalDate()
        return localDateToMillis(localDate)
    }

    /**
     * Convierte milisegundos locales a medianoche UTC para inicializar
     * el estado de Material 3 DatePicker sin desfases de zona horaria.
     */
    fun localMillisToUtcDatePickerMillis(localMillis: Long): Long {
        val localDate = millisToLocalDate(localMillis)
        return localDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
}
