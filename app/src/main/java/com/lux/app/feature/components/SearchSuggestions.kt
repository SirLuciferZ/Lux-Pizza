package com.lux.app.feature.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.lux.app.R
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.domain.search.SearchText

/**
 * Dropdown of live suggestions shown under a search bar while the user types (old theme
 * screens such as the category page). Tapping a row fills the search bar with that suggestion.
 */
@Composable
fun SearchSuggestionList(
    suggestions: List<String>,
    query: String,
    onSuggestionClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(colors.cardSurface)
            .padding(vertical = 4.dp),
    ) {
        suggestions.forEach { suggestion ->
            val interactionSource = remember(suggestion) { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 38.dp)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        role = Role.Button,
                        onClick = { onSuggestionClick(suggestion) },
                    )
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = colors.cardMuted,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = rememberHighlightedSuggestion(suggestion, query),
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** "Did you mean <correction>?" line with the correction as a button (old theme screens). */
@Composable
fun DidYouMean(
    correction: String,
    onApply: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.search_did_you_mean),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.placeholderBody,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = correction,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
                textDecoration = TextDecoration.Underline,
            ),
            color = colors.placeholderTitle,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f, fill = false)
                .clip(RoundedCornerShape(6.dp))
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    role = Role.Button,
                    onClick = { onApply(correction) },
                )
                .padding(horizontal = 2.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun rememberHighlightedSuggestion(suggestion: String, query: String): AnnotatedString {
    val colors = LuxTheme.colors
    return remember(suggestion, query, colors.cardContent, colors.cardMuted) {
        highlightMatch(
            text = suggestion,
            query = query,
            highlight = colors.cardContent,
            normal = colors.cardMuted,
        )
    }
}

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
