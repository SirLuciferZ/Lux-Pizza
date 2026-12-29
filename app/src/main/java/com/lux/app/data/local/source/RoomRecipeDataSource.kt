package com.lux.app.data.local.source

import android.util.Log
import androidx.room.withTransaction
import com.lux.app.data.local.db.LuxDatabase
import com.lux.app.data.local.db.RecipeDao
import com.lux.app.data.local.db.RecipeEntity
import com.lux.app.data.local.db.RecipeSectionEntity
import com.lux.app.data.local.db.SectionDao
import com.lux.app.data.local.db.SectionEntity
import com.lux.app.domain.model.BakeryRecipe
import com.lux.app.domain.model.DishRecipe
import com.lux.app.domain.model.DoughRecipe
import com.lux.app.domain.model.DrinkRecipe
import com.lux.app.domain.model.PizzaRecipe
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeKind
import com.lux.app.domain.model.RecipeSection
import com.lux.app.domain.model.UserRecipeData
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Singleton
class RoomRecipeDataSource @Inject constructor(
    private val database: LuxDatabase,
    private val recipeDao: RecipeDao,
    private val sectionDao: SectionDao,
) : RecipeDataSource {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    /** Decoded recipe with the [RecipeEntity.updatedAt] it was read from. */
    private class CachedRecipe(val updatedAt: Long, val recipe: Recipe)

    /**
     * Decoded recipes by id. Rows whose id, updatedAt and section links did not change are reused
     * as the same [Recipe] instances, so a database emission only decodes the rows that changed
     * and every screen shares the same objects (which also lets search reuse its documents).
     */
    private val recipeCache = ConcurrentHashMap<String, CachedRecipe>()

    override fun observeRecipes(): Flow<List<Recipe>> =
        combine(recipeDao.observeStamps(), sectionDao.observeLinks()) { stamps, links ->
            val sectionIdsByRecipe = links.groupBy({ it.recipeId }, { it.sectionId })
            val changedIds = ArrayList<String>()
            for (stamp in stamps) {
                if (recipeCache[stamp.id]?.updatedAt != stamp.updatedAt) changedIds += stamp.id
            }
            if (changedIds.isNotEmpty()) {
                recipeDao.getByIds(changedIds).forEach { entity ->
                    val sectionIds = sectionIdsByRecipe[entity.id].orEmpty().toSet()
                    readRecipeOrNull(entity.id, "observeRecipes") {
                        entity.toDomain(sectionIds)
                    }?.let { recipe -> recipeCache[entity.id] = CachedRecipe(entity.updatedAt, recipe) }
                }
            }
            val recipes = ArrayList<Recipe>(stamps.size)
            for (stamp in stamps) {
                val cached = recipeCache[stamp.id] ?: continue
                val sectionIds = sectionIdsByRecipe[stamp.id].orEmpty().toSet()
                val recipe = if (cached.recipe.sectionIds == sectionIds) {
                    cached.recipe
                } else {
                    cached.recipe.copy(sectionIds = sectionIds)
                        .also { recipeCache[stamp.id] = CachedRecipe(stamp.updatedAt, it) }
                }
                recipes += recipe
            }
            recipes
        }

    override fun observeRecipe(id: String): Flow<Recipe?> =
        combine(recipeDao.observeById(id), sectionDao.observeLinks()) { entity, links ->
            val sectionIds = links.filter { it.recipeId == id }.map { it.sectionId }.toSet()
            entity?.let { readRecipeOrNull(id, "observeRecipe") { it.toDomain(sectionIds) } }
        }

    override fun observeSections(): Flow<List<RecipeSection>> =
        sectionDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getRecipe(id: String): Recipe? {
        val entity = recipeDao.getById(id) ?: return null
        val sectionIds = sectionDao.getSectionIds(id).toSet()
        return readRecipeOrNull(id, "getRecipe") { entity.toDomain(sectionIds) }
    }

    override suspend fun count(): Int = recipeDao.count()

    override suspend fun countPreloaded(): Int = recipeDao.countPreloaded()

    override suspend fun upsertAll(recipes: List<Recipe>) {
        database.withTransaction {
            recipeDao.upsertAll(recipes.map { it.toEntity() })
            upsertLinks(recipes, sectionDao.getAllIds().toSet())
        }
    }

    override suspend fun replaceAll(recipes: List<Recipe>) {
        database.withTransaction {
            recipeDao.deleteAll()
            recipeDao.upsertAll(recipes.map { it.toEntity() })
            upsertLinks(recipes, sectionDao.getAllIds().toSet())
        }
        recipeCache.clear()
    }

    override suspend fun replacePreloaded(sections: List<RecipeSection>, recipes: List<Recipe>) {
        database.withTransaction {
            val sectionIds = sections.map { it.id }
            sectionDao.upsertSections(sections.map { it.toEntity() })
            if (sectionIds.isEmpty()) {
                sectionDao.deleteAllSections()
            } else {
                sectionDao.deleteSectionsNotIn(sectionIds)
            }

            val recipeIds = recipes.map { it.id }
            if (recipeIds.isEmpty()) {
                recipeDao.deleteAllPreloaded()
            } else {
                recipeDao.deletePreloadedNotIn(recipeIds)
                sectionDao.deleteLinksForRecipes(recipeIds)
            }
            recipeDao.upsertAll(recipes.map { it.toEntity() })
            upsertLinks(recipes, sectionIds.toSet())
        }
        recipeCache.clear()
    }

    override suspend fun deleteUserRecipe(id: String) {
        database.withTransaction {
            recipeDao.softDelete(id, System.currentTimeMillis())
            sectionDao.deleteLinksForRecipes(listOf(id))
        }
    }

    private suspend fun upsertLinks(recipes: List<Recipe>, validSectionIds: Set<String>) {
        val links = recipes.flatMap { recipe ->
            recipe.sectionIds
                .filter { it in validSectionIds }
                .map { sectionId -> RecipeSectionEntity(recipeId = recipe.id, sectionId = sectionId) }
        }
        if (links.isNotEmpty()) {
            sectionDao.upsertLinks(links)
        }
    }

    private fun RecipeEntity.toDomain(sectionIds: Set<String>): Recipe {
        val isPizza = kind == RecipeKind.PIZZA
        return Recipe(
            id = id,
            kind = kind,
            name = name,
            description = description,
            imageRef = imageRef,
            heroImageRef = heroImageRef,
            difficulty = difficulty,
            cookTimeMinutes = cookTimeMinutes,
            sectionIds = sectionIds,
            dough = if (isPizza) json.decodeFromString<DoughRecipe>(doughJson) else null,
            pizza = if (isPizza) json.decodeFromString<PizzaRecipe>(pizzaJson) else null,
            drink = drinkJson?.let { raw ->
                decodeOrNull(id, "drinkJson") { json.decodeFromString<DrinkRecipe>(raw) }
            },
            bakery = bakeryJson?.let { raw ->
                decodeOrNull(id, "bakeryJson") { json.decodeFromString<BakeryRecipe>(raw) }
            },
            dish = dishJson?.let { raw ->
                decodeOrNull(id, "dishJson") { json.decodeFromString<DishRecipe>(raw) }
            },
            isPreloaded = isPreloaded,
            isUserCreated = isUserCreated,
            createdAt = createdAt,
            updatedAt = updatedAt,
            ownerId = ownerId,
            syncStatus = syncStatus,
            revision = revision,
            deletedAt = deletedAt,
            sortOrder = sortOrder,
            heroRank = heroRank,
            prepMinutes = prepMinutes,
            tips = tips,
            userRecipe = userRecipeJson?.let { raw ->
                decodeOrNull(id, "userRecipeJson") { json.decodeFromString<UserRecipeData>(raw) }
            },
        )
    }

    /**
     * Reads one recipe row. A malformed row is logged and skipped instead of vanishing silently.
     */
    private inline fun readRecipeOrNull(
        recipeId: String,
        source: String,
        read: () -> Recipe,
    ): Recipe? = try {
        read()
    } catch (e: Exception) {
        Log.e(TAG, "Could not read recipe '$recipeId' in $source; skipped", e)
        null
    }

    /** Optional JSON columns fall back to null when malformed, but always leave a log entry. */
    private inline fun <T> decodeOrNull(
        recipeId: String,
        field: String,
        decode: () -> T,
    ): T? = try {
        decode()
    } catch (e: Exception) {
        Log.e(TAG, "Recipe '$recipeId': invalid $field JSON; field ignored", e)
        null
    }

    private fun Recipe.toEntity(): RecipeEntity = RecipeEntity(
        id = id,
        name = name,
        description = description,
        imageRef = imageRef,
        heroImageRef = heroImageRef,
        difficulty = difficulty,
        cookTimeMinutes = cookTimeMinutes,
        isPreloaded = isPreloaded,
        isUserCreated = isUserCreated,
        createdAt = createdAt,
        updatedAt = updatedAt,
        ownerId = ownerId,
        syncStatus = syncStatus,
        revision = revision,
        deletedAt = deletedAt,
        sortOrder = sortOrder,
        heroRank = heroRank,
        doughJson = dough?.let { json.encodeToString(it) } ?: "{}",
        pizzaJson = pizza?.let { json.encodeToString(it) } ?: "{}",
        tips = tips,
        prepMinutes = prepMinutes,
        userRecipeJson = userRecipe?.let { json.encodeToString(it) },
        kind = kind,
        drinkJson = drink?.let { json.encodeToString(it) },
        bakeryJson = bakery?.let { json.encodeToString(it) },
        dishJson = dish?.let { json.encodeToString(it) },
    )

    private fun SectionEntity.toDomain(): RecipeSection = RecipeSection(
        id = id,
        titleKey = titleKey,
        sortOrder = sortOrder,
        showOnHome = showOnHome,
        showOnRecipes = showOnRecipes,
    )

    private fun RecipeSection.toEntity(): SectionEntity = SectionEntity(
        id = id,
        titleKey = titleKey,
        sortOrder = sortOrder,
        showOnHome = showOnHome,
        showOnRecipes = showOnRecipes,
    )

    private companion object {
        const val TAG = "LuxRecipes"
    }
}
