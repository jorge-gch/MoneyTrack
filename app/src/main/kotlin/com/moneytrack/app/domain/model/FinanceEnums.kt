package com.moneytrack.app.domain.model

enum class TransactionType {
    INCOME,
    EXPENSE
}

enum class CurrencyCode(
    val code: String,
    val symbol: String,
    val displayName: String
) {
    COP(code = "COP", symbol = "$", displayName = "Peso colombiano (COP)"),
    USD(code = "USD", symbol = "$", displayName = "Dólar estadounidense (USD)"),
    EUR(code = "EUR", symbol = "€", displayName = "Euro (EUR)")
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class AppLanguage(val languageTag: String?) {
    SYSTEM(null),
    SPANISH("es"),
    ENGLISH("en")
}
