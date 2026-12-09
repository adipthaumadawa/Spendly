package com.spendly.app.data.ledger

import android.content.Context
import androidx.room.*
import androidx.room.migration.AutoMigrationSpec
import androidx.sqlite.db.SupportSQLiteDatabase
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "ledger_categories")
internal data class CategoryEntity(@PrimaryKey val id: String, val customName: String?)

@Entity(
    tableName = "ledger_transactions",
    foreignKeys = [ForeignKey(
        entity = CategoryEntity::class,
        parentColumns = ["id"],
        childColumns = ["categoryId"],
        onDelete = ForeignKey.RESTRICT
    )],
    indices = [Index("categoryId"), Index(value = ["date", "createdAt", "id"])]
)
internal data class TransactionEntity(
    @PrimaryKey val id: String,
    val kind: String,
    val amountMinor: Long,
    val date: Long,
    val categoryId: String?,
    val incomeSource: String?,
    val note: String,
    val payment: String?,
    val source: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Dao
internal interface LedgerDao {
    @Query("SELECT * FROM ledger_transactions ORDER BY date DESC, createdAt DESC, id DESC")
    fun observeTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM ledger_transactions ORDER BY date DESC, createdAt DESC, id DESC")
    suspend fun snapshot(): List<TransactionEntity>

    @Query("SELECT * FROM ledger_transactions WHERE kind = 'Expense' AND date BETWEEN :start AND :end")
    suspend fun expensesInWindow(start: Long, end: Long): List<TransactionEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM ledger_categories WHERE id = :id)")
    suspend fun categoryExists(id: String): Boolean

    @Query("SELECT * FROM ledger_categories ORDER BY id")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM ledger_transactions WHERE id = :id")
    suspend fun find(id: String): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategories(values: List<CategoryEntity>)

    @Insert
    suspend fun insert(record: TransactionEntity)

    @Update
    suspend fun update(record: TransactionEntity)

    @Query("DELETE FROM ledger_transactions WHERE id = :id AND updatedAt = :updatedAt")
    suspend fun delete(id: String, updatedAt: Long): Int
}

internal class StartGardenHistory : AutoMigrationSpec {
    override fun onPostMigrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            INSERT INTO garden_budget_days(day, weeklyMinor, monthlyMinor)
            VALUES (?, (SELECT limitMinor FROM budgets WHERE period = 'Weekly' AND scope = ''),
                       (SELECT limitMinor FROM budgets WHERE period = 'Monthly' AND scope = ''))
        """.trimIndent(), arrayOf(LocalDate.now().toEpochDay()))
    }
}

@Database(
    entities = [CategoryEntity::class, TransactionEntity::class, BudgetEntity::class, GoalEntity::class,
        TransferEntity::class, GardenBudgetDayEntity::class],
    version = 3,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3, spec = StartGardenHistory::class)]
)
internal abstract class LedgerDatabase : RoomDatabase() {
    abstract fun ledger(): LedgerDao
    abstract fun planning(): PlanningDao

    companion object {
        const val NAME = "spendly-ledger.db"
        @Volatile private var instance: LedgerDatabase? = null

        fun get(context: Context): LedgerDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(context.applicationContext, LedgerDatabase::class.java, NAME)
                    .build().also { instance = it }
            }
    }
}
