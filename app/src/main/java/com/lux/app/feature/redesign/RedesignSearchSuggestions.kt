package com.lux.app.feature.redesign

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lux.app.R
import com.lux.app.core.designsystem.theme.RedesignDimens
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.core.designsystem.theme.RedesignType
import com.lux.app.feature.components.highlightMatch

/**
 * Dropdown of live suggestions shown under the search bar while the user types.
 * Tapping a row fills the search bar with that suggestion.
 */
@Composable
fun RedesignSearchSuggestions(
    suggestions: List<String>,
    query: String,
    onSuggestionClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(RedesignDimens.suggestionPanelRadius))
            .background(colors.popupPanel)
            .padding(vertical = 4.dp),
    ) {
        suggestions.forEach { suggestion ->
            val interactionSource = remember(suggestion) { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = RedesignDimens.suggestionRowHeight)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        role = Role.Button,
                        onClick = { onSuggestionClick(suggestion) },
                    )
                    .padding(horizontal = RedesignDimens.suggestionRowHorizontal),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = colors.gray,
                    modifier = Modifier.size(RedesignDimens.suggestionIcon),
                )
                Spacer(modifier = Modifier.width(RedesignDimens.suggestionIconGap))
                Text(
                    text = rememberSuggestionText(suggestion, query),
                    style = RedesignType.searchText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun rememberSuggestionText(suggestion: String, query: String): AnnotatedString {
    val colors = RedesignTheme.colors
    return remember(suggestion, query, colors.title, colors.gray) {
        highlightMatch(
            text = suggestion,
            query = query,
            highlight = colors.title,
            normal = colors.gray,
        )
    }
}

/** "Did you mean <correction>?" line with the correction as a button. */
@Composable
fun RedesignDidYouMean(
    correction: String,
    onApply: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.search_did_you_mean),
            style = RedesignType.subtitle,
            color = colors.emptyBody,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = correction,
            style = RedesignType.subtitle.copy(
                fontWeight = FontWeight.ExtraBold,
                textDecoration = TextDecoration.Underline,
            ),
            color = colors.emptyTitle,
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

/** 52×52 dark mic button that sits beside the filter button on the Home search row. */
@Composable
fun RedesignVoiceButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    val description = stringResource(R.string.redesign_voice_cd)
    Box(
        modifier = modifier
            .size(RedesignDimens.filterSize)
            .clip(RoundedCornerShape(RedesignDimens.filterRadius))
            .background(colors.filterButton)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Mic,
            contentDescription = null,
            tint = colors.filterButtonIcon,
            modifier = Modifier.size(RedesignDimens.voiceIcon),
        )
    }
}
