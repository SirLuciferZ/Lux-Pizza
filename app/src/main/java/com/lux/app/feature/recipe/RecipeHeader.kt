package com.lux.app.feature.recipe

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Edit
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.lux.app.R
import com.lux.app.core.designsystem.component.LiquidGlassSurface
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxPaper
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.domain.model.RecipeKind
import com.lux.app.feature.bookmarks.SaveToggleButton
import com.lux.app.feature.components.RecipePlaceholderPhoto
import com.lux.app.feature.components.isPlaceholderImageRef
import java.util.Locale

/**
 * Photo header for the recipe and made-ingredient pages.
 *
 * The photo fills the full width edge to edge, behind the status bar and camera, and is about
 * 340 dp high with 30 dp rounded bottom corners. The photo stays sharp. Only the bottom
 * 180 dp fades smoothly to black behind the title. The back / LUX pill and the save button
 * are drawn separately by [RecipeHeaderControls], pinned to the top of the page.
 */
@Composable
fun RecipeHeader(
    title: String,
    imageModel: Any?,
    photoDescription: String,
    modifier: Modifier = Modifier,
    onHeaderSize: (IntSize) -> Unit = {},
    tagText: String? = null,
    titleSize: TextUnit = 34.sp,
    titleLineHeight: TextUnit = 36.sp,
    titleHorizontalInset: Dp = LuxDimens.recipeHeaderTitleInset,
    titleBottomInset: Dp = LuxDimens.recipeHeaderTitleBottom,
    placeholderKind: RecipeKind? = null,
    placeholderLabel: String? = null,
) {
    val colors = LuxTheme.colors
    val shape = RoundedCornerShape(
        bottomStart = LuxDimens.recipeHeaderCorner,
        bottomEnd = LuxDimens.recipeHeaderCorner,
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(LuxDimens.recipeHeaderHeight)
            .onGloballyPositioned { onHeaderSize(it.size) }
            .clip(shape)
            .background(colors.scrim),
    ) {
        if (imageModel != null) {
            if (isPlaceholderImageRef(imageModel)) {
                RecipePlaceholderPhoto(
                    kind = placeholderKind ?: RecipeKind.PIZZA,
                    seed = imageModel as String,
                    label = placeholderLabel,
                    modifier = Modifier.matchParentSize(),
                )
            } else {
                AsyncImage(
                    model = imageModel,
                    contentDescription = photoDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            }
        }

        // Smooth bottom fade to black behind the title. The photo itself stays sharp.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(LuxDimens.recipeHeaderFadeHeight)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.35f to colors.scrim.copy(alpha = 0.25f),
                        0.65f to colors.scrim.copy(alpha = 0.68f),
                        1f to colors.scrim.copy(alpha = 0.98f),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = titleHorizontalInset)
                .padding(bottom = titleBottomInset),
        ) {
            if (!tagText.isNullOrBlank()) {
                val tagShape = RoundedCornerShape(12.dp)
                Box(
                    modifier = Modifier
                        .clip(tagShape)
                        .background(colors.accent, tagShape)
                        .border(1.dp, LuxPaper, tagShape)
                        .padding(horizontal = 12.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = tagText.uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 17.sp,
                            lineHeight = 20.sp,
                            letterSpacing = 0.5.sp,
                        ),
                        color = colors.onAccent,
                        maxLines = 1,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            Text(
                text = title.uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = titleSize,
                    lineHeight = titleLineHeight,
                ),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Pinned controls over the photo header: the back + LUX glass pill on the left and the round
 * save glass button on the right. They stay in the same screen position while the page
 * scrolls. A solid status bar background fades in as the photo scrolls away, and the LUX
 * pill collapses into the round back button once the photo is no longer behind it.
 */
@Composable
fun RecipeHeaderControls(
    imageModel: Any?,
    headerSize: IntSize,
    statusBarScrimAlpha: Float,
    photoBehindControls: Boolean,
    backdropShiftPx: Int,
    collapsed: Boolean,
    isSaved: Boolean,
    animationsEnabled: Boolean,
    onBack: () -> Unit,
    onSaveClick: () -> Unit,
    onSaveLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    onEditClick: (() -> Unit)? = null,
    controlsHorizontalInset: Dp = LuxDimens.recipeGlassHorizontal,
    controlsTopInset: Dp = LuxDimens.recipeGlassTop,
    controlsTopIsAbsolute: Boolean = false,
    pillHeight: Dp = LuxDimens.recipeGlassHeight,
    saveButtonSize: Dp = LuxDimens.doughIconButton,
) {
    val colors = LuxTheme.colors
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val backdropModel = if (photoBehindControls && !isPlaceholderImageRef(imageModel)) imageModel else null
    val topPadding = if (controlsTopIsAbsolute) {
        (controlsTopInset - statusBarHeight).coerceAtLeast(0.dp)
    } else {
        controlsTopInset
    }
    val pillWidth by animateDpAsState(
        targetValue = if (collapsed) pillHeight else LuxDimens.recipeGlassMinWidth,
        animationSpec = tween(durationMillis = if (animationsEnabled) 240 else 0),
        label = "luxPillWidth",
    )
    val luxAlpha by animateFloatAsState(
        targetValue = if (collapsed) 0f else 1f,
        animationSpec = tween(durationMillis = if (animationsEnabled) 160 else 0),
        label = "luxPillAlpha",
    )

    Box(modifier = modifier.fillMaxWidth()) {
        // Solid status bar background that fades in when the photo scrolls away.
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(statusBarHeight)
                .background(colors.background.copy(alpha = statusBarScrimAlpha.coerceIn(0f, 1f))),
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars.only(WindowInsetsSides.Top))
                .padding(
                    horizontal = controlsHorizontalInset,
                    vertical = topPadding,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Back arrow + LUX in one glass pill. The pill collapses to the round back button.
            val backLabel = stringResource(R.string.cd_back)
            LiquidGlassSurface(
                shape = CircleShape,
                headerSize = headerSize,
                backdropImageModel = backdropModel,
                backdropShiftPx = backdropShiftPx,
                modifier = Modifier
                    .height(pillHeight)
                    .width(pillWidth),
            ) {
                val backInteraction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = backInteraction,
                            indication = LocalIndication.current,
                            role = Role.Button,
                            onClickLabel = backLabel,
                            onClick = onBack,
                        )
                        .padding(start = 8.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = backLabel,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp),
                    )
                    if (luxAlpha > 0.01f) {
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontSize = 24.sp,
                                lineHeight = 26.sp,
                                letterSpacing = 1.sp,
                            ),
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.graphicsLayer { alpha = luxAlpha },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Round glass edit button on user-created recipes.
            if (onEditClick != null) {
                val editLabel = stringResource(R.string.recipe_edit_cd)
                LiquidGlassSurface(
                    shape = CircleShape,
                    headerSize = headerSize,
                    backdropImageModel = backdropModel,
                    backdropShiftPx = backdropShiftPx,
                    modifier = Modifier.size(saveButtonSize),
                ) {
                    val editInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = editInteraction,
                                indication = LocalIndication.current,
                                role = Role.Button,
                                onClickLabel = editLabel,
                                onClick = onEditClick,
                            )
                            .semantics { contentDescription = editLabel },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
            }

            // Round glass save button.
            LiquidGlassSurface(
                shape = CircleShape,
                headerSize = headerSize,
                backdropImageModel = backdropModel,
                backdropShiftPx = backdropShiftPx,
                modifier = Modifier.size(saveButtonSize),
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    SaveToggleButton(
                        isSaved = isSaved,
                        animationsEnabled = animationsEnabled,
                        onClick = onSaveClick,
                        onLongClick = onSaveLongClick,
                        iconSize = 25.dp,
                        tint = Color.White,
                    )
                }
            }
        }
    }
}
