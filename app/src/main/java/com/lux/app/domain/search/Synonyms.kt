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

    /** Everyday Persian words, tried at a lower weight for Persian queries. The English tag words ("vegetarian", "spicy", "sweet", "drink", ...) are kept so the app's own tags still match. */
    val persian: Map<String, List<String>> = mapOf(
        "تند" to listOf("تند", "فلفل", "هالوپینو", "پولک فلفل قرمز", "فلفل تند", "spicy"),
        "دسر" to listOf("کیک", "شیرینی", "کوکی", "براونی", "چیزکیک", "دسر", "تارت", "پای", "dessert", "bakery", "sweet"),
        "شیرینی" to listOf("کیک", "کوکی", "شیرینی", "براونی", "دسر", "کروسان", "نان", "sweet", "bakery", "dessert"),
        "نوشیدنی" to listOf("نوشیدنی", "کوکتل", "اسموتی", "میلک‌شیک", "شربت", "لیموناد", "دوغ", "ماکتل", "drink", "drinks", "cocktail", "smoothie", "milkshake"),
        "گیاهی" to listOf("سبزیجات", "گیاهی", "سبزی", "وجترین", "vegetarian"),
        "مرغ" to listOf("مرغ", "جوجه", "chicken"),
        "گوشت" to listOf("گوشت", "گاو", "بره", "خوک", "سوسیس", "پپرونی", "سالامی", "ژامبون", "بیکن", "meat"),
        "پنیر" to listOf("پنیر", "موتزارلا", "پارمزان", "چدار", "فتا", "ریکوتا", "cheese"),
        "سریع" to listOf("سریع", "زودپخت", "آسون", "ساده", "quick", "easy"),
        "آسون" to listOf("آسون", "ساده", "راحت", "سریع", "easy", "quick"),
        "شکلات" to listOf("شکلات", "کاکائو", "chocolate", "choc"),
        "الکلی" to listOf("الکلی", "کوکتل", "شراب", "رام", "جین", "ودکا", "ویسکی", "تکیلا", "alcoholic"),
        "بدون الکل" to listOf("بدون الکل", "ماکتل", "اسموتی", "میلک‌شیک", "non"),
        "صبحانه" to listOf("نان", "بیگل", "کروسان", "بریوش", "پنکیک", "تخم‌مرغ", "breakfast"),
        "ماهی" to listOf("ماهی", "تن", "سالمون", "آنچوی", "میگو", "fish", "seafood"),
        "گوجه" to listOf("گوجه", "گوجه‌فرنگی", "سس گوجه", "رب گوجه"),
        "قارچ" to listOf("قارچ"),
        "پیتزا" to listOf("پیتزا", "خمیر پیتزا"),
    )
}
