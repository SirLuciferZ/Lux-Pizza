package com.lux.app.data.repository

import androidx.room.withTransaction
import com.lux.app.data.local.db.DoughDao
import com.lux.app.data.local.db.DoughHistoryEntity
import com.lux.app.data.local.db.DoughTimerEntity
import com.lux.app.data.local.db.LuxDatabase
import com.lux.app.data.local.db.SavedDoughRecipeEntity
import com.lux.app.domain.dough.DoughConfig
import com.lux.app.domain.dough.DoughHistoryEntry
import com.lux.app.domain.dough.DoughLimits
import com.lux.app.domain.dough.DoughSnapshot
import com.lux.app.domain.dough.DoughStyle
import com.lux.app.domain.dough.DoughTimer
import com.lux.app.domain.dough.SavedDoughRecipe
import com.lux.app.domain.dough.TimerPhase
import com.lux.app.domain.repository.DoughRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Singleton
class DoughRepositoryImpl @Inject constructor(
    private val database: LuxDatabase,
    private val dao: DoughDao,
) : DoughRepository {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override val savedRecipes: Flow<List<SavedDoughRecipe>> =
        dao.observeSaved().map { rows -> rows.mapNotNull { it.toDomainOrNull() } }

    override val history: Flow<List<DoughHistoryEntry>> =
        dao.observeHistory().map { rows -> rows.mapNotNull { it.toDomainOrNull() } }

    override val timers: Flow<List<DoughTimer>> =
        dao.observeTimers().map { rows -> rows.map { it.toDomain() } }

    override suspend fun saveRecipe(
        config: DoughConfig,
        snapshot: DoughSnapshot,
        savedAt: Long,
    ) {
        dao.upsertSaved(
            SavedDoughRecipeEntity(
                configKey = config.configKey,
                recipeId = config.recipeId,
                count = config.count,
                sizeInches = config.sizeInches,
                style = config.style.name,
                hydrationTenths = config.hydrationTenths,
                snapshotJson = json.encodeToString(snapshot),
                savedAt = savedAt,
            ),
        )
    }

    override suspend fun removeSaved(configKey: String) {
        dao.deleteSaved(configKey)
    }

    override suspend fun recordHistory(
        config: DoughConfig,
        snapshot: DoughSnapshot,
        recordedAt: Long,
    ) {
        database.withTransaction {
            val latest = dao.latestHistory()
            if (latest?.configKey == config.configKey) return@withTransaction
            dao.insertHistory(
                DoughHistoryEntity(
                    configKey = config.configKey,
                    recipeId = config.recipeId,
                    count = config.count,
                    sizeInches = config.sizeInches,
                    style = config.style.name,
                    hydrationTenths = config.hydrationTenths,
                    snapshotJson = json.encodeToString(snapshot),
                    recordedAt = recordedAt,
                ),
            )
            dao.trimHistory(DoughLimits.HISTORY_LIMIT)
        }
    }

    override suspend fun deleteHistory(id: Long) {
        dao.deleteHistory(id)
    }

    override suspend fun clearHistory() {
        dao.clearHistory()
    }

    override suspend fun getTimers(): List<DoughTimer> = dao.getTimers().map { it.toDomain() }

    override suspend fun getTimer(stepNumber: Int): DoughTimer? = dao.getTimer(stepNumber)?.toDomain()

    override suspend fun upsertTimer(timer: DoughTimer) {
        dao.upsertTimer(
            DoughTimerEntity(
                stepNumber = timer.stepNumber,
                durationMs = timer.durationMs,
                remainingMs = timer.remainingMs,
                endAtMillis = timer.endAtMillis,
                phase = timer.phase.name,
                ringStartedAtMillis = timer.ringStartedAtMillis,
            ),
        )
    }

    override suspend fun deleteTimer(stepNumber: Int) {
        dao.deleteTimer(stepNumber)
    }

    private fun SavedDoughRecipeEntity.toDomainOrNull(): SavedDoughRecipe? = runCatching {
        SavedDoughRecipe(
            config = DoughConfig(
                recipeId = recipeId,
                count = count,
                sizeInches = sizeInches,
                style = DoughStyle.valueOf(style),
                hydrationTenths = hydrationTenths,
            ),
            snapshot = json.decodeFromString<DoughSnapshot>(snapshotJson),
            savedAt = savedAt,
        )
    }.getOrNull()

    private fun DoughHistoryEntity.toDomainOrNull(): DoughHistoryEntry? = runCatching {
        DoughHistoryEntry(
            id = id,
            config = DoughConfig(
                recipeId = recipeId,
                count = count,
                sizeInches = sizeInches,
                style = DoughStyle.valueOf(style),
                hydrationTenths = hydrationTenths,
            ),
            snapshot = json.decodeFromString<DoughSnapshot>(snapshotJson),
            recordedAt = recordedAt,
        )
    }.getOrNull()

    private fun DoughTimerEntity.toDomain(): DoughTimer = DoughTimer(
        stepNumber = stepNumber,
        durationMs = durationMs,
        remainingMs = remainingMs,
        endAtMillis = endAtMillis,
        phase = runCatching { TimerPhase.valueOf(phase) }.getOrDefault(TimerPhase.IDLE),
        ringStartedAtMillis = ringStartedAtMillis,
    )
}
