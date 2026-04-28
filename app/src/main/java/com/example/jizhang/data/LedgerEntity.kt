package com.example.jizhang.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDateTime

@Entity(tableName = "ledger_entries")
data class LedgerEntity(
    @PrimaryKey val id: String,
    val title: String,
    val amount: Double,
    val createdAt: String
) {
    fun toModel(): LedgerEntry {
        return LedgerEntry(
            id = id,
            title = title,
            amount = amount,
            createdAt = LocalDateTime.parse(createdAt)
        )
    }

    companion object {
        fun fromModel(entry: LedgerEntry): LedgerEntity {
            return LedgerEntity(
                id = entry.id,
                title = entry.title,
                amount = entry.amount,
                createdAt = entry.createdAt.toString()
            )
        }
    }
}
