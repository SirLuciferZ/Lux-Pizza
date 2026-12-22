package com.lux.app.data.local.seed

import android.content.Context
import com.lux.app.di.IoDispatcher
import com.lux.app.domain.model.SeedFile
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

@Singleton
class SeedRecipeLoader @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    private val json = Json {
        ignoreUnknownKeys = true
    }

    suspend fun load(): SeedFile = withContext(ioDispatcher) {
        context.assets.open(SEED_FILE).bufferedReader().use { reader ->
            json.decodeFromString<SeedFile>(reader.readText())
        }
    }

    companion object {
        const val SEED_FILE = "recipes_seed.json"
    }
}
