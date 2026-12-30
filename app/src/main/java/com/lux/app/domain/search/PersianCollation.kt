package com.lux.app.domain.search

/**
 * Alphabetical order for names: the Persian alphabet (ا ب پ ت ... ی) for Persian text, and the
 * ordinary character order for Latin letters and digits, which sort after the Persian letters.
 * Arabic letter shapes and Persian/Arabic digits are folded first by [SearchText.normalize], so
 * «پيتزا» and «پیتزا» sort the same.
 */
object PersianCollation {
    private const val ALPHABET = "اآبپتثجچحخدذرزژسشصضطظعغفقکگلمنوهی"
    private const val SPACE_WEIGHT = 0
    private const val FOREIGN_BASE = 1000

    private val weights: Map<Char, Int> = buildMap {
        put(' ', SPACE_WEIGHT)
        ALPHABET.forEachIndexed { index, char -> put(char, index + 1) }
    }

    private fun weight(char: Char): Int = weights[char] ?: (FOREIGN_BASE + char.code)

    /** Compares two names the way a Persian reader expects them in an A–Z list. */
    fun compare(a: String, b: String): Int {
        val left = SearchText.normalize(a)
        val right = SearchText.normalize(b)
        val limit = minOf(left.length, right.length)
        for (index in 0 until limit) {
            val diff = weight(left[index]) - weight(right[index])
            if (diff != 0) return diff
        }
        return left.length - right.length
    }

    /** Comparator over any values with a name, ordered by [compare]. */
    fun <T> byName(name: (T) -> String): Comparator<T> = Comparator { a, b -> compare(name(a), name(b)) }
}
