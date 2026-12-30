package com.lux.app.domain.search

import com.lux.app.core.locale.LuxLanguage
import com.lux.app.core.locale.LuxLocaleState
import com.lux.app.domain.model.BakeInstruction
import com.lux.app.domain.model.Difficulty
import com.lux.app.domain.model.PizzaRecipe
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeKind
import com.lux.app.domain.model.Topping
import com.lux.app.feature.redesign.SortFilter
import com.lux.app.feature.redesign.sortRecipes
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PersianSearchTest {

    @Before
    fun setUp() {
        LuxLocaleState.language = LuxLanguage.ENGLISH
        RecipeOriginals.clear()
    }

    @After
    fun tearDown() {
        LuxLocaleState.language = LuxLanguage.ENGLISH
        RecipeOriginals.clear()
    }

    private fun pizza(
        id: String,
        name: String,
        topping: String,
        description: String,
    ) = Recipe(
        id = id,
        kind = RecipeKind.PIZZA,
        name = name,
        description = description,
        imageRef = "placeholder://pizza",
        difficulty = Difficulty.EASY,
        cookTimeMinutes = 25,
        isPreloaded = true,
        pizza = PizzaRecipe(
            toppings = listOf(Topping(name = topping, gramsPerPizza = 80.0)),
            baking = BakeInstruction(preheatTempC = 260, bakeTempC = 260, bakeSeconds = 480),
        ),
    )

    private val englishMargherita = pizza(
        id = "margherita",
        name = "Margherita Pizza",
        topping = "fresh mozzarella",
        description = "Classic Neapolitan with tomato and basil",
    )

    private val persianMargherita = pizza(
        id = "margherita",
        name = "پیتزای مارگاریتا",
        topping = "موتزارلای تازه",
        description = "یه اصیل ناپلی با گوجه و ریحون",
    )

    @Test
    fun persianTextFoldsArabicLettersDigitsAndZwnj() {
        assertEquals("پیتزا", SearchText.normalize("پيتزا"))
        assertEquals("کتاب", SearchText.normalize("كتاب"))
        assertEquals("اب", SearchText.normalize("آب"))
        assertEquals("180 درجه", SearchText.normalize("۱۸۰ درجه"))
        assertEquals("دسته بندی", SearchText.normalize("دسته‌بندی"))
        assertEquals(SearchText.normalize("پیتزای مارگاریتا"), SearchText.normalize("پيتزای مارگاریتا"))
    }

    @Test
    fun persianCollationFollowsPersianAlphabet() {
        val names = listOf("گوشت", "کیک", "پیتزا", "خمیر", "آرد", "ماست")
        assertEquals(
            listOf("آرد", "پیتزا", "خمیر", "کیک", "گوشت", "ماست"),
            names.sortedWith(PersianCollation.byName { it }),
        )
        assertTrue(PersianCollation.compare("پيتزا", "پیتزا") == 0)
        assertTrue(PersianCollation.compare("پیتزا", "خمیر") < 0)
    }

    @Test
    fun persianQueryFindsLocalizedRecipesAndToleratesTypos() {
        LuxLocaleState.language = LuxLanguage.PERSIAN
        RecipeOriginals.remember(listOf(englishMargherita))
        val recipes = listOf(persianMargherita)

        val exact = RecipeSearch.search(recipes, "مارگاریتا")
        assertEquals(listOf("margherita"), exact.recipes.map { it.id })

        val withArabicYeh = RecipeSearch.search(recipes, "پيتزا")
        assertEquals(listOf("margherita"), withArabicYeh.recipes.map { it.id })

        val typo = RecipeSearch.search(recipes, "مارگریتا")
        assertEquals(listOf("margherita"), typo.recipes.map { it.id })
        assertNotNull(typo.correction)

        val ingredient = RecipeSearch.search(recipes, "موتزارلا")
        assertEquals(listOf("margherita"), ingredient.recipes.map { it.id })
    }

    @Test
    fun latinQueryInPersianModeFallsBackToEnglishContent() {
        LuxLocaleState.language = LuxLanguage.PERSIAN
        RecipeOriginals.remember(listOf(englishMargherita))
        val recipes = listOf(persianMargherita)

        val name = RecipeSearch.search(recipes, "margherita")
        assertEquals(listOf("margherita"), name.recipes.map { it.id })
        // The result is still the localized recipe shown on screen.
        assertEquals("پیتزای مارگاریتا", name.recipes.first().name)

        val ingredient = RecipeSearch.search(recipes, "mozzarella")
        assertEquals(listOf("margherita"), ingredient.recipes.map { it.id })

        val cook = IngredientSearch.search(recipes, "mozzarella")
        assertEquals(listOf("margherita"), cook.matches.map { it.recipe.id })
    }

    @Test
    fun englishSearchIsUnchangedInEnglishMode() {
        RecipeOriginals.remember(listOf(englishMargherita))
        val recipes = listOf(englishMargherita)
        val result = RecipeSearch.search(recipes, "margherita")
        assertEquals(listOf("margherita"), result.recipes.map { it.id })
        assertTrue(RecipeSearch.search(recipes, "mozzarella").recipes.isNotEmpty())
    }

    @Test
    fun sortAzUsesPersianAlphabet() {
        val recipes = listOf(
            englishMargherita.copy(id = "g", name = "گوشت"),
            englishMargherita.copy(id = "k", name = "کیک"),
            englishMargherita.copy(id = "p", name = "پیتزا"),
            englishMargherita.copy(id = "a", name = "آرد"),
        )
        assertEquals(
            listOf("a", "p", "k", "g"),
            sortRecipes(recipes, SortFilter.A_Z).map { it.id },
        )
    }
}
