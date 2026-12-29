package com.lux.app.domain.search

/**
 * Curated everyday words that should find recipes even when the recipe uses a different word.
 * Each word is tried at a lower weight than the typed word, so exact matches always win.
 */
object Synonyms {
    val map: Map<String, List<String>> = mapOf(
        "veggie" to listOf("vegetarian"),
        "veg" to listOf("vegetarian"),
        "vegetarian" to listOf("vegetarian"),
        "dessert" to listOf("cake", "cookie", "cookies", "brownie", "pie", "tart", "pudding", "cheesecake", "sweet"),
        "sweets" to listOf("sweet", "cake", "cookie", "cookies", "dessert"),
        "salami" to listOf("pepperoni", "salami", "sausage", "chorizo"),
        "pepperoni" to listOf("pepperoni", "salami"),
        "soda" to listOf("drink", "drinks", "cocktail", "smoothie", "milkshake"),
        "bbq" to listOf("barbecue", "bbq", "grill", "grilled"),
        "choc" to listOf("chocolate", "cocoa"),
        "chocolatey" to listOf("chocolate", "cocoa"),
        "spicy" to listOf("spicy", "chili", "chilli", "jalapeno", "jalapenos", "hot"),
        "hot" to listOf("spicy", "chili", "chilli", "jalapeno"),
        "alcoholic" to listOf("alcoholic", "cocktail", "wine", "beer", "rum", "gin", "vodka", "whiskey", "tequila"),
        "boozy" to listOf("alcoholic", "cocktail", "rum", "gin", "vodka", "whiskey", "tequila"),
        "mocktail" to listOf("non", "virgin", "smoothie", "milkshake"),
        "breakfast" to listOf("bread", "bagel", "croissant", "brioche", "pancake", "egg"),
        "cheesy" to listOf("cheese", "mozzarella", "parmesan", "cheddar", "feta"),
        "cheese" to listOf("cheese", "mozzarella", "parmesan", "cheddar", "feta"),
        "meat" to listOf("chicken", "beef", "pork", "lamb", "sausage", "pepperoni", "salami", "ham", "bacon"),
        "seafood" to listOf("fish", "tuna", "salmon", "shrimp", "prawn", "anchovy", "anchovies", "seafood"),
        "fish" to listOf("fish", "tuna", "salmon", "anchovy", "anchovies", "shrimp", "prawn", "seafood"),
        "quick" to listOf("quick", "easy", "fast"),
        "easy" to listOf("easy", "quick", "simple"),
    )
}
