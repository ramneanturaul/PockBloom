package com.pockbloom.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.pockbloom.app.data.local.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Insert
    suspend fun insert(transaction: TransactionEntity)

    @Update
    suspend fun update(transaction: TransactionEntity): Int

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: String): Int

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: String): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE id = :id")
    fun observeById(id: String): Flow<TransactionEntity?>

    /** Newest first: by local date, then by exact instant. */
    @Query("SELECT * FROM transactions ORDER BY occurredDate DESC, occurredAt DESC, createdAt DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT COUNT(*) FROM transactions WHERE categoryId = :categoryId")
    suspend fun countByCategory(categoryId: Long): Int

    @Query("SELECT COUNT(*) FROM transactions")
    suspend fun count(): Int

    /** T = I_all − E_all for one currency (R6.3), read inside the allocation transaction (R7.3). */
    @Query(
        """
        SELECT COALESCE(SUM(CASE type WHEN 'INCOME' THEN amountMinor ELSE -amountMinor END), 0)
        FROM transactions WHERE currencyCode = :currencyCode
        """,
    )
    suspend fun trackedBalance(currencyCode: String): Long
}
