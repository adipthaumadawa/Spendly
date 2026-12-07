package com.spendly.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.spendly.app.data.ledger.LedgerDatabase
import com.spendly.app.data.ledger.RoomLedgerRepository
import com.spendly.app.domain.ledger.*
import java.time.LocalDate
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class PlanningDatabaseTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val today = LocalDate.of(2026, 12, 9)

    @Test
    fun migrateV1PreservesLedgerAndAllowsPlanningWrites() = runBlocking {
        val name = "migration-${System.nanoTime()}.db"
        try {
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { old ->
                old.execSQL("CREATE TABLE ledger_categories (id TEXT NOT NULL PRIMARY KEY, customName TEXT)")
                old.execSQL("""
                    CREATE TABLE ledger_transactions (
                        id TEXT NOT NULL PRIMARY KEY, kind TEXT NOT NULL, amountMinor INTEGER NOT NULL,
                        date INTEGER NOT NULL, categoryId TEXT, incomeSource TEXT, note TEXT NOT NULL,
                        payment TEXT, source TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL,
                        FOREIGN KEY(categoryId) REFERENCES ledger_categories(id) ON DELETE RESTRICT
                    )
                """.trimIndent())
                old.execSQL("CREATE INDEX index_ledger_transactions_categoryId ON ledger_transactions(categoryId)")
                old.execSQL("CREATE INDEX index_ledger_transactions_date_createdAt_id ON ledger_transactions(date, createdAt, id)")
                old.execSQL("CREATE TABLE room_master_table (id INTEGER PRIMARY KEY, identity_hash TEXT)")
                old.execSQL("INSERT INTO room_master_table VALUES (42, '0b68deb07f4a81af54be75eb4d208bac')")
                old.execSQL("INSERT INTO ledger_categories VALUES ('custom:test', 'Campus')")
                old.execSQL("INSERT INTO ledger_transactions VALUES ('e', 'Expense', 23456, ?, 'custom:test', NULL, 'Books', 'Cash', 'Text', 1, 2)",
                    arrayOf(today.toEpochDay()))
                old.execSQL("INSERT INTO ledger_transactions VALUES ('i', 'Income', 60000, ?, NULL, 'Salary', '', NULL, 'Keypad', 1, 1)",
                    arrayOf(today.toEpochDay()))
                old.version = 1
            }
            Room.databaseBuilder(context, LedgerDatabase::class.java, name).build().useLedger { upgraded ->
                val repo = RoomLedgerRepository(upgraded)
                assertEquals(3, upgraded.openHelper.readableDatabase.version)
                assertEquals("Campus", repo.categories.first().single().customName)
                val records = repo.records.first()
                assertEquals(2, records.size)
                val expense = records.single { it.id == "e" }
                assertEquals(23456L, expense.amountMinor)
                assertEquals("Books", expense.note)
                assertEquals(PaymentMethod.Cash, expense.payment)
                assertEquals(2L, expense.updatedAt)
                assertTrue(repo.planning.budgets.first().isEmpty())
                assertTrue(repo.planning.goals.first().isEmpty())
                assertNull(repo.planning.saveBudget(Budget("b", BudgetPeriod.Monthly, "custom:test", 30000L, 78), false))
                assertNull(repo.planning.saveGoal(SavingsGoal("g", "Books", 5000L, null), false, today))
                assertNull(repo.planning.moveSavings("m", "g", 125L, false, today))
            }
            Room.databaseBuilder(context, LedgerDatabase::class.java, name).build().useLedger { reopened ->
                val repo = RoomLedgerRepository(reopened)
                assertEquals(2, repo.records.first().size)
                assertEquals(125L.minor, repo.planning.goals.first().single().saved)
                assertEquals(78, repo.planning.budgets.first().single().warningPercent)
            }
        } finally {
            context.deleteDatabase(name)
        }
        Unit
    }

    @Test
    fun migrateV2PreservesRecordsAndStartsGardenHistoryAtUpgrade() = runBlocking {
        val name = "garden-migration-${System.nanoTime()}.db"
        val cutover = LocalDate.now()
        try {
            Room.databaseBuilder(context, LedgerDatabase::class.java, name).build().useLedger { database ->
                val repo = RoomLedgerRepository(database)
                val income = EntryDraft(kind = TransactionKind.Income, source = EntrySource.Keypad,
                    date = cutover.minusDays(1).toEpochDay(), amount = "200", incomeSource = IncomeSource.Salary)
                assertNull(repo.save(income, null, cutover))
                assertNull(repo.planning.saveBudget(Budget("m", BudgetPeriod.Monthly, null, 10000L, 80), false, cutover))
                assertNull(repo.planning.saveGoal(SavingsGoal("g", "Books", 5000L, null), false, cutover))
                assertNull(repo.planning.moveSavings("a", "g", 100L, false, cutover))
            }
            // Schema 3 adds just this table. Restore the exact schema 2 table layout and Room identity.
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { old ->
                old.execSQL("DROP TABLE garden_budget_days")
                old.execSQL("UPDATE room_master_table SET identity_hash = 'dfd8e43fd08e1e2b3693bc3a11758e37' WHERE id = 42")
                old.version = 2
            }
            Room.databaseBuilder(context, LedgerDatabase::class.java, name).build().useLedger { database ->
                val repo = RoomLedgerRepository(database)
                assertEquals(20000L, repo.records.first().single().amountMinor)
                assertEquals(100L.minor, repo.planning.goals.first().single().saved)
                assertEquals(listOf(GardenBudgetDay(cutover.toEpochDay(), null, 10000L)), repo.planning.gardenBudgetDays.first())
                val budget = repo.planning.budgets.first().single()
                assertNull(repo.planning.saveBudget(budget.copy(limitMinor = 20000L), true, cutover.plusDays(1)))
                assertNull(repo.planning.saveBudget(budget.copy(limitMinor = 23000L), true, cutover.plusDays(1)))
                assertNull(repo.planning.deleteBudget(budget.id, cutover.plusDays(2)))
            }
            Room.databaseBuilder(context, LedgerDatabase::class.java, name).build().useLedger { database ->
                assertEquals(listOf(10000L, 23000L, null),
                    RoomLedgerRepository(database).planning.gardenBudgetDays.first().map { it.monthlyMinor })
            }
        } finally { context.deleteDatabase(name) }
        Unit
    }

    @Test
    fun categoryBudgetsAreUniqueAndWarningsFollowLedgerEdits() = runBlocking {
        Room.inMemoryDatabaseBuilder(context, LedgerDatabase::class.java).build().useLedger { database ->
            val repo = RoomLedgerRepository(database)
            val food = LedgerCategory("preset:food")
            repo.ensureCategories(listOf(food))
            val planner = repo.planning
            val budget = Budget("food", BudgetPeriod.Monthly, food.id, 10000L, 81)
            assertEquals(PlanError.Amount, planner.saveBudget(budget.copy(limitMinor = 0), false))
            assertEquals(PlanError.Threshold, planner.saveBudget(budget.copy(warningPercent = 101), false))
            assertNull(planner.saveBudget(budget, false))
            assertEquals(PlanError.DuplicateBudget, planner.saveBudget(budget.copy(id = "duplicate"), false))
            assertNull(planner.saveBudget(budget.copy(id = "weekly", period = BudgetPeriod.Weekly, warningPercent = 100), false))
            val expense = EntryDraft(kind = TransactionKind.Expense, source = EntrySource.Keypad,
                date = today.toEpochDay(), amount = "79.99", categoryId = food.id)
            assertNull(repo.save(expense, food, today))
            assertTrue(planner.warnings(expense.id, today).isEmpty())
            assertNull(planner.saveBudget(budget.copy(warningPercent = 79), true))
            assertEquals(BudgetStatus.NearLimit, planner.warnings(expense.id, today).single().status)
            val original = repo.records.first().single()
            assertNull(repo.save(expense.copy(amount = "10", originalUpdatedAt = original.updatedAt), food, today))
            assertTrue(planner.warnings(expense.id, today).isEmpty())
            assertNull(planner.deleteBudget(budget.id))
            assertEquals(BudgetPeriod.Weekly, planner.budgets.first().single().period)
            assertEquals(1000L, repo.records.first().single().amountMinor)
        }
    }

    @Test
    fun allocationsAndRetriesAreAtomicAndStayOutsideLedger() = runBlocking {
        Room.inMemoryDatabaseBuilder(context, LedgerDatabase::class.java).build().useLedger { database ->
            val repo = RoomLedgerRepository(database)
            val planner = repo.planning
            val first = SavingsGoal("g1", "First", 600L, null)
            val second = SavingsGoal("g2", "Second", 600L, null)
            assertNull(planner.saveGoal(first, false, today))
            assertNull(planner.saveGoal(second, false, today))
            assertEquals(PlanError.InsufficientFunds, planner.moveSavings("empty", first.id, 1L, false, today))
            val income = EntryDraft(kind = TransactionKind.Income, source = EntrySource.Keypad,
                date = today.toEpochDay(), amount = "10", incomeSource = IncomeSource.Salary)
            assertNull(repo.save(income, null, today))
            val attempts = listOf(first, second).map { goal ->
                async { planner.moveSavings(goal.id, goal.id, 600L, false, today) }
            }.map { it.await() }
            assertEquals(1, attempts.count { it == null })
            assertEquals(1, attempts.count { it == PlanError.InsufficientFunds })
            val completed = planner.goals.first().single { it.complete }
            val goalId = completed.goal.id
            assertNull(planner.moveSavings(goalId, goalId, 600L, false, today))
            assertEquals(1, planner.goals.first().single { it.goal.id == goalId }.history.size)
            assertEquals(PlanError.Amount, planner.moveSavings("invalid", goalId, 0L, false, today))
            assertEquals(PlanError.InsufficientSavings, planner.moveSavings("too-much", goalId, 601L, true, today))
            assertNull(planner.moveSavings("withdraw", goalId, 200L, true, today))
            assertFalse(planner.goals.first().single { it.goal.id == goalId }.complete)
            val balance = checkNotNull(ledgerSummary(repo.records.first(), null, today).balance)
            assertEquals(1000L.minor, balance)
            assertEquals(600L.minor, unallocatedFunds(balance, planner.goals.first().flatMap { it.history }))
            assertNull(planner.deleteGoal(goalId))
            assertEquals(1000L.minor, unallocatedFunds(balance, planner.goals.first().flatMap { it.history }))
            assertEquals(1, repo.records.first().size)
        }
    }
}
