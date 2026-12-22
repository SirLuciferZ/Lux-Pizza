package com.lux.app.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.lux.app.data.local.db.BookmarkDao
import com.lux.app.data.local.db.DoughDao
import com.lux.app.data.local.db.LuxDatabase
import com.lux.app.data.local.db.MIGRATION_1_2
import com.lux.app.data.local.db.MIGRATION_2_3
import com.lux.app.data.local.db.MIGRATION_3_4
import com.lux.app.data.local.db.RecipeDao
import com.lux.app.data.local.db.SectionDao
import com.lux.app.data.local.db.ViewedRecipeDao
import com.lux.app.data.local.source.RecipeDataSource
import com.lux.app.data.local.source.RoomRecipeDataSource
import com.lux.app.data.repository.BookmarkRepositoryImpl
import com.lux.app.data.repository.DoughRepositoryImpl
import com.lux.app.data.repository.RecipeRepositoryImpl
import com.lux.app.data.settings.SettingsRepositoryImpl
import com.lux.app.domain.repository.BookmarkRepository
import com.lux.app.domain.repository.DoughRepository
import com.lux.app.domain.repository.RecipeRepository
import com.lux.app.domain.repository.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
    ): LuxDatabase = Room.databaseBuilder(
        context,
        LuxDatabase::class.java,
        "lux.db",
    ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4).build()

    @Provides
    fun provideRecipeDao(database: LuxDatabase): RecipeDao = database.recipeDao()

    @Provides
    fun provideSectionDao(database: LuxDatabase): SectionDao = database.sectionDao()

    @Provides
    fun provideBookmarkDao(database: LuxDatabase): BookmarkDao = database.bookmarkDao()

    @Provides
    fun provideViewedRecipeDao(database: LuxDatabase): ViewedRecipeDao = database.viewedRecipeDao()

    @Provides
    fun provideDoughDao(database: LuxDatabase): DoughDao = database.doughDao()

    @Provides
    @Singleton
    fun provideDataStore(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        produceFile = { context.preferencesDataStoreFile("lux_settings") },
    )

    @Provides
    @IoDispatcher
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindRecipeDataSource(
        implementation: RoomRecipeDataSource,
    ): RecipeDataSource

    @Binds
    @Singleton
    abstract fun bindRecipeRepository(
        implementation: RecipeRepositoryImpl,
    ): RecipeRepository

    @Binds
    @Singleton
    abstract fun bindBookmarkRepository(
        implementation: BookmarkRepositoryImpl,
    ): BookmarkRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(
        implementation: SettingsRepositoryImpl,
    ): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindDoughRepository(
        implementation: DoughRepositoryImpl,
    ): DoughRepository
}
