package com.spendly.app.data.ledger

import androidx.room.withTransaction
import com.spendly.app.data.preferences.allowanceAmount
import com.spendly.app.domain.ledger.*
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal interface LedgerRepository {
    val records: Flow<List<LedgerRecord>>
    val categories: Flow<List<LedgerCategory>>
    suspend fun ensureCategories(categories: List<LedgerCategory>)
    suspend fun save(draft: EntryDraft, category: LedgerCategory?, today: LocalDate): EntryError?
    suspend fun delete(record: LedgerRecord): Boolean
}

internal class RoomLedgerRepository(
    private val database: LedgerDatabase,
    private val timestamp: () -> Long = System::currentTimeMillis
) : LedgerRepository {
    val planning = PlanningRepository(database)
    private val dao = database.ledger()
    override val records = dao.observeTransactions().map { list -> list.map(TransactionEntity::toRecord) }
    override val categories = dao.observeCategories().map { rows -> rows.map { LedgerCategory(it.id, it.customName) } }

    override suspend fun ensureCategories(categories: List<LedgerCategory>) {
        dao.insertCategories(categories.map { CategoryEntity(it.id, it.customName) })
    }

    override suspend fun save(draft: EntryDraft, category: LedgerCategory?, today: LocalDate): EntryError? {
        val validation = draft.validate(today.toEpochDay(), setOfNotNull(category?.id))
        if (validation != null) return validation
        val amount = checkNotNull(allowanceAmount(draft.amount))

        return database.withTransaction {
            val existing = dao.find(draft.id)
            if (existing != null && draft.originalUpdatedAt == null) return@withTransaction null
            if (existing?.updatedAt != draft.originalUpdatedAt) return@withTransaction EntryError.Conflict

            val expense = draft.kind == TransactionKind.Expense
            val expenseCategory = category.takeIf { expense }
            if (expenseCategory != null) ensureCategories(listOf(expenseCategory))
            val now = timestamp()
            val record = TransactionEntity(
                id = draft.id,
                kind = draft.kind.name,
                amountMinor = amount,
                date = draft.date,
                categoryId = expenseCategory?.id,
                incomeSource = draft.incomeSource?.name.takeUnless { expense },
                note = draft.note.trim(),
                payment = draft.payment?.name,
                source = draft.source.name,
                createdAt = existing?.createdAt ?: now,
                updatedAt = existing?.let { maxOf(now, it.updatedAt + 1) } ?: now
            )
            if (existing == null) dao.insert(record) else dao.update(record)
            null
        }
    }

    override suspend fun delete(record: LedgerRecord): Boolean = dao.delete(record.id, record.updatedAt) != 0
}

internal fun TransactionEntity.toRecord() = LedgerRecord(
    id, TransactionKind.valueOf(kind), amountMinor, date, categoryId,
    incomeSource?.let(IncomeSource::valueOf), note, payment?.let(PaymentMethod::valueOf),
    EntrySource.valueOf(source), createdAt, updatedAt
)
