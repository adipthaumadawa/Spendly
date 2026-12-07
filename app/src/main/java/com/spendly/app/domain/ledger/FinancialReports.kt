package com.spendly.app.domain.ledger

import com.spendly.app.data.preferences.Category
import java.io.Serializable
import java.math.BigInteger
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

internal enum class ReportPeriod {
    Daily, Weekly, Monthly, Yearly;

    fun start(day: LocalDate): LocalDate = when (this) {
        Daily -> day
        Weekly -> day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        Monthly -> day.withDayOfMonth(1)
        Yearly -> day.withDayOfYear(1)
    }

    fun shifted(start: LocalDate, offset: Long): LocalDate = when (this) {
        Daily -> start.plusDays(offset)
        Weekly -> start.plusWeeks(offset)
        Monthly -> start.plusMonths(offset)
        Yearly -> start.plusYears(offset)
    }
}

internal data class ReportSelection(val period: ReportPeriod, val day: Long, val categoryId: String? = null) : Serializable

internal data class ReportWindow(val start: LocalDate, val endExclusive: LocalDate) {
    val days: Long get() = ChronoUnit.DAYS.between(start, endExclusive)
    operator fun contains(day: Long): Boolean = day >= start.toEpochDay() && day < endExclusive.toEpochDay()
}

internal data class ReportCategory(val id: String, val minor: BigInteger, val shareBasisPoints: Int)
internal data class SpendingPoint(val window: ReportWindow, val minor: BigInteger)
internal enum class ReportMetric { Expenses, Income, Net }

internal data class FinancialReport(
    val selection: ReportSelection,
    val window: ReportWindow,
    val previousWindow: ReportWindow,
    val transactions: List<LedgerRecord>,
    val income: BigInteger,
    val expenses: BigInteger,
    val averageDailySpending: BigInteger,
    val previousSpending: BigInteger?,
    val categories: List<ReportCategory>,
    val trend: List<SpendingPoint>
) {
    val net: BigInteger get() = income - expenses
    val spendingChange: BigInteger? get() = previousSpending?.let { expenses - it }
    val changeBasisPoints: BigInteger?
        get() = previousSpending?.takeIf { it.signum() > 0 }?.let { previous ->
            roundedRatio((expenses - previous).abs() * BASIS, previous)
        }

    fun contributing(metric: ReportMetric): List<LedgerRecord> = when (metric) {
        ReportMetric.Expenses -> transactions.filter { it.kind == TransactionKind.Expense }
        ReportMetric.Income -> transactions.filter { it.kind == TransactionKind.Income }
        ReportMetric.Net -> transactions
    }
}

private val BASIS = BigInteger.valueOf(10_000)

internal fun roundedRatio(numerator: BigInteger, denominator: BigInteger): BigInteger =
    if (denominator.signum() <= 0) BigInteger.ZERO
    else (numerator + denominator.shiftRight(1)) / denominator

internal data class ReportTotals(
    val transactions: List<LedgerRecord>, val income: BigInteger, val expenses: BigInteger,
    val categories: List<ReportCategory>
) {
    val net: BigInteger get() = income - expenses
}

internal fun reportTotals(records: List<LedgerRecord>, window: ReportWindow, categoryId: String? = null): ReportTotals {
    val current = records.filter {
        it.date in window && (categoryId == null ||
            (it.kind == TransactionKind.Expense && reportCategoryId(it) == categoryId))
    }
    val expenseRows = current.filter { it.kind == TransactionKind.Expense }
    val expenses = expenseRows.sumInMinor()
    val categories = expenseRows.groupBy(::reportCategoryId).map { (id, rows) ->
        val subtotal = rows.sumInMinor()
        ReportCategory(id, subtotal, roundedRatio(subtotal * BASIS, expenses).toInt())
    }.sortedWith(compareByDescending<ReportCategory> { it.minor }.thenBy { it.id })
    return ReportTotals(current, current.filter { it.kind == TransactionKind.Income }.sumInMinor(), expenses, categories)
}

internal fun financialReport(
    records: List<LedgerRecord>,
    selection: ReportSelection,
    today: LocalDate
): FinancialReport {
    val period = selection.period
    val anchor = minOf(LocalDate.ofEpochDay(selection.day), today)
    val start = period.start(anchor)
    val fullEnd = period.shifted(start, 1)
    val window = ReportWindow(start, minOf(fullEnd, today.plusDays(1)))
    val previousStart = period.shifted(start, -1)
    val previousEnd = if (window.endExclusive < fullEnd) minOf(start, previousStart.plusDays(window.days)) else start
    val previousWindow = ReportWindow(previousStart, previousEnd)

    val matching = records.filter { record ->
        selection.categoryId == null ||
            (record.kind == TransactionKind.Expense && reportCategoryId(record) == selection.categoryId)
    }
    val totals = reportTotals(matching, window)
    val previous = matching.filter { it.date in previousWindow }
    val expenses = totals.transactions.filter { it.kind == TransactionKind.Expense }

    val trendWindows = when (period) {
        ReportPeriod.Daily -> (6 downTo 0).map {
            val day = start.minusDays(it.toLong())
            ReportWindow(day, day.plusDays(1))
        }
        else -> buildList {
            var day = start
            while (day < window.endExclusive) {
                val limit = when (period) {
                    ReportPeriod.Daily, ReportPeriod.Weekly -> day.plusDays(1)
                    ReportPeriod.Monthly -> day.plusDays(7)
                    ReportPeriod.Yearly -> day.plusMonths(1)
                }
                val end = minOf(window.endExclusive, limit)
                add(ReportWindow(day, end))
                day = end
            }
        }
    }
    val trendExpenses = if (period == ReportPeriod.Daily) matching.filter {
        it.kind == TransactionKind.Expense && it.date in ReportWindow(start.minusDays(6), window.endExclusive)
    } else expenses
    val trend = trendWindows.map { bucket ->
        SpendingPoint(bucket, trendExpenses.filter { it.date in bucket }.sumInMinor())
    }
    return FinancialReport(
        selection, window, previousWindow, totals.transactions, totals.income,
        totals.expenses, roundedRatio(totals.expenses, BigInteger.valueOf(window.days)),
        previous.takeIf { it.isNotEmpty() }?.filter { it.kind == TransactionKind.Expense }?.sumInMinor(),
        totals.categories, trend
    )
}

internal fun reportCategoryId(record: LedgerRecord): String = record.categoryId ?: Category.Other.ledgerId()

private fun List<LedgerRecord>.sumInMinor(): BigInteger =
    fold(BigInteger.ZERO) { total, entry -> total + BigInteger.valueOf(entry.amountMinor) }
