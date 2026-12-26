package com.lux.app.data.local.db

import androidx.room.TypeConverter
import com.lux.app.domain.model.Difficulty
import com.lux.app.domain.model.RecipeKind
import com.lux.app.domain.model.SyncStatus

class Converters {
    @TypeConverter
    fun difficultyToString(value: Difficulty): String = value.name

    @TypeConverter
    fun stringToDifficulty(value: String): Difficulty = Difficulty.valueOf(value)

    @TypeConverter
    fun syncStatusToString(value: SyncStatus): String = value.name

    @TypeConverter
    fun stringToSyncStatus(value: String): SyncStatus = SyncStatus.valueOf(value)

    @TypeConverter
    fun recipeKindToString(value: RecipeKind): String = value.name

    @TypeConverter
    fun stringToRecipeKind(value: String): RecipeKind =
        runCatching { RecipeKind.valueOf(value) }.getOrDefault(RecipeKind.PIZZA)
}
