package com.ptd.fpm_client.data.local.dao

import androidx.room.*
import com.ptd.fpm_client.data.local.entities.Budget
import kotlinx.coroutines.flow.Flow

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets WHERE month = :month AND year = :year")
    fun getBudgetsForMonth(month: Int, year: Int): Flow<List<Budget>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudget(budget: Budget)

    /** Server la nguon dung: xoa ngan sach chi con trong may (da xoa tren server / tao offline truoc day). */
    @Query("DELETE FROM budgets WHERE id NOT IN (:serverIds)")
    suspend fun deleteBudgetsNotIn(serverIds: List<Long>)

    @Update
    suspend fun updateBudget(budget: Budget)

    @Delete
    suspend fun deleteBudget(budget: Budget)

    @Query("UPDATE budgets SET spentAmount = spentAmount + :amount WHERE category = :category AND month = :month AND year = :year")
    suspend fun updateSpentAmount(category: String, month: Int, year: Int, amount: Double)
}
