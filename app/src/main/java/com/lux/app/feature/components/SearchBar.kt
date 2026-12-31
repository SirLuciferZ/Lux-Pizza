package com.lux.app.feature.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import com.lux.app.R
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.luxInputFontFamily
import com.lux.app.core.designsystem.theme.LuxShapes
import com.lux.app.core.designsystem.theme.LuxTheme

/**
 * Rounded search pill: magnifier, text field, animated clear button, then an optional
 * [trailingContent] slot. Pass a filter button later through that slot; it animates in and out.
 */
@Composable
fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    onClear: (() -> Unit)? = null,
    placeholder: String = stringResource(R.string.search_placeholder),
    trailingContent: (@Composable () -> Unit)? = null,
    onSubmit: (() -> Unit)? = null,
) {
    val colors = LuxTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val focusProgress by animateFloatAsState(
        targetValue = if (focused) 1f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "searchFocusProgress",
    )
    val outlineColor by animateColorAsState(
        targetValue = if (focused) colors.searchFocusOutline else Color.Transparent,
        animationSpec = tween(durationMillis = 200),
        label = "searchOutline",
    )
    val keyboardController = LocalSoftwareKeyboardController.current
    val clearLabel = stringResource(R.string.cd_clear_search)
    val clearAction: () -> Unit = {
        if (onClear != null) onClear() else onQueryChange("")
    }

    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .graphicsLayer {
                val scale = 1f + LuxDimens.searchFocusScale * focusProgress
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = LuxDimens.searchHeight)
            .clip(LuxShapes.pill)
            .background(colors.searchSurface)
            .border(
                width = LuxDimens.searchBorderWidth,
                color = outlineColor,
                shape = LuxShapes.pill,
            ),
        singleLine = true,
        textStyle = MaterialTheme.typography.titleMedium.copy(
            color = colors.searchContent,
            fontFamily = luxInputFontFamily(query),
        ),
        cursorBrush = SolidColor(colors.searchContent),
        interactionSource = interactionSource,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(
            onSearch = {
                onSubmit?.invoke()
                keyboardController?.hide()
            },
        ),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = LuxDimens.searchHeight)
                    .padding(
                        start = LuxDimens.searchStartPadding,
                        end = LuxDimens.searchEndPadding,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = colors.searchContent,
                    modifier = Modifier.size(LuxDimens.searchIcon),
                )
                Spacer(modifier = Modifier.width(LuxDimens.searchIconTextGap))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = placeholder.uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.searchPlaceholder,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    innerTextField()
                }
                AnimatedVisibility(
                    visible = query.isNotEmpty(),
                    enter = fadeIn(animationSpec = tween(160)) +
                        scaleIn(
                            initialScale = 0.6f,
                            animationSpec = spring(
                                dampingRatio = 0.7f,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                        ),
                    exit = fadeOut(animationSpec = tween(110)) +
                        scaleOut(targetScale = 0.6f, animationSpec = tween(110)),
                ) {
                    ClearButton(
                        contentDescription = clearLabel,
                        onClick = clearAction,
                    )
                }
                // Reserved slot for the filter button that comes later.
                AnimatedVisibility(
                    visible = trailingContent != null,
                    enter = fadeIn(animationSpec = tween(200)) +
                        scaleIn(
                            initialScale = 0.8f,
                            animationSpec = spring(
                                dampingRatio = 0.7f,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                        ),
                    exit = fadeOut(animationSpec = tween(120)) +
                        scaleOut(targetScale = 0.8f, animationSpec = tween(120)),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(modifier = Modifier.width(LuxDimens.searchTrailingGap))
                        trailingContent?.invoke()
                    }
                }
            }
        },
    )
}

@Composable
private fun ClearButton(
    contentDescription: String,
    onClick: () -> Unit,
) {
    val colors = LuxTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(LuxDimens.searchClearTouch)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = null,
            tint = colors.searchContent,
            modifier = Modifier.size(LuxDimens.searchClearIcon),
        )
    }
}
