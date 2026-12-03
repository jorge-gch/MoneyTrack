package com.moneytrack.app.domain.model

data class Category(
    val id: Long = 0L,
    val name: String,
    val type: TransactionType,
    val iconKey: String,
    val colorHex: Long,
    val isDefault: Boolean = false
)
