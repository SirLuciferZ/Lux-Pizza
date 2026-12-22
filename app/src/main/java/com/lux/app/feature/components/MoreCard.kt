package com.lux.app.feature.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.lux.app.R
import com.lux.app.core.designsystem.component.pressScale
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxShapes
import com.lux.app.core.designsystem.theme.LuxTheme
import java.util.Locale

/**
 * Last card in every recipe row. Same build as RecipeCard: photo, dark overlay,
 * then a chevron and "MORE RECIPES" drawn in Compose so the chevron can move on press.
 */
@Composable
fun MoreCard(
    sectionTitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    animationsEnabled: Boolean = rememberAnimationsEnabled(),
) {
    val colors = LuxTheme.colors
    val context = LocalContext.current
    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val active = pressed && animationsEnabled
    val chevronShift by animateDpAsState(
        targetValue = if (active) LuxDimens.moreChevronNudge else 0.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "moreChevronShift",
    )
    val chevronScale by animateFloatAsState(
        targetValue = if (active) LuxDimens.moreChevronScale else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "moreChevronScale",
    )
    val request = remember {
        ImageRequest.Builder(context)
            .data("file:///android_asset/images/more_card.png")
            .crossfade(true)
            .build()
    }
    val label = stringResource(R.string.section_more_recipes).uppercase(Locale.getDefault())
    val description = stringResource(R.string.cd_more_recipes, sectionTitle)
    val extraHeight = LuxDimens.cardFontScaleExtra * ((density.fontScale - 1f).coerceIn(0f, 1f))

    BoxWithConstraints(modifier = modifier.width(LuxDimens.cardRowWidth)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = maxWidth / LuxDimens.cardRowAspectRatio + extraHeight)
                .pressScale(interactionSource = interactionSource, pressedScale = LuxDimens.morePressScale)
                .clip(LuxShapes.card)
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    role = Role.Button,
                    onClick = onClick,
                )
                .semantics { contentDescription = description },
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(colors.cardImagePlaceholder),
            )
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to colors.scrim.copy(alpha = 0.58f),
                            0.55f to colors.scrim.copy(alpha = 0.74f),
                            1f to colors.scrim.copy(alpha = 0.94f),
                        ),
                    ),
            )
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(LuxDimens.cardPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = colors.overlayPrimary,
                    modifier = Modifier
                        .size(LuxDimens.moreIcon)
                        .graphicsLayer {
                            translationX = with(density) { chevronShift.toPx() }
                            scaleX = chevronScale
                            scaleY = chevronScale
                        },
                )
                Spacer(modifier = Modifier.height(LuxDimens.moreGap))
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.overlayPrimary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
