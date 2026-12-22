package com.lux.app.data.repository

import com.lux.app.data.local.db.BookmarkDao
import com.lux.app.data.local.db.BookmarkEntity
import com.lux.app.data.local.db.ViewedRecipeDao
import com.lux.app.data.local.db.ViewedRecipeEntity
import com.lux.app.data.local.seed.SeedRecipeLoader
import com.lux.app.data.local.source.RecipeDataSource
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeSection
import com.lux.app.domain.model.SectionSurface
import com.lux.app.domain.model.SectionWithRecipes
import com.lux.app.domain.repository.BookmarkRepository
import com.lux.app.domain.repository.RecipeRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
class RecipeRepositoryImpl @Inject constructor(
    private val dataSource: RecipeDataSource,
    private val seedLoader: SeedRecipeLoader,
    private val viewedRecipeDao: ViewedRecipeDao,
) : RecipeRepository {

    private val syncMutex = Mutex()

    @Volatile
    private var synced = false

    override fun observeRecipes(): Flow<List<Recipe>> = dataSource.observeRecipes()

    override fun observeRecipe(id: String): Flow<Recipe?> = dataSource.observeRecipe(id)

    override fun observeSections(): Flow<List<RecipeSection>> = dataSource.observeSections()

    override fun observeSectionsWithRecipes(surface: SectionSurface): Flow<List<SectionWithRecipes>> =
        combine(dataSource.observeSections(), dataSource.observeRecipes()) { sections, recipes ->
            sections
                .filter { section ->
                    if (surface == SectionSurface.HOME) section.showOnHome else section.showOnRecipes
                }
                .sortedWith(sectionOrder)
                .map { section ->
                    SectionWithRecipes(
                        section = section,
                        recipes = recipesFor(section.id, recipes),
                    )
                }
        }

    override fun observeSection(sectionId: String): Flow<SectionWithRecipes?> =
        combine(dataSource.observeSections(), dataSource.observeRecipes()) { sections, recipes ->
            sections.firstOrNull { it.id == sectionId }?.let { section ->
                SectionWithRecipes(
                    section = section,
                    recipes = recipesFor(sectionId, recipes),
                )
            }
        }

    override suspend fun getRecipe(id: String): Recipe? = dataSource.getRecipe(id)

    override fun observeRecentlyViewed(): Flow<List<Recipe>> =
        combine(viewedRecipeDao.observeIds(), dataSource.observeRecipes()) { ids, recipes ->
            val byId = recipes.associateBy { it.id }
            ids.mapNotNull { id -> byId[id] }
        }

    override suspend fun recordViewed(recipeId: String) {
        viewedRecipeDao.upsert(
            ViewedRecipeEntity(
                recipeId = recipeId,
                viewedAt = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun syncPreloaded() {
        syncMutex.withLock {
            if (synced) return
            val seed = seedLoader.load()
            dataSource.replacePreloaded(seed.sections, seed.recipes)
            synced = true
        }
    }

    private fun recipesFor(sectionId: String, recipes: List<Recipe>): List<Recipe> =
        recipes
            .filter { sectionId in it.sectionIds }
            .sortedWith(recipeOrder)

    private companion object {
        val sectionOrder = compareBy<RecipeSection>({ it.sortOrder }, { it.id })
        val recipeOrder = compareBy<Recipe>({ it.sortOrder }, { it.name })
    }
}

@Singleton
class BookmarkRepositoryImpl @Inject constructor(
    private val bookmarkDao: BookmarkDao,
) : BookmarkRepository {

    override fun observeBookmarks(): Flow<Set<String>> =
        bookmarkDao.observeIds().map { it.toSet() }

    override suspend fun setBookmarked(recipeId: String, bookmarked: Boolean) {
        if (bookmarked) {
            bookmarkDao.upsert(
                BookmarkEntity(
                    recipeId = recipeId,
                    bookmarkedAt = System.currentTimeMillis(),
                ),
            )
        } else {
            bookmarkDao.delete(recipeId)
        }
    }
}
