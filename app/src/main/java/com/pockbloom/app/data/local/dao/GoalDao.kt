package com.pockbloom.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.pockbloom.app.data.local.entity.GoalEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GoalDao {

    @Insert
    suspend fun insert(goal: GoalEntity)

    @Update
    suspend fun update(goal: GoalEntity): Int

    /** The foreign key on `goal_allocations` (ON DELETE CASCADE) removes the history too (R7.10). */
    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun deleteById(id: String): Int

    @Query("SELECT * FROM goals WHERE id = :id")
    suspend fun getById(id: String): GoalEntity?

    @Query("SELECT * FROM goals WHERE id = :id")
    fun observeById(id: String): Flow<GoalEntity?>

    @Query("SELECT * FROM goals ORDER BY sortOrder, createdAt")
    fun observeAll(): Flow<List<GoalEntity>>

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM goals")
    suspend fun maxSortOrder(): Int

    @Query("UPDATE goals SET firstCompletedAt = :at WHERE id = :id AND firstCompletedAt IS NULL")
    suspend fun markFirstCompleted(id: String, at: Long): Int
}
