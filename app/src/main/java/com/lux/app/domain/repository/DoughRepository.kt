package com.lux.app.domain.repository

import com.lux.app.domain.dough.DoughConfig
import com.lux.app.domain.dough.DoughHistoryEntry
import com.lux.app.domain.dough.DoughSnapshot
import com.lux.app.domain.dough.DoughTimer
import com.lux.app.domain.dough.SavedDoughRecipe
import kotlinx.coroutines.flow.Flow

/** Saved dough recipes, dough history, and step timers. */
interface DoughRepository {
    val savedRecipes: Flow<List<SavedDoughRecipe>>
    val history: Flow<List<DoughHistoryEntry>>
    val timers: Flow<List<DoughTimer>>

    suspend fun saveRecipe(config: DoughConfig, snapshot: DoughSnapshot, savedAt: Long)

    suspend fun removeSaved(configKey: String)

    /**
     * Adds a history entry unless the newest entry has the same configuration.
     * Keeps only the newest [com.lux.app.domain.dough.DoughLimits.HISTORY_LIMIT] entries.
     */
    suspend fun recordHistory(config: DoughConfig, snapshot: DoughSnapshot, recordedAt: Long)

    suspend fun deleteHistory(id: Long)

    suspend fun clearHistory()

    suspend fun getTimers(): List<DoughTimer>

    suspend fun getTimer(stepNumber: Int): DoughTimer?

    suspend fun upsertTimer(timer: DoughTimer)

    suspend fun deleteTimer(stepNumber: Int)
}
