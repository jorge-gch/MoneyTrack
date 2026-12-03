package com.moneytrack.app.domain.model

data class Transaction(
    val id: Long = 0L,
    val description: String,
    val amount: Double,
    val type: TransactionType,
    val category: Category,
    val dateMillis: Long,
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)
