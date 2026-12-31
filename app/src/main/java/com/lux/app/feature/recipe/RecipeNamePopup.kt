package com.lux.app.feature.recipe

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lux.app.R
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.core.designsystem.theme.RedesignType
import com.lux.app.core.locale.LuxLanguage
import com.lux.app.core.locale.LocalLuxLanguage
import com.lux.app.domain.model.RecipeNameInfo
import com.lux.app.domain.model.RecipeNameLanguage
import com.lux.app.feature.redesign.RedesignCloseButton
import com.lux.app.feature.redesign.RedesignSheet

/**
 * Recipe name popup, opened by tapping the recipe page hero title: the full name, the recipe's
 * own description, the Origin card (flag + country) and the collapsible Translation card with the
 * Italian, Persian, Arabic, Spanish and French names. User recipes pass a null [info] and show
 * only the name and description.
 */
@Composable
fun RecipeNamePopup(
    title: String,
    description: String?,
    info: RecipeNameInfo?,
    onDismiss: () -> Unit,
) {
    val colors = RedesignTheme.colors
    val language = LocalLuxLanguage.current
    var translationsExpanded by remember { mutableStateOf(false) }
    val descriptionColor = if (colors.isLight) colors.title.copy(alpha = 0.80f) else colors.bodyText
    RedesignSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp, bottom = 140.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    text = title,
                    style = RedesignType.recipeNameTitle,
                    color = colors.title,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                )
                RedesignCloseButton(
                    onClick = onDismiss,
                    size = 44.dp,
                    iconSize = 20.dp,
                )
            }
            if (!description.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = description,
                    style = RedesignType.recipeNameDescription,
                    color = descriptionColor,
                )
            }
            if (info != null) {
                Spacer(modifier = Modifier.height(22.dp))
                RecipeNameOriginCard(info = info, persian = language == LuxLanguage.PERSIAN)
                Spacer(modifier = Modifier.height(8.dp))
                RecipeNameTranslationCard(
                    info = info,
                    expanded = translationsExpanded,
                    onToggle = { translationsExpanded = !translationsExpanded },
                )
            }
        }
    }
}

private val FLAG_BADGE_WIDTH = 44.dp
private val FLAG_BADGE_HEIGHT = 30.dp
private val FLAG_GLYPH_SIZE = 40.sp

/**
 * Scale that fits a measured flag glyph inside its badge box without cropping it,
 * never enlarging a glyph that is already smaller than the box.
 */
internal fun flagFitScale(glyphWidth: Int, glyphHeight: Int, boxWidth: Float, boxHeight: Float): Float {
    if (glyphWidth <= 0 || glyphHeight <= 0 || boxWidth <= 0f || boxHeight <= 0f) return 1f
    val fit = minOf(boxWidth / glyphWidth, boxHeight / glyphHeight)
    return fit.coerceAtMost(1f)
}

/** The country flag in the Origin card: a 44×30 badge holding the whole flag glyph, scaled to fit. */
@Composable
private fun FlagBadge(flag: String) {
    val density = LocalDensity.current
    val boxWidth = with(density) { FLAG_BADGE_WIDTH.toPx() }
    val boxHeight = with(density) { FLAG_BADGE_HEIGHT.toPx() }
    var glyph by remember { mutableStateOf(IntSize.Zero) }
    val scale = flagFitScale(glyph.width, glyph.height, boxWidth, boxHeight)
    Box(
        modifier = Modifier
            .size(width = FLAG_BADGE_WIDTH, height = FLAG_BADGE_HEIGHT)
            .clip(RoundedCornerShape(5.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = flag,
            fontSize = FLAG_GLYPH_SIZE,
            lineHeight = FLAG_GLYPH_SIZE,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .wrapContentSize(Alignment.Center, unbounded = true)
                .onSizeChanged { glyph = it }
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
        )
    }
}

@Composable
private fun RecipeNameOriginCard(
    info: RecipeNameInfo,
    persian: Boolean,
) {
    val colors = RedesignTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(colors.card)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (info.flag.isNotBlank()) {
            FlagBadge(flag = info.flag)
            Spacer(modifier = Modifier.width(16.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.recipe_name_origin),
                style = RedesignType.meta,
                color = colors.gray,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (persian) info.countryPersian else info.country,
                style = RedesignType.popupTitle,
                color = colors.title,
            )
        }
    }
}

@Composable
private fun RecipeNameTranslationCard(
    info: RecipeNameInfo,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val colors = RedesignTheme.colors
    val stateText = stringResource(
        if (expanded) R.string.recipe_name_translation_expanded_cd else R.string.recipe_name_translation_collapsed_cd,
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(colors.card),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = onToggle,
                )
                .semantics { stateDescription = stateText }
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.recipe_name_translation),
                style = RedesignType.button,
                color = colors.title,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = colors.bodyText,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { rotationZ = if (expanded) 180f else 0f },
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(animationSpec = tween(220)) + fadeIn(animationSpec = tween(220)),
            exit = shrinkVertically(animationSpec = tween(220)) + fadeOut(animationSpec = tween(220)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                info.names.forEach { item ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colors.dividerLine),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(languageLabelRes(item.language)),
                            style = RedesignType.groupLabel,
                            color = colors.gray,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = item.name,
                            style = RedesignType.filterChip,
                            color = colors.title,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@StringRes
private fun languageLabelRes(language: RecipeNameLanguage): Int = when (language) {
    RecipeNameLanguage.ITALIAN -> R.string.recipe_name_language_it
    RecipeNameLanguage.PERSIAN -> R.string.recipe_name_language_fa
    RecipeNameLanguage.ARABIC -> R.string.recipe_name_language_ar
    RecipeNameLanguage.SPANISH -> R.string.recipe_name_language_es
    RecipeNameLanguage.FRENCH -> R.string.recipe_name_language_fr
}
