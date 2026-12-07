package com.spendly.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.spendly.app.data.ledger.*
import com.spendly.app.data.preferences.Category
import com.spendly.app.domain.ledger.*
import java.time.LocalDate
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test

class LedgerDatabaseTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val today = LocalDate.of(2026, 12, 7)
    private val food = LedgerCategory(Category.Food.ledgerId())
    private val draft = EntryDraft(
        kind = TransactionKind.Expense, source = EntrySource.Keypad, date = today.toEpochDay(),
        amount = "250.25", categoryId = food.id, note = "Lunch", payment = PaymentMethod.Cash
    )

    @Test
    fun duplicateWritesUpdateAndDeleteAreAtomicAndReactive() = runBlocking {
        Room.inMemoryDatabaseBuilder(context, LedgerDatabase::class.java).build().useLedger { database ->
            val repository = RoomLedgerRepository(database) { 100L }
            val first = async { repository.save(draft, food, today) }
            val retry = async { repository.save(draft, food, today) }
            assertNull(first.await())
            assertNull(retry.await())
            val original = repository.records.first().single()
            assertEquals(EntryError.Conflict, repository.save(draft.copy(amount = "10"), food, today))
            assertEquals(original, repository.records.first().single())
            assertEquals(25025L, original.amountMinor)
            assertEquals(food.id, repository.categories.first().single().id)
            val edited = draft.copy(amount = "300", note = "Shared lunch", originalUpdatedAt = original.updatedAt)
            assertNull(repository.save(edited, food, today))
            val changed = repository.records.first().single()
            assertEquals(30000L, changed.amountMinor)
            assertEquals(original.createdAt, changed.createdAt)
            assertTrue(changed.updatedAt > changed.createdAt)
            assertEquals(EntryError.Conflict, repository.save(edited, food, today))
            assertFalse(repository.delete(original))
            assertTrue(repository.delete(changed))
            assertTrue(repository.records.first().isEmpty())
        }
    }

    @Test
    fun persistsExpenseIncomeAndCategoryAcrossDatabaseReopen() = runBlocking {
        val name = "ledger-test-${System.nanoTime()}.db"
        val custom = customLedgerCategory("Campus")
        try {
            Room.databaseBuilder(context, LedgerDatabase::class.java, name).build().useLedger { database ->
                val repository = RoomLedgerRepository(database)
                assertNull(repository.save(draft.copy(categoryId = custom.id), custom, today))
                val income = draft.copy(id = "income-test", kind = TransactionKind.Income, amount = "5000",
                    categoryId = null, incomeSource = IncomeSource.Salary)
                assertNull(repository.save(income, null, today))
                assertEquals(EntryError.Amount, repository.save(income.copy(amount = "-5"), null, today))
            }
            Room.databaseBuilder(context, LedgerDatabase::class.java, name).build().useLedger { database ->
                val repo = RoomLedgerRepository(database)
                val values = repo.records.first()
                assertEquals(2, values.size)
                assertEquals("Campus", repo.categories.first().single().customName)
                val expense = values.single { it.kind == TransactionKind.Expense }
                assertEquals(today.toEpochDay(), expense.date)
                assertEquals("Lunch", expense.note)
                assertEquals(PaymentMethod.Cash, expense.payment)
                assertEquals(IncomeSource.Salary, values.single { it.kind == TransactionKind.Income }.incomeSource)
            }
        } finally {
            context.deleteDatabase(name)
        }
        Unit
    }
}

internal inline fun <T> LedgerDatabase.useLedger(block: (LedgerDatabase) -> T): T =
    try {
        block(this)
    } finally {
        close()
    }
