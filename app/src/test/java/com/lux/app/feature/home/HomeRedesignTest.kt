package com.lux.app.feature.home

import com.lux.app.domain.model.Difficulty
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeKind
import com.lux.app.feature.components.RecipeSectionUi
import com.lux.app.feature.redesign.HomeCircle
import com.lux.app.feature.redesign.LevelFilter
import com.lux.app.feature.redesign.RecipeFilters
import com.lux.app.feature.redesign.RecipeTypeFilter
import com.lux.app.feature.redesign.matches
import com.lux.app.feature.redesign.sentenceCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeRedesignTest {

    private fun recipe(
        id: String,
        name: String = id.uppercase(),
        kind: RecipeKind = RecipeKind.PIZZA,
        heroRank: Int? = null,
        difficulty: Difficulty = Difficulty.EASY,
    ) = Recipe(
        id = id,
        kind = kind,
        name = name,
        imageRef = "placeholder://pizza",
        difficulty = difficulty,
        cookTimeMinutes = 30,
        heroRank = heroRank,
    )

    private val margherita = recipe("margherita", "MARGHERITA", heroRank = 1)
    private val spicyMargherita = recipe("spicy-margherita", "SPICY MARGHERITA", heroRank = 2)
    private val marinara = recipe("marinara", "MARINARA", heroRank = 3)
    private val diavola = recipe("diavola", "DIAVOLA", heroRank = 4)
    private val calabrese = recipe("calabrese", "CALABRESE", heroRank = 5, difficulty = Difficulty.HARD)
    private val bianca = recipe("bianca", "BIANCA")
    private val mojito = recipe("mojito", "MOJITO", kind = RecipeKind.DRINK)
    private val negroni = recipe("negroni", "NEGRONI", kind = RecipeKind.DRINK)
    private val martini = recipe("classic_martini", "CLASSIC MARTINI", kind = RecipeKind.DRINK)
    private val daiquiri = recipe("strawberry_daiquiri", "STRAWBERRY DAIQUIRI", kind = RecipeKind.DRINK)
    private val tiramisu = recipe("tiramisu", "TIRAMISU", kind = RecipeKind.DESSERT)
    private val bruschetta = recipe("bruschetta", "BRUSCHETTA", kind = RecipeKind.STARTER)
    private val caponata = recipe("caponata", "CAPONATA", kind = RecipeKind.SIDE_DISH)

    private val state = HomeUiState(
        isLoading = false,
        heroRecipes = listOf(margherita, spicyMargherita, marinara, diavola, calabrese),
        sections = listOf(
            RecipeSectionUi(
                id = "quick_bake",
                titleKey = "section_quick_bake",
                recipes = listOf(margherita, spicyMargherita, marinara, diavola, bianca),
            ),
            RecipeSectionUi(
                id = "easy_options",
                titleKey = "section_easy_options",
                recipes = listOf(margherita, marinara, bianca),
            ),
            RecipeSectionUi(
                id = "weekend_favorites",
                titleKey = "section_weekend_favorites",
                recipes = listOf(diavola, calabrese),
            ),
        ),
        allRecipes = listOf(
            margherita, spicyMargherita, marinara, diavola, calabrese, bianca,
            mojito, negroni, martini, daiquiri,
            tiramisu, bruschetta, caponata,
        ),
    )

    @Test
    fun pizzaIsTheDefaultFeedWithTopThreeHeroes() {
        val feed = buildHomeFeed(state, HomeCircle.PIZZA, "")
        assertEquals(listOf("margherita", "spicy-margherita", "marinara"), feed.picks.map { it.id })
        assertEquals(listOf("quick_bake", "easy_options", "weekend_favorites"), feed.rows.map { it.id })
        assertEquals(5, feed.rows[0].recipes.size)
        assertFalse(feed.isEmpty)
    }

    @Test
    fun homeHasNoSpicyCircle() {
        assertTrue(HomeCircle.entries.none { it.label == "Spicy" })
        val pizza = buildHomeFeed(state, HomeCircle.PIZZA, "")
        assertTrue(pizza.picks.any { it.id == "spicy-margherita" })
    }

    @Test
    fun drinksCircleFallsBackToItsRecipesAndHidesPizzaRows() {
        val feed = buildHomeFeed(state, HomeCircle.DRINKS, "")
        assertEquals(listOf("mojito", "negroni", "classic_martini"), feed.picks.map { it.id })
        assertTrue(feed.rows.isEmpty())
        assertFalse(feed.isEmpty)
    }

    @Test
    fun doughCircleHasNoRecipesSoTheFeedIsEmpty() {
        val feed = buildHomeFeed(state, HomeCircle.DOUGH, "")
        assertTrue(feed.isEmpty)
    }

    @Test
    fun homeCirclesFollowTheAgreedOrder() {
        assertEquals(
            listOf("All", "Pizza", "Bakery", "Drinks", "Desserts", "Starters", "Side dishes", "Dough"),
            HomeCircle.entries.map { it.label },
        )
        assertEquals(HomeCircle.ALL, HomeCircle.entries.first())
        assertEquals(HomeCircle.DOUGH, HomeCircle.entries.last())
    }

    @Test
    fun allCircleMatchesEveryRecipeAndPicksMixedTypes() {
        listOf(margherita, mojito, tiramisu, bruschetta, caponata).forEach {
            assertTrue(HomeCircle.ALL.matches(it))
        }
        val feed = buildHomeFeed(state, HomeCircle.ALL, "")
        assertEquals(listOf("margherita", "mojito", "tiramisu"), feed.picks.map { it.id })
        assertEquals(listOf("quick_bake", "easy_options", "weekend_favorites"), feed.rows.map { it.id })
        assertEquals(5, feed.rows[0].recipes.size)
    }

    @Test
    fun allCircleSearchAndFiltersCoverEveryKind() {
        val dessert = buildHomeFeed(state, HomeCircle.ALL, "tiramisu")
        assertEquals(listOf("tiramisu"), dessert.picks.map { it.id })

        val drinksOnly = buildHomeFeed(state, HomeCircle.ALL, "", RecipeFilters(type = RecipeTypeFilter.DRINKS))
        assertEquals(listOf("mojito", "negroni", "classic_martini"), drinksOnly.picks.map { it.id })
        assertTrue(drinksOnly.rows.isEmpty())

        val easy = buildHomeFeed(state, HomeCircle.ALL, "", RecipeFilters(level = LevelFilter.EASY))
        assertEquals(listOf("margherita", "mojito", "tiramisu"), easy.picks.map { it.id })
    }

    @Test
    fun newCirclesFilterTheirRecipes() {
        val desserts = buildHomeFeed(state, HomeCircle.DESSERTS, "")
        assertEquals(listOf(tiramisu), desserts.picks)
        assertTrue(desserts.rows.isEmpty())

        val starters = buildHomeFeed(state, HomeCircle.STARTERS, "")
        assertEquals(listOf(bruschetta), starters.picks)
        assertTrue(starters.rows.isEmpty())

        val sideDishes = buildHomeFeed(state, HomeCircle.SIDE_DISHES, "")
        assertEquals(listOf(caponata), sideDishes.picks)
        assertTrue(sideDishes.rows.isEmpty())

        val pizzaIds = buildHomeFeed(state, HomeCircle.PIZZA, "").picks.map { it.id }
        assertFalse(pizzaIds.any { it in listOf(tiramisu.id, bruschetta.id, caponata.id) })
    }

    @Test
    fun searchFiltersPicksAndRowsByName() {
        val feed = buildHomeFeed(state, HomeCircle.PIZZA, "marg")
        assertEquals(listOf("margherita", "spicy-margherita"), feed.picks.map { it.id })
        assertEquals(listOf("quick_bake", "easy_options"), feed.rows.map { it.id })
        assertEquals(listOf("margherita", "spicy-margherita"), feed.rows[0].recipes.map { it.id })

        val none = buildHomeFeed(state, HomeCircle.PIZZA, "sushi")
        assertTrue(none.isEmpty)
    }

    @Test
    fun searchFindsNonHeroRecipesInTheCircle() {
        val feed = buildHomeFeed(state, HomeCircle.PIZZA, "bianca")
        assertEquals(listOf("bianca"), feed.picks.map { it.id })
        assertEquals(listOf("quick_bake", "easy_options"), feed.rows.map { it.id })
    }

    @Test
    fun filterPopupFiltersPicksAndRows() {
        val easy = buildHomeFeed(state, HomeCircle.PIZZA, "", RecipeFilters(level = LevelFilter.EASY))
        assertEquals(listOf("margherita", "spicy-margherita", "marinara"), easy.picks.map { it.id })
        assertEquals(listOf("quick_bake", "easy_options", "weekend_favorites"), easy.rows.map { it.id })
        assertEquals(listOf("diavola"), easy.rows[2].recipes.map { it.id })

        val hard = buildHomeFeed(state, HomeCircle.PIZZA, "", RecipeFilters(level = LevelFilter.HARD))
        assertEquals(listOf("calabrese"), hard.picks.map { it.id })
        assertEquals(listOf("weekend_favorites"), hard.rows.map { it.id })
        assertEquals(listOf("calabrese"), hard.rows[0].recipes.map { it.id })

        val drinks = buildHomeFeed(state, HomeCircle.PIZZA, "", RecipeFilters(type = RecipeTypeFilter.DRINKS))
        assertTrue(drinks.isEmpty)

        val dessert = buildHomeFeed(state, HomeCircle.DESSERTS, "", RecipeFilters(type = RecipeTypeFilter.DESSERT))
        assertEquals(listOf("tiramisu"), dessert.picks.map { it.id })
    }

    @Test
    fun sectionTitlesUseSentenceCase() {
        assertEquals("Quick bake", sentenceCase("Quick Bake"))
        assertEquals("Easy options", sentenceCase("Easy Options"))
        assertEquals("Weekend picks", sentenceCase("Weekend Picks"))
        assertEquals("Drinks", sentenceCase("Drinks"))
    }
}
