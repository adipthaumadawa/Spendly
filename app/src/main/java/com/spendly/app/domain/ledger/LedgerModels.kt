package com.spendly.app.domain.ledger

import com.spendly.app.data.preferences.Category
import com.spendly.app.data.preferences.allowanceAmount
import java.io.Serializable
import java.time.LocalDate
import java.util.Locale
import java.util.UUID

internal enum class TransactionKind { Expense, Income }
internal enum class IncomeSource { Salary, Allowance, Freelance, Other }
internal enum class PaymentMethod { Cash, Digital }
internal enum class EntrySource { Keypad, Text, QuickAdd, Receipt, Voice }
internal enum class EntryError { Amount, Category, IncomeSource, Date, Note, Storage, Conflict }

internal data class LedgerCategory(val id: String, val customName: String? = null)

internal fun Category.ledgerId(): String = "preset:${name.lowercase(Locale.ROOT)}"

internal fun customLedgerCategory(name: String): LedgerCategory {
    val spelling = name.trim()
    val canonical = spelling.lowercase(Locale.ROOT)
    val id = UUID.nameUUIDFromBytes(canonical.toByteArray(Charsets.UTF_8))
    return LedgerCategory("custom:$id", spelling)
}

internal data class LedgerRecord(
    val id: String,
    val kind: TransactionKind,
    val amountMinor: Long,
    val date: Long,
    val categoryId: String?,
    val incomeSource: IncomeSource?,
    val note: String,
    val payment: PaymentMethod?,
    val source: EntrySource,
    val createdAt: Long,
    val updatedAt: Long
)

internal data class EntryDraft(
    val id: String = UUID.randomUUID().toString(),
    val kind: TransactionKind,
    val source: EntrySource,
    val date: Long,
    val amount: String = "",
    val categoryId: String? = null,
    val incomeSource: IncomeSource? = null,
    val note: String = "",
    val payment: PaymentMethod? = null,
    val originalUpdatedAt: Long? = null
) : Serializable

internal fun EntryDraft.validate(today: Long, categories: Set<String>): EntryError? = when {
    allowanceAmount(amount) == null -> EntryError.Amount
    date !in LocalDate.of(1900, 1, 1).toEpochDay()..today -> EntryError.Date
    note.length > 500 -> EntryError.Note
    kind == TransactionKind.Expense && categoryId !in categories -> EntryError.Category
    kind == TransactionKind.Income && incomeSource == null -> EntryError.IncomeSource
    else -> null
}
