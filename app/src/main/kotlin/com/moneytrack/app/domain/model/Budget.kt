package com.moneytrack.app.domain.model

data class Budget(
    val id: Long = 0L,
    val category: Category? = null,
    val limitAmount: Double,
    val month: Int,
    val year: Int
) {
    val isGeneral: Boolean
        get() = category == null
}
