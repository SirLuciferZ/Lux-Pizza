package com.lux.app.domain.search

import java.text.Normalizer
import java.util.Locale

/** Text normalization shared by every search surface. */
object SearchText {
    private val COMBINING_MARKS = Regex("\\p{M}+")
    private val NON_WORD = Regex("[^\\p{L}\\p{Nd}]+")
    private val WORD = Regex("[\\p{L}\\p{Nd}]+")

    /**
     * Lowercase, accent-free words separated by single spaces.
     * "Crème Brûlée!" becomes "creme brulee".
     */
    fun normalize(text: String): String {
        val decomposed = Normalizer.normalize(text, Normalizer.Form.NFD)
        return decomposed
            .replace(COMBINING_MARKS, "")
            .lowercase(Locale.ROOT)
            .replace(NON_WORD, " ")
            .trim()
    }

    /** Normalized words of [text]. */
    fun tokens(text: String): List<String> {
        val normalized = normalize(text)
        return if (normalized.isEmpty()) emptyList() else normalized.split(' ')
    }

    /** Each word of [text] as a pair of its normalized form and how it was written. */
    fun displayTokens(text: String): List<Pair<String, String>> =
        WORD.findAll(text).mapNotNull { match ->
            val display = match.value
            val normalized = normalize(display)
            if (normalized.isEmpty()) null else normalized to display
        }.toList()

    /** Character ranges of the words in [text], in order. */
    fun wordRanges(text: String): List<IntRange> =
        WORD.findAll(text).map { it.range }.toList()

    /** Uppercases the first character and leaves the rest as written. */
    fun capitalizeFirst(text: String): String =
        text.replaceFirstChar { char ->
            if (char.isLowerCase()) char.titlecase(Locale.ROOT) else char.toString()
        }
}
