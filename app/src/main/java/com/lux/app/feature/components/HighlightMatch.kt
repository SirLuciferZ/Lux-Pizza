package com.lux.app.feature.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.lux.app.domain.search.SearchText

/**
 * Builds [text] with the words that match [query] (exact or prefix, ignoring case and accents)
 * in [highlight]. When a query word is not spelled like any word of [text], as with a spelling
 * correction or a fuzzy match, the whole text is highlighted.
 */
fun highlightMatch(text: String, query: String, highlight: Color, normal: Color): AnnotatedString {
    val queryTokens = SearchText.tokens(query)
    val highlightStyle = SpanStyle(color = highlight, fontWeight = FontWeight.SemiBold)
    val normalStyle = SpanStyle(color = normal)
    if (queryTokens.isEmpty()) return AnnotatedString(text, normalStyle)
    val words = SearchText.wordRanges(text).map { range ->
        range to SearchText.normalize(text.substring(range.first, range.last + 1))
    }
    fun matches(word: String, token: String): Boolean =
        word.startsWith(token) || (word.length >= 2 && token.startsWith(word))
    if (queryTokens.any { token -> words.none { (_, word) -> matches(word, token) } }) {
        return buildAnnotatedString {
            withStyle(highlightStyle) { append(text) }
        }
    }
    val ranges = words.filter { (_, word) -> queryTokens.any { token -> matches(word, token) } }.map { it.first }
    return buildAnnotatedString {
        var cursor = 0
        for (range in ranges) {
            if (range.first > cursor) {
                withStyle(normalStyle) { append(text.substring(cursor, range.first)) }
            }
            withStyle(highlightStyle) { append(text.substring(range.first, range.last + 1)) }
            cursor = range.last + 1
        }
        if (cursor < text.length) {
            withStyle(normalStyle) { append(text.substring(cursor)) }
        }
    }
}
