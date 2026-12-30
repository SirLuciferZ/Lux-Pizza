package com.lux.app.data.localization

import com.lux.app.domain.model.RecipeNameLanguage
import com.lux.app.domain.model.RecipeNamesFile
import com.lux.app.domain.model.flagEmoji
import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeNamesAssetTest {

    private val json = Json { ignoreUnknownKeys = true }
    private val names = json.decodeFromString<RecipeNamesFile>(asset("translations/recipe_names.json"))
    private val recipesFa: Map<String, String> = json.decodeFromString(asset("translations/recipes_fa.json"))

    private data class SourceRecipe(val id: String, val name: String, val country: String?)

    private val sources: List<SourceRecipe> = GROUPS.flatMap { group ->
        json.parseToJsonElement(asset("preloaded/${group}_recipes.json"))
            .jsonObject.getValue("recipes")
            .jsonArray
            .map { element ->
                val obj = element.jsonObject
                SourceRecipe(
                    id = obj.getValue("id").jsonPrimitive.content,
                    name = obj.getValue("name").jsonPrimitive.content,
                    country = obj["country"]?.jsonPrimitive?.contentOrNull,
                )
            }
    }

    @Test
    fun everyPreloadedRecipeHasOriginAndFiveNames() {
        assertEquals(2104, sources.size)
        assertEquals(sources.size, names.recipes.size)
        sources.forEach { src ->
            val entry = names.recipes[src.id]
            assertNotNull("${src.id} missing", entry)
            entry!!
            assertTrue("${src.id} country blank", entry.country.isNotBlank())
            assertTrue("${src.id} country not in map: ${entry.country}", names.countries.containsKey(entry.country))
            if (src.country != null) assertEquals("${src.id} keeps stored country", src.country, entry.country)
            val namesByKey = listOf("it" to entry.it, "fa" to entry.fa, "ar" to entry.ar, "es" to entry.es, "fr" to entry.fr)
            namesByKey.forEach { (key, value) ->
                assertTrue("${src.id} $key blank", value.isNotBlank())
                assertFalse("${src.id} $key newline/tab", value.contains('\n') || value.contains('\t'))
                assertEquals("${src.id} $key trimmed", value, value.trim())
                assertFalse("${src.id} $key double space", value.contains("  "))
            }
            assertEquals("${src.id} Persian name comes from recipes_fa", recipesFa[src.name], entry.fa)
        }
    }

    @Test
    fun namesUseTheirOwnScripts() {
        val arabic = Regex("[\\u0600-\\u06FF]")
        val latin = Regex("[A-Za-z\\u00C0-\\u024F\\u1E00-\\u1EFF]")
        val asciiAlnum = Regex("[A-Za-z0-9]")
        names.recipes.forEach { (id, entry) ->
            assertTrue("$id Arabic script: ${entry.ar}", arabic.containsMatchIn(entry.ar))
            assertFalse("$id Arabic has Latin/digits: ${entry.ar}", asciiAlnum.containsMatchIn(entry.ar))
            listOf("it" to entry.it, "es" to entry.es, "fr" to entry.fr).forEach { (key, value) ->
                assertTrue("$id $key Latin script: $value", latin.containsMatchIn(value))
                assertFalse("$id $key has Arabic: $value", arabic.containsMatchIn(value))
            }
        }
    }

    @Test
    fun countriesHavePersianNameAndIsoCode() {
        assertEquals(158, names.countries.size)
        assertEquals("GB", names.countries["Scotland"]?.code)
        assertEquals("US", names.countries["USA"]?.code)
        assertEquals("IR", names.countries["Iran"]?.code)
        assertEquals("IT", names.countries["Italy"]?.code)
        names.countries.forEach { (english, country) ->
            assertTrue("$english Persian name blank", country.fa.isNotBlank())
            assertFalse("$english Persian name has Latin/digits: ${country.fa}", Regex("[A-Za-z0-9]").containsMatchIn(country.fa))
            assertTrue("$english code: ${country.code}", Regex("[A-Z]{2}").matches(country.code))
        }
    }

    @Test
    fun persianAndImpastoRecipesAreAssignedToTheirOrigin() {
        val persian = names.recipes.filterKeys { it.startsWith("cand_persian_") }
        assertEquals(387, persian.size)
        persian.forEach { (id, entry) -> assertEquals("$id origin", "Iran", entry.country) }
        val impasto = names.recipes.filterKeys { it.startsWith("cand_dough_impasto_") }
        assertEquals(10, impasto.size)
        listOf("neapolitan", "roman", "sicilian", "focaccia", "pinsa").forEach { style ->
            assertEquals("cand_dough_impasto_$style", "Italy", impasto.getValue("cand_dough_impasto_$style").country)
        }
        listOf("new-york", "detroit", "grandma", "tavern").forEach { style ->
            assertEquals("cand_dough_impasto_$style", "USA", impasto.getValue("cand_dough_impasto_$style").country)
        }
    }

    @Test
    fun baseRecipesUseTheirDishOrigin() {
        assertEquals("India", names.recipes.getValue("cand_food_bbc_chicken-tikka-masala").country)
        assertEquals("Mexico", names.recipes.getValue("cand_food_bbc_chilli-con-carne-recipe").country)
        assertEquals("Mexico", names.recipes.getValue("cand_pizza_pizza-a-la-mexicana-with-corn-chorizo-and-jalapenos").country)
        assertEquals("Italy", names.recipes.getValue("cand_pizza_prosciutto-e-funghi").country)
        assertEquals("USA", names.recipes.getValue("cand_pizza_detroit-red-top").country)
        assertEquals("France", names.recipes.getValue("cand_dough_ka_easy-crusty-baguettes").country)
    }

    @Test
    fun infoListsTheFiveNamesInOrder() {
        val id = "cand_pizza_prosciutto-e-funghi"
        val info = names.info(id)
        assertNotNull(info)
        info!!
        assertEquals("Italy", info.country)
        assertEquals("ایتالیا", info.countryPersian)
        assertEquals("🇮🇹", info.flag)
        assertEquals(
            listOf(
                RecipeNameLanguage.ITALIAN,
                RecipeNameLanguage.PERSIAN,
                RecipeNameLanguage.ARABIC,
                RecipeNameLanguage.SPANISH,
                RecipeNameLanguage.FRENCH,
            ),
            info.names.map { it.language },
        )
        val entry = names.recipes.getValue(id)
        assertEquals(listOf(entry.it, entry.fa, entry.ar, entry.es, entry.fr), info.names.map { it.name })
    }

    @Test
    fun userRecipesHaveNoNameInfo() {
        assertNull(names.info("user_recipe_123"))
        assertNull(names.info(""))
    }

    @Test
    fun flagEmojiUsesRegionalIndicators() {
        assertEquals("🇮🇹", flagEmoji("IT"))
        assertEquals("🇬🇧", flagEmoji("GB"))
        assertEquals("🇺🇸", flagEmoji("US"))
        assertEquals("", flagEmoji(null))
        assertEquals("", flagEmoji(""))
        assertEquals("", flagEmoji("I"))
        assertEquals("", flagEmoji("I1"))
        assertEquals("", flagEmoji("it"))
    }

    private fun asset(name: String): String = File("src/main/assets/$name").readText()

    private companion object {
        val GROUPS = listOf("pizza", "dough", "drink", "bakery", "food", "ingredient", "dessert", "starter", "side_dish")
    }
}
