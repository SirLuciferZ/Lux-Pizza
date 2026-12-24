package com.lux.app.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface DoughDao {

    @Query("SELECT * FROM saved_dough_recipes ORDER BY savedAt DESC")
    fun observeSaved(): Flow<List<SavedDoughRecipeEntity>>

    @Upsert
    suspend fun upsertSaved(entity: SavedDoughRecipeEntity)

    @Query("SELECT * FROM saved_dough_recipes WHERE configKey = :configKey")
    suspend fun getSaved(configKey: String): SavedDoughRecipeEntity?

    @Query("DELETE FROM saved_dough_recipes WHERE configKey = :configKey")
    suspend fun deleteSaved(configKey: String)

    @Query("DELETE FROM saved_dough_recipes")
    suspend fun deleteAllSaved()

    @Query("SELECT * FROM dough_history ORDER BY recordedAt DESC, id DESC")
    fun observeHistory(): Flow<List<DoughHistoryEntity>>

    @Query("SELECT * FROM dough_history ORDER BY recordedAt DESC, id DESC LIMIT 1")
    suspend fun latestHistory(): DoughHistoryEntity?

    @Insert
    suspend fun insertHistory(entity: DoughHistoryEntity): Long

    @Query("DELETE FROM dough_history WHERE id = :id")
    suspend fun deleteHistory(id: Long)

    @Query("DELETE FROM dough_history")
    suspend fun clearHistory()

    /** Keeps only the newest [limit] entries. */
    @Query(
        "DELETE FROM dough_history WHERE id NOT IN (" +
            "SELECT id FROM dough_history ORDER BY recordedAt DESC, id DESC LIMIT :limit" +
            ")",
    )
    suspend fun trimHistory(limit: Int)

    @Query("SELECT * FROM dough_timers ORDER BY stepNumber ASC")
    fun observeTimers(): Flow<List<DoughTimerEntity>>

    @Query("SELECT * FROM dough_timers ORDER BY stepNumber ASC")
    suspend fun getTimers(): List<DoughTimerEntity>

    @Query("SELECT * FROM dough_timers WHERE stepNumber = :stepNumber")
    suspend fun getTimer(stepNumber: Int): DoughTimerEntity?

    @Upsert
    suspend fun upsertTimer(entity: DoughTimerEntity)

    @Query("DELETE FROM dough_timers WHERE stepNumber = :stepNumber")
    suspend fun deleteTimer(stepNumber: Int)
}
