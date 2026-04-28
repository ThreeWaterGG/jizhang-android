package com.example.jizhang.data

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

data class LedgerEntry(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val amount: Double,
    val createdAt: LocalDateTime = LocalDateTime.now()
) {
    val date: LocalDate
        get() = createdAt.toLocalDate()

    fun toJson(): String {
        return """{"id":"$id","title":"${escape(title)}","amount":$amount,"createdAt":"$createdAt"}"""
    }

    fun displayDate(): String = createdAt.format(DATE_TIME_FORMATTER)

    companion object {
        private val DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

        fun fromJsonObject(
            id: String,
            title: String,
            amount: Double,
            createdAt: String
        ): LedgerEntry {
            return LedgerEntry(
                id = id,
                title = title,
                amount = amount,
                createdAt = LocalDateTime.parse(createdAt)
            )
        }

        private fun escape(value: String): String {
            return value.replace("\\", "\\\\").replace("\"", "\\\"")
        }
    }
}
