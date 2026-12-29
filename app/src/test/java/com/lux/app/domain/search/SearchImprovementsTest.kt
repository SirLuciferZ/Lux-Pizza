package com.lux.app.domain.search

import com.lux.app.domain.model.BakeInstruction
import com.lux.app.domain.model.Difficulty
import com.lux.app.domain.model.DishRecipe
import com.lux.app.domain.model.DrinkIngredient
import com.lux.app.domain.model.DrinkRecipe
import com.lux.app.domain.model.Lesson
import com.lux.app.domain.model.PizzaRecipe
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeIngredientLine
import com.lux.app.domain.model.RecipeKind
import com.lux.app.domain.model.RecipeStep
import com.lux.app.domain.model.SavedItem
import com.lux.app.domain.model.SavedItemContent
import com.lux.app.domain.model.SavedItemRef
import com.lux.app.domain.model.Topping
import com.lux.app.domain.model.UserFoodData
import com.lux.app.domain.model.UserRecipeData
import com.lux.app.domain.model.UserRecipeStep
import com.lux.app.domain.model.UserRecipeType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchImprovementsTest {

    private fun recipe(
        id: String,
        name: String,
        kind: RecipeKind = RecipeKind.PIZZA,
        description: String? = null,
        pizza: PizzaRecipe? = null,
        drink: DrinkRecipe? = null,
        dish: DishRecipe? = null,
        userRecipe: UserRecipeData? = null,
    ) = Recipe(
        id = id,
        kind = kind,
        name = name,
        description = description,
        imageRef = "",
        difficulty = Difficulty.EASY,
        cookTimeMinutes = 30,
        pizza = pizza,
        drink = drink,
        dish = dish,
        userRecipe = userRecipe,
    )

    private val margherita = recipe(
        id = "margherita",
        name = "MARGHERITA",
        description = "The classic Neapolitan pizza with tomato, mozzarella and basil.",
        pizza = PizzaRecipe(
            toppings = listOf(Topping("Mozzarella", 80.0), Topping("Fresh basil", 5.0), Topping("Tomato", 50.0)),
            baking = BakeInstruction(preheatTempC = 260, bakeTempC = 450, bakeSeconds = 90),
        ),
    )

    private val pepperoni = recipe(
        id = "pepperoni",
        name = "PEPPERONI",
        pizza = PizzaRecipe(
            toppings = listOf(Topping("Pepperoni", 60.0), Topping("Mozzarella", 80.0)),
            baking = BakeInstruction(preheatTempC = 260, bakeTempC = 450, bakeSeconds = 90),
        ),
    )

    private val mojito = recipe(
        id = "mojito",
        name = "MOJITO",
        kind = RecipeKind.DRINK,
        drink = DrinkRecipe(
            alcoholic = false,
            ingredients = listOf(DrinkIngredient("Lime", 30.0), DrinkIngredient("Mint", 10.0)),
        ),
    )

    private val chocolateCake = recipe(
        id = "chocolate_cake",
        name = "CHOCOLATE CAKE",
        kind = RecipeKind.BAKERY,
    )

    private val chickenTikka = recipe(
        id = "chicken_tikka",
        name = "CHICKEN TIKKA MASALA",
        kind = RecipeKind.FOOD,
        dish = DishRecipe(
            ingredients = listOf(
                RecipeIngredientLine("Chicken breast", 500.0),
                RecipeIngredientLine("Basmati rice", 300.0),
                RecipeIngredientLine("Tomato passata", 200.0),
            ),
        ),
    )

    private val all = listOf(margherita, pepperoni, mojito, chocolateCake, chickenTikka)

    @Test
    fun synonymsFindRecipes() {
        assertTrue(RecipeSearch.search(all, "veggie").recipes.any { it.id == "margherita" })
        assertEquals(listOf("chocolate_cake"), RecipeSearch.search(all, "dessert").recipes.map { it.id })
        assertEquals(listOf("pepperoni"), RecipeSearch.search(all, "salami").recipes.map { it.id })
        assertEquals(listOf("mojito"), RecipeSearch.search(all, "soda").recipes.map { it.id })
    }

    @Test
    fun synonymReasonNamesTheTypedWord() {
        val result = RecipeSearch.search(all, "veggie")
        val reason = result.reasons.getValue("margherita")
        assertEquals(MatchReasonKind.SYNONYM, reason.kind)
        assertEquals("veggie", reason.text)
    }

    @Test
    fun ingredientReasonNamesTheIngredient() {
        val result = RecipeSearch.search(all, "mozzarella")
        val reason = result.reasons.getValue("margherita")
        assertEquals(MatchReasonKind.INGREDIENT, reason.kind)
        assertEquals("Mozzarella", reason.text)
    }

    @Test
    fun descriptionReasonIsReported() {
        val result = RecipeSearch.search(all, "neapolitan")
        assertEquals(listOf("margherita"), result.recipes.map { it.id })
        assertEquals(MatchReasonKind.DESCRIPTION, result.reasons.getValue("margherita").kind)
    }

    @Test
    fun nameMatchHasNameReason() {
        val result = RecipeSearch.search(all, "margherita")
        assertEquals(MatchReasonKind.NAME, result.reasons.getValue("margherita").kind)
    }

    @Test
    fun stepsAreSearchable() {
        val userRecipe = recipe(
            id = "saffron_rice",
            name = "SPICED RICE",
            kind = RecipeKind.FOOD,
            userRecipe = UserRecipeData(
                type = UserRecipeType.FOOD,
                steps = listOf(UserRecipeStep("Add saffron and stir gently")),
                food = UserFoodData(ingredients = listOf(RecipeIngredientLine("Rice", 200.0))),
            ),
        )
        val result = RecipeSearch.search(listOf(userRecipe, margherita), "saffron")
        assertEquals(listOf("saffron_rice"), result.recipes.map { it.id })
        assertEquals(MatchReasonKind.STEPS, result.reasons.getValue("saffron_rice").kind)
    }

    @Test
    fun notesAreSearchable() {
        val notes = mapOf("margherita" to "Use less salt in the sauce")
        val result = RecipeSearch.search(all, "salt", notes)
        assertEquals(listOf("margherita"), result.recipes.map { it.id })
        assertEquals(MatchReasonKind.NOTE, result.reasons.getValue("margherita").kind)
    }

    @Test
    fun tagReasonIsReported() {
        val result = RecipeSearch.search(all, "vegetarian")
        assertTrue(result.recipes.any { it.id == "margherita" })
        assertEquals(MatchReasonKind.TAG, result.reasons.getValue("margherita").kind)
    }

    @Test
    fun ingredientSearchRanksByMatchedCount() {
        val result = IngredientSearch.search(all, "chicken, rice")
        assertEquals("chicken_tikka", result.matches.first().recipe.id)
        assertEquals(2, result.matches.first().matched.size)
        assertTrue(result.matches.first().missing.isEmpty())
        assertEquals(2, result.matches.first().total)
    }

    @Test
    fun ingredientSearchFindsMargherita() {
        val result = IngredientSearch.search(all, "mozzarella, basil, tomato")
        assertEquals("margherita", result.matches.first().recipe.id)
        assertEquals(3, result.matches.first().matched.size)
        assertTrue(result.matches.first().missing.isEmpty())
    }

    @Test
    fun ingredientSearchReportsMissingIngredients() {
        val result = IngredientSearch.search(all, "mozzarella, pineapple")
        val match = result.matches.first { it.recipe.id == "margherita" }
        assertEquals(listOf("mozzarella"), match.matched)
        assertEquals(listOf("pineapple"), match.missing)
        assertEquals(2, match.total)
    }

    @Test
    fun ingredientQuerySplitsOnCommasSemicolonsAndNewLines() {
        assertEquals(
            listOf("chicken", "rice", "tomato", "basil"),
            IngredientSearch.parseIngredients(" chicken, rice; tomato\nbasil "),
        )
        assertTrue(IngredientSearch.parseIngredients("  ,  ").isEmpty())
    }

    @Test
    fun globalSearchGroupsAndLimits() {
        val recipes = (1..12).map { index -> recipe("pizza_$index", "PIZZA $index") }
        val lessons = (1..7).map { index ->
            Lesson(id = "lesson_$index", type = "VIDEO", title = "Pizza lesson $index", topic = "Dough", level = "Easy", length = 5)
        }
        val saved = (1..6).map { index ->
            val item = recipe("saved_$index", "PIZZA SAVED $index")
            SavedItem(
                ref = SavedItemRef.recipe(item.id),
                savedAt = 0L,
                categoryIds = emptySet(),
                content = SavedItemContent.RecipeItem(item),
            )
        }
        val result = GlobalSearch.search(
            recipes = recipes,
            lessons = lessons,
            savedItems = saved,
            savedName = { item -> (item.content as SavedItemContent.RecipeItem).recipe.name },
            query = "pizza",
        )
        assertEquals(10, result.recipes.size)
        assertEquals(12, result.recipeTotal)
        assertEquals(5, result.lessons.size)
        assertEquals(7, result.lessonTotal)
        assertEquals(5, result.saved.size)
        assertEquals(6, result.savedTotal)
        assertTrue(result.suggestions.isNotEmpty())
    }

    @Test
    fun globalSearchFindsSavedItemsByTypo() {
        val item = SavedItem(
            ref = SavedItemRef.recipe("margherita"),
            savedAt = 0L,
            categoryIds = emptySet(),
            content = SavedItemContent.RecipeItem(margherita),
        )
        val result = GlobalSearch.search(
            recipes = emptyList(),
            lessons = emptyList(),
            savedItems = listOf(item),
            savedName = { "MARGHERITA" },
            query = "margrita",
        )
        assertEquals(listOf("margherita"), result.saved.map { it.ref.id })
        assertEquals("MARGHERITA", result.correction)
    }

    @Test
    fun globalSearchWithBlankQueryIsEmpty() {
        val result = GlobalSearch.search(
            recipes = all,
            lessons = emptyList(),
            savedItems = emptyList(),
            savedName = { "" },
            query = "   ",
        )
        assertTrue(result.isEmpty)
        assertTrue(result.recipes.isEmpty())
        assertTrue(result.lessons.isEmpty())
        assertTrue(result.saved.isEmpty())
        assertNull(result.correction)
    }

    @Test
    fun savedItemSearchIsTypoTolerant() {
        val items = listOf(
            SavedItem(
                ref = SavedItemRef.recipe("margherita"),
                savedAt = 0L,
                categoryIds = emptySet(),
                content = SavedItemContent.RecipeItem(margherita),
            ),
            SavedItem(
                ref = SavedItemRef.lesson("dough_basics"),
                savedAt = 0L,
                categoryIds = emptySet(),
                content = SavedItemContent.LessonItem(
                    Lesson(id = "dough_basics", type = "VIDEO", title = "Dough basics", topic = "Dough", level = "Easy", length = 5),
                ),
            ),
        )
        val result = searchSavedItems(items, listOf("MARGHERITA", "Dough basics"), "margrita")
        assertEquals(listOf("margherita"), result.items.map { it.ref.id })
        assertEquals("MARGHERITA", result.correction)
    }
}
