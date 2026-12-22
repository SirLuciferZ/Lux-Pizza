package com.lux.app.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A saved dough configuration. [configKey] stops the same configuration from being saved twice. */
@Entity(tableName = "saved_dough_recipes")
data class SavedDoughRecipeEntity(
    @PrimaryKey val configKey: String,
    val recipeId: String,
    val count: Int,
    val sizeInches: Int,
    val style: String,
    val hydrationTenths: Int,
    val snapshotJson: String,
    val savedAt: Long,
)

/** One past Dough Maker calculation. */
@Entity(tableName = "dough_history")
data class DoughHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val configKey: String,
    val recipeId: String,
    val count: Int,
    val sizeInches: Int,
    val style: String,
    val hydrationTenths: Int,
    val snapshotJson: String,
    val recordedAt: Long,
)

/**
 * A step timer. [endAtMillis] is the absolute finish time while the timer runs.
 * [phase] is one of IDLE, RUNNING, PAUSED, RINGING.
 */
@Entity(tableName = "dough_timers")
data class DoughTimerEntity(
    @PrimaryKey val stepNumber: Int,
    val durationMs: Long,
    val remainingMs: Long,
    val endAtMillis: Long?,
    val phase: String,
    val ringStartedAtMillis: Long?,
)
