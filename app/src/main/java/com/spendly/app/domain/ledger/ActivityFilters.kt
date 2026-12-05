package com.spendly.app.domain.ledger

import java.io.Serializable
import java.time.LocalDate

internal enum class ActivityDates { All, Today, ThisWeek, ThisMonth, Range }

internal data class ActivityFilters(
    val category: String? = null,
    val kind: TransactionKind? = null,
    val dates: ActivityDates = ActivityDates.All,
    val from: Long? = null,
    val through: Long? = null
) : Serializable {
    fun matches(record: LedgerRecord, today: LocalDate): Boolean {
        if (category != null && (record.kind != TransactionKind.Expense || reportCategoryId(record) != category)) return false
        if (kind != null && record.kind != kind) return false
        return when (dates) {
            ActivityDates.All -> true
            ActivityDates.Today -> record.date == today.toEpochDay()
            ActivityDates.ThisWeek -> record.date in ReportPeriod.Weekly.start(today).toEpochDay()..today.toEpochDay()
            ActivityDates.ThisMonth -> record.date in ReportPeriod.Monthly.start(today).toEpochDay()..today.toEpochDay()
            ActivityDates.Range -> record.date in (from ?: Long.MIN_VALUE)..(through ?: Long.MAX_VALUE)
        }
    }
}
