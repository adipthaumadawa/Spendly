package com.spendly.app.data.ledger

import androidx.room.*
import com.spendly.app.domain.ledger.*
import java.math.BigInteger
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "budgets", indices = [Index(value = ["period", "scope"], unique = true)])
internal data class BudgetEntity(
    @PrimaryKey val id: String,
    val period: String,
    val scope: String,
    val limitMinor: Long,
    val warningPercent: Int
) {
    fun model() = Budget(id, BudgetPeriod.valueOf(period), scope.ifEmpty { null }, limitMinor, warningPercent)
}

@Entity(tableName = "garden_budget_days")
internal data class GardenBudgetDayEntity(
    @PrimaryKey val day: Long, val weeklyMinor: Long?, val monthlyMinor: Long?
) {
    fun model() = GardenBudgetDay(day, weeklyMinor, monthlyMinor)
}

@Entity(tableName = "savings_goals")
internal data class GoalEntity(
    @PrimaryKey val id: String,
    val name: String,
    val targetMinor: Long,
    val deadline: Long?
) {
    fun model() = SavingsGoal(id, name, targetMinor, deadline)
}

@Entity(
    tableName = "savings_transfers",
    foreignKeys = [ForeignKey(entity = GoalEntity::class, parentColumns = ["id"],
        childColumns = ["goalId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("goalId")]
)
internal data class TransferEntity(
    @PrimaryKey val id: String,
    val goalId: String,
    val amountMinor: Long,
    val date: Long,
    val createdAt: Long
) {
    fun model() = SavingsTransfer(id, goalId, amountMinor, date)
}

internal data class GoalWithTransfers(
    @Embedded val goal: GoalEntity,
    @Relation(parentColumn = "id", entityColumn = "goalId") val transfers: List<TransferEntity>
)

@Dao
internal interface PlanningDao {
    @Query("SELECT * FROM garden_budget_days ORDER BY day")
    fun observeGardenBudgetDays(): Flow<List<GardenBudgetDayEntity>>

    @Upsert
    suspend fun saveGardenBudgetDay(row: GardenBudgetDayEntity)

    @Query("SELECT * FROM budgets ORDER BY scope, id")
    fun observeBudgets(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets")
    suspend fun budgets(): List<BudgetEntity>

    @Query("SELECT * FROM budgets WHERE period = :period AND scope = :scope")
    suspend fun findBudget(period: String, scope: String): BudgetEntity?

    @Query("SELECT * FROM budgets WHERE id = :id")
    suspend fun budget(id: String): BudgetEntity?

    @Upsert
    suspend fun saveBudget(row: BudgetEntity)

    @Query("DELETE FROM budgets WHERE id = :id")
    suspend fun deleteBudget(id: String): Int

    @Transaction
    @Query("SELECT * FROM savings_goals ORDER BY name COLLATE NOCASE, id")
    fun observeGoals(): Flow<List<GoalWithTransfers>>

    @Query("SELECT * FROM savings_goals WHERE id = :id")
    suspend fun goal(id: String): GoalEntity?

    @Upsert
    suspend fun saveGoal(row: GoalEntity)

    @Query("DELETE FROM savings_goals WHERE id = :id")
    suspend fun deleteGoal(id: String): Int

    @Query("SELECT * FROM savings_transfers")
    suspend fun transfers(): List<TransferEntity>

    @Query("SELECT * FROM savings_transfers WHERE id = :id")
    suspend fun transfer(id: String): TransferEntity?

    @Insert
    suspend fun insertTransfer(row: TransferEntity)
}

internal class PlanningRepository(private val database: LedgerDatabase) {
    private val dao = database.planning()
    val gardenBudgetDays = dao.observeGardenBudgetDays().map { rows -> rows.map(GardenBudgetDayEntity::model) }
    val budgets = dao.observeBudgets().map { rows -> rows.map(BudgetEntity::model) }
    val goals = dao.observeGoals().map { rows ->
        rows.map { row ->
            GoalProgress(row.goal.model(), row.transfers.sortedWith(
                compareByDescending<TransferEntity> { it.createdAt }.thenByDescending { it.id }
            ).map(TransferEntity::model))
        }
    }

    suspend fun saveBudget(budget: Budget, editing: Boolean, today: LocalDate = LocalDate.now()): PlanError? {
        if (budget.limitMinor <= 0) return PlanError.Amount
        if (budget.warningPercent !in 1..100) return PlanError.Threshold
        return database.withTransaction {
            val old = dao.budget(budget.id)
            val scope = budget.categoryId.orEmpty()
            val existing = dao.findBudget(budget.period.name, scope)
            if (editing && old == null) return@withTransaction PlanError.Conflict
            if (existing != null && existing.id != budget.id) return@withTransaction PlanError.DuplicateBudget
            if (scope.isNotEmpty() && !database.ledger().categoryExists(scope)) return@withTransaction PlanError.Conflict
            dao.saveBudget(BudgetEntity(budget.id, budget.period.name, scope, budget.limitMinor, budget.warningPercent))
            if (scope.isEmpty() || old?.scope == "") saveGardenBudgetDay(today)
            null
        }
    }

    suspend fun saveGoal(goal: SavingsGoal, editing: Boolean, today: LocalDate): PlanError? {
        if (goal.name.isBlank() || goal.name.trim().length > 80) return PlanError.Name
        if (goal.targetMinor <= 0) return PlanError.Amount
        return database.withTransaction {
            val existing = dao.goal(goal.id)
            if (editing && existing == null) return@withTransaction PlanError.Conflict
            if (goal.deadline != null && goal.deadline != existing?.deadline &&
                goal.deadline !in today.toEpochDay()..today.plusYears(100).toEpochDay()
            ) return@withTransaction PlanError.Date
            dao.saveGoal(GoalEntity(goal.id, goal.name.trim(), goal.targetMinor, goal.deadline))
            null
        }
    }

    suspend fun moveSavings(id: String, goalId: String, amount: Long, withdraw: Boolean, today: LocalDate): PlanError? {
        if (amount <= 0) return PlanError.Amount
        val signed = if (withdraw) -amount else amount
        return database.withTransaction {
            val prior = dao.transfer(id)
            if (prior != null) return@withTransaction if (prior.goalId == goalId && prior.amountMinor == signed) {
                null
            } else PlanError.Conflict
            if (dao.goal(goalId) == null) return@withTransaction PlanError.Conflict
            val history = dao.transfers().map(TransferEntity::model)
            if (withdraw) {
                if (amount.minor > allocatedSavings(history.filter { it.goalId == goalId })) {
                    return@withTransaction PlanError.InsufficientSavings
                }
            } else {
                val balance = ledgerSummary(database.ledger().snapshot().map(TransactionEntity::toRecord), null, today)
                    .balance ?: BigInteger.ZERO
                if (amount.minor > unallocatedFunds(balance, history)) return@withTransaction PlanError.InsufficientFunds
            }
            dao.insertTransfer(TransferEntity(id, goalId, signed, today.toEpochDay(), System.currentTimeMillis()))
            null
        }
    }

    suspend fun deleteBudget(id: String, today: LocalDate = LocalDate.now()): PlanError? = database.withTransaction {
        val old = dao.budget(id) ?: return@withTransaction PlanError.Conflict
        if (dao.deleteBudget(id) == 0) return@withTransaction PlanError.Conflict
        if (old.scope.isEmpty()) saveGardenBudgetDay(today)
        null
    }

    private suspend fun saveGardenBudgetDay(today: LocalDate) {
        dao.saveGardenBudgetDay(GardenBudgetDayEntity(today.toEpochDay(),
            dao.findBudget(BudgetPeriod.Weekly.name, "")?.limitMinor,
            dao.findBudget(BudgetPeriod.Monthly.name, "")?.limitMinor))
    }
    suspend fun deleteGoal(id: String): PlanError? = if (dao.deleteGoal(id) == 0) PlanError.Conflict else null

    suspend fun warnings(expenseId: String, today: LocalDate): List<BudgetProgress> = database.withTransaction {
        val ledger = database.ledger()
        val expense = ledger.find(expenseId)?.takeIf { it.kind == TransactionKind.Expense.name }
            ?: return@withTransaction emptyList()
        val end = today.toEpochDay()
        val budgets = dao.budgets().map(BudgetEntity::model).filter { budget ->
            expense.date in budget.period.startDay(today)..end &&
                (budget.categoryId == null || budget.categoryId == expense.categoryId)
        }
        if (budgets.isEmpty()) return@withTransaction emptyList()
        val start = budgets.minOf { it.period.startDay(today) }
        val records = ledger.expensesInWindow(start, end).map(TransactionEntity::toRecord)
        budgets.mapNotNull { budget ->
            budgetProgress(budget, records, today).takeUnless { it.status == BudgetStatus.OnTrack }
        }
    }
}
