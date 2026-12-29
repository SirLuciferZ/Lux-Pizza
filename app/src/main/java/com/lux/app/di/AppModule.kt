package com.lux.app.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.lux.app.data.local.db.BookmarkItemDao
import com.lux.app.data.local.db.CategoryDao
import com.lux.app.data.local.db.CategoryItemDao
import com.lux.app.data.local.db.DoughDao
import com.lux.app.data.local.db.LuxDatabase
import com.lux.app.data.local.db.MIGRATION_1_2
import com.lux.app.data.local.db.MIGRATION_2_3
import com.lux.app.data.local.db.MIGRATION_3_4
import com.lux.app.data.local.db.MIGRATION_4_5
import com.lux.app.data.local.db.MIGRATION_5_6
import com.lux.app.data.local.db.MIGRATION_6_7
import com.lux.app.data.local.db.MIGRATION_7_8
import com.lux.app.data.local.db.MIGRATION_8_9
import com.lux.app.data.local.db.MIGRATION_9_10
import com.lux.app.data.local.db.RecipeDao
import com.lux.app.data.local.db.SectionDao
import com.lux.app.data.local.db.ViewedRecipeDao
import com.lux.app.data.local.source.RecipeDataSource
import com.lux.app.data.local.source.RoomRecipeDataSource
import com.lux.app.data.repository.BookmarkRepositoryImpl
import com.lux.app.data.repository.DoughRepositoryImpl
import com.lux.app.data.repository.RecipeRepositoryImpl
import com.lux.app.data.settings.NoteRepositoryImpl
import com.lux.app.data.settings.SearchHistoryRepositoryImpl
import com.lux.app.data.settings.SettingsRepositoryImpl
import com.lux.app.data.settings.UserProfileRepositoryImpl
import com.lux.app.domain.repository.BookmarkRepository
import com.lux.app.domain.repository.DoughRepository
import com.lux.app.domain.repository.NoteRepository
import com.lux.app.domain.repository.RecipeRepository
import com.lux.app.domain.repository.SearchHistoryRepository
import com.lux.app.domain.repository.SettingsRepository
import com.lux.app.domain.repository.UserProfileRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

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
    ).addMigrations(
        MIGRATION_1_2,
        MIGRATION_2_3,
        MIGRATION_3_4,
        MIGRATION_4_5,
        MIGRATION_5_6,
        MIGRATION_6_7,
        MIGRATION_7_8,
        MIGRATION_8_9,
        MIGRATION_9_10,
    )
        .addCallback(
            object : RoomDatabase.Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    super.onCreate(db)
                    // A fresh install has no migration to add the built-in category, so add it here.
                    db.execSQL(
                        "INSERT OR IGNORE INTO `categories` (`id`, `name`, `pictureUri`, `isBuiltIn`, `lastUsedAt`, `createdAt`) " +
                            "VALUES ('pizza_dough', 'Pizza Dough', NULL, 1, 0, 0)",
                    )
                }
            },
        )
        .build()

    @Provides
    fun provideRecipeDao(database: LuxDatabase): RecipeDao = database.recipeDao()

    @Provides
    fun provideSectionDao(database: LuxDatabase): SectionDao = database.sectionDao()

    @Provides
    fun provideCategoryDao(database: LuxDatabase): CategoryDao = database.categoryDao()

    @Provides
    fun provideBookmarkItemDao(database: LuxDatabase): BookmarkItemDao = database.bookmarkItemDao()

    @Provides
    fun provideCategoryItemDao(database: LuxDatabase): CategoryItemDao = database.categoryItemDao()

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

    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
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

    @Binds
    @Singleton
    abstract fun bindNoteRepository(
        implementation: NoteRepositoryImpl,
    ): NoteRepository

    @Binds
    @Singleton
    abstract fun bindSearchHistoryRepository(
        implementation: SearchHistoryRepositoryImpl,
    ): SearchHistoryRepository

    @Binds
    @Singleton
    abstract fun bindUserProfileRepository(
        implementation: UserProfileRepositoryImpl,
    ): UserProfileRepository
}
