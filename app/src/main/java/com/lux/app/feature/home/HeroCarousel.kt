package com.lux.app.feature.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.util.lerp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.lux.app.R
import com.lux.app.core.designsystem.component.OutlinedText
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxShapes
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.domain.model.Recipe
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private const val HERO_AUTO_ADVANCE_MS = 5_000L

@Composable
fun HeroCarousel(
    recipes: List<Recipe>,
    onRecipeClick: (String) -> Unit,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    if (recipes.isEmpty()) return
    val count = recipes.size
    val initialPage = remember(count) {
        val middle = Int.MAX_VALUE / 2
        middle - (middle % count)
    }
    val pagerState = rememberPagerState(initialPage = initialPage) { Int.MAX_VALUE }
    val scope = rememberCoroutineScope()
    var userTouching by remember { mutableStateOf(false) }
    val fontScale = LocalDensity.current.fontScale
    val extraHeight = LuxDimens.heroFontScaleExtra * ((fontScale - 1f).coerceIn(0f, 1f))

    // Restart the 5-second countdown after every page change, chevron tap or touch.
    LaunchedEffect(pagerState.settledPage, count, userTouching, animationsEnabled) {
        if (!animationsEnabled || userTouching || count <= 1) return@LaunchedEffect
        while (true) {
            delay(HERO_AUTO_ADVANCE_MS)
            if (!pagerState.isScrollInProgress) {
                pagerState.animateScrollToPage(pagerState.currentPage + 1)
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    userTouching = true
                    try {
                        var pressed: Boolean
                        do {
                            val event = awaitPointerEvent()
                            pressed = event.changes.any { it.pressed }
                        } while (pressed)
                    } finally {
                        userTouching = false
                    }
                }
            },
    ) {
        val heroHeight = maxWidth / LuxDimens.heroAspectRatio + extraHeight

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(heroHeight),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 1,
            ) { page ->
                val recipe = recipes[page % count]
                val pageOffset = (
                    (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                    ).absoluteValue.coerceIn(0f, 1f)

                HeroPage(
                    recipe = recipe,
                    onClick = { onRecipeClick(recipe.id) },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val scale = lerp(0.95f, 1f, 1f - pageOffset)
                            scaleX = scale
                            scaleY = scale
                            alpha = lerp(0.65f, 1f, 1f - pageOffset)
                        },
                )
            }

            HeroChevron(
                icon = Icons.Rounded.ChevronLeft,
                contentDescription = stringResource(R.string.cd_hero_previous),
                onClick = {
                    scope.launch {
                        pagerState.animateScrollToPage(pagerState.currentPage - 1)
                    }
                },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = LuxDimens.chevronEdge),
            )

            HeroChevron(
                icon = Icons.Rounded.ChevronRight,
                contentDescription = stringResource(R.string.cd_hero_next),
                onClick = {
                    scope.launch {
                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                    }
                },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = LuxDimens.chevronEdge),
            )

            HeroDots(
                count = count,
                activeIndex = pagerState.currentPage % count,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = LuxDimens.heroDotsBottom),
            )
        }
    }
}

@Composable
private fun HeroPage(
    recipe: Recipe,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val context = LocalContext.current
    val imageRef = recipe.heroImageRef ?: recipe.imageRef
    val request = remember(imageRef) {
        ImageRequest.Builder(context)
            .data(imageRef)
            .crossfade(true)
            .build()
    }
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .clip(LuxShapes.hero)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        AsyncImage(
            model = request,
            contentDescription = stringResource(R.string.cd_recipe_photo, recipe.name),
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.50f to Color.Transparent,
                        0.78f to colors.scrim.copy(alpha = 0.55f),
                        1f to colors.scrim.copy(alpha = 0.92f),
                    ),
                ),
        )
        OutlinedText(
            text = recipe.name,
            style = MaterialTheme.typography.displayLarge.copy(textAlign = TextAlign.Center),
            fillColor = colors.overlayPrimary,
            outlineColor = colors.overlayOutline,
            outlineWidth = LuxDimens.heroOutlineWidth,
            maxLines = 2,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(
                    start = LuxDimens.heroPadding,
                    end = LuxDimens.heroPadding,
                    bottom = LuxDimens.heroTitleBottom,
                ),
        )
    }
}

@Composable
private fun HeroChevron(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.78f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "chevronScale",
    )

    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(LuxDimens.chevronTouch)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        interactionSource = interactionSource,
        colors = IconButtonDefaults.iconButtonColors(contentColor = colors.overlayPrimary),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(LuxDimens.chevronIcon),
        )
    }
}

@Composable
private fun HeroDots(
    count: Int,
    activeIndex: Int,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(LuxDimens.dotGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { index ->
            val selected = index == activeIndex
            val width: Dp by animateDpAsState(
                targetValue = if (selected) LuxDimens.dotActiveWidth else LuxDimens.dotSize,
                animationSpec = tween(durationMillis = 220),
                label = "heroDotWidth",
            )
            val color by animateColorAsState(
                targetValue = if (selected) {
                    colors.overlaySecondary
                } else {
                    colors.overlaySecondary.copy(alpha = 0.55f)
                },
                animationSpec = tween(durationMillis = 220),
                label = "heroDotColor",
            )
            Box(
                modifier = Modifier
                    .height(LuxDimens.dotHeight)
                    .width(width)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}
