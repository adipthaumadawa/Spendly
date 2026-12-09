package com.spendly.app

import android.content.Context
import android.os.SystemClock
import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import com.spendly.app.data.ledger.CategoryEntity
import com.spendly.app.data.ledger.LedgerDatabase
import com.spendly.app.data.ledger.PlanningRepository
import com.spendly.app.data.ledger.TransactionEntity
import com.spendly.app.data.ledger.toRecord
import com.spendly.app.domain.ledger.Budget
import com.spendly.app.domain.ledger.BudgetPeriod
import com.spendly.app.domain.ledger.budgetProgress
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PerformanceRegressionTest {
    @Test
    fun scopedWarningsMatchFullHistoryAcrossDatasetSizes() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val date = LocalDate.of(2026, 12, 9)
        val today = date.toEpochDay()
        for (count in listOf(100, 2_000, 12_000)) {
            val database = Room.inMemoryDatabaseBuilder(context, LedgerDatabase::class.java).build()
            try {
                val dao = database.ledger()
                val plans = PlanningRepository(database)
                val weekly = Budget("weekly", BudgetPeriod.Weekly, "test", 10_000, 50)
                val monthly = Budget("monthly", BudgetPeriod.Monthly, null, 20_000, 50)
                fun entry(index: Int, day: Long, kind: String = "Expense") =
                    TransactionEntity("synthetic-$index", kind, 8_000, day,
                        if (kind == "Expense") "test" else null, null, "", null, "Keypad", index.toLong(), index.toLong())
                database.withTransaction {
                    dao.insertCategories(listOf(CategoryEntity("test", null)))
                    for (i in 1..count) dao.insert(entry(i, today - 33 - i / 10))
                    dao.insert(entry(0, today))
                    dao.insert(entry(-1, today - 3))
                    dao.insert(entry(-2, today + 1))
                    dao.insert(entry(-3, today, "Income"))
                }
                assertNull(plans.saveBudget(weekly, false))
                assertNull(plans.saveBudget(monthly, false))
                suspend fun baseline() = database.withTransaction {
                    val records = dao.snapshot().map(TransactionEntity::toRecord)
                    listOf(weekly, monthly).associate { it.id to budgetProgress(it, records, date) }
                }
                suspend fun optimized() = plans.warnings("synthetic-0", date).associateBy { it.budget.id }
                assertEquals(baseline(), optimized())
                assertEquals(emptyList<Any>(), plans.warnings("synthetic-1", date))
                assertEquals(emptyList<Any>(), plans.warnings("synthetic--3", date))
                val baselineTimes = mutableListOf<Long>()
                val optimizedTimes = mutableListOf<Long>()
                repeat(7) {
                    var start = SystemClock.elapsedRealtimeNanos()
                    assertEquals(2, baseline().size)
                    baselineTimes += SystemClock.elapsedRealtimeNanos() - start
                    start = SystemClock.elapsedRealtimeNanos()
                    assertEquals(2, optimized().size)
                    optimizedTimes += SystemClock.elapsedRealtimeNanos() - start
                }
                android.util.Log.i("SpendlyPerformance",
                    "syntheticRows=${count + 4} fullMedianNs=${baselineTimes.sorted()[3]} scopedMedianNs=${optimizedTimes.sorted()[3]}")
            } finally {
                database.close()
            }
        }
    }
}
