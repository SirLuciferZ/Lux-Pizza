package com.lux.app.data.local.source

import androidx.room.withTransaction
import com.lux.app.data.local.db.LuxDatabase
import com.lux.app.data.local.db.RecipeDao
import com.lux.app.data.local.db.RecipeEntity
import com.lux.app.data.local.db.RecipeSectionEntity
import com.lux.app.data.local.db.SectionDao
import com.lux.app.data.local.db.SectionEntity
import com.lux.app.domain.model.BakeryRecipe
import com.lux.app.domain.model.DoughRecipe
import com.lux.app.domain.model.DrinkRecipe
import com.lux.app.domain.model.PizzaRecipe
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeKind
import com.lux.app.domain.model.RecipeSection
import com.lux.app.domain.model.UserRecipeData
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

    override fun observeRecipes(): Flow<List<Recipe>> =
        combine(recipeDao.observeAll(), sectionDao.observeLinks()) { entities, links ->
            val sectionIdsByRecipe = links.groupBy({ it.recipeId }, { it.sectionId })
            entities.mapNotNull { entity ->
                runCatching {
                    entity.toDomain(sectionIdsByRecipe[entity.id].orEmpty().toSet())
                }.getOrNull()
            }
        }

    override fun observeRecipe(id: String): Flow<Recipe?> =
        combine(recipeDao.observeById(id), sectionDao.observeLinks()) { entity, links ->
            val sectionIds = links.filter { it.recipeId == id }.map { it.sectionId }.toSet()
            entity?.let { runCatching { it.toDomain(sectionIds) }.getOrNull() }
        }

    override fun observeSections(): Flow<List<RecipeSection>> =
        sectionDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getRecipe(id: String): Recipe? {
        val entity = recipeDao.getById(id) ?: return null
        val sectionIds = sectionDao.getSectionIds(id).toSet()
        return runCatching { entity.toDomain(sectionIds) }.getOrNull()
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
                runCatching { json.decodeFromString<DrinkRecipe>(raw) }.getOrNull()
            },
            bakery = bakeryJson?.let { raw ->
                runCatching { json.decodeFromString<BakeryRecipe>(raw) }.getOrNull()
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
                runCatching { json.decodeFromString<UserRecipeData>(raw) }.getOrNull()
            },
        )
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
}
