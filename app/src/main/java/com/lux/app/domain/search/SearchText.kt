package com.lux.app.domain.search

import java.text.Normalizer
import java.util.Locale

/** Text normalization shared by every search surface. */
object SearchText {
    private val COMBINING_MARKS = Regex("\\p{M}+")
    private val NON_WORD = Regex("[^\\p{L}\\p{Nd}]+")
    private val WORD = Regex("[\\p{L}\\p{Nd}]+")

    private const val PERSIAN_DIGITS = "۰۱۲۳۴۵۶۷۸۹"
    private const val ARABIC_DIGITS = "٠١٢٣٤٥٦٧٨٩"
    private const val TATWEEL = '\u0640'

    /** Arabic letter shapes that Persian readers type interchangeably, folded to the Persian form. */
    private val LETTER_FOLD: Map<Char, Char> = mapOf(
        'ي' to 'ی',
        'ى' to 'ی',
        'ك' to 'ک',
        'ة' to 'ه',
        'ۀ' to 'ه',
        'ٱ' to 'ا',
    )

    private fun fold(char: Char): Char? = when (char) {
        TATWEEL -> null
        in '۰'..'۹' -> '0' + (char - '۰')
        in '٠'..'٩' -> '0' + (char - '٠')
        else -> LETTER_FOLD[char] ?: char
    }

    /**
     * Lowercase, accent-free words separated by single spaces.
     * "Crème Brûlée!" becomes "creme brulee".
     * Persian text is folded to one spelling: Arabic ي/ك become ی/ک, آ/أ/إ lose their hamza
     * (normalization strips the combining mark), Persian and Arabic digits become ASCII digits,
     * and ZWNJ splits words like «دسته‌بندی» into «دسته بندی».
     */
    fun normalize(text: String): String {
        val decomposed = Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace(COMBINING_MARKS, "")
        val folded = StringBuilder(decomposed.length)
        for (char in decomposed) {
            val next = fold(char)
            if (next != null) folded.append(next)
        }
        return folded.toString()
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
