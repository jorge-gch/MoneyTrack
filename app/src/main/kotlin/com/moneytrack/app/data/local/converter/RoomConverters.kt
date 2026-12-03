package com.moneytrack.app.data.local.converter

import androidx.room.TypeConverter
import com.moneytrack.app.domain.model.TransactionType

class RoomConverters {
    @TypeConverter
    fun fromTransactionType(type: TransactionType): String = type.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType {
        return runCatching { TransactionType.valueOf(value) }
            .getOrDefault(TransactionType.EXPENSE)
    }
}
