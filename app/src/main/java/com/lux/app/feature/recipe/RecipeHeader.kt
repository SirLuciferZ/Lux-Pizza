package com.lux.app.feature.recipe

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.lux.app.R
import com.lux.app.core.designsystem.component.LiquidGlassSurface
import com.lux.app.core.designsystem.component.isBackdropBlurSupported
import com.lux.app.feature.bookmarks.SaveToggleButton
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxTheme
import java.util.Locale

/**
 * Photo header for the recipe and made-ingredient pages.
 *
 * The photo fills the full width edge to edge, behind the status bar and camera, and is about
 * 340 dp high with 30 dp rounded bottom corners. On top of the photo sit two liquid glass
 * buttons: the back + LUX pill on the left and the round save button on the right. The title
 * sits at the bottom of the photo over a fade to black with a blurred copy of the photo.
 */
@Composable
fun RecipeHeader(
    title: String,
    imageModel: Any?,
    photoDescription: String,
    isSaved: Boolean,
    animationsEnabled: Boolean,
    onBack: () -> Unit,
    onSaveClick: () -> Unit,
    onSaveLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val density = LocalDensity.current
    var headerSize by remember { mutableStateOf(IntSize.Zero) }
    val shape = RoundedCornerShape(
        bottomStart = LuxDimens.recipeHeaderCorner,
        bottomEnd = LuxDimens.recipeHeaderCorner,
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(LuxDimens.recipeHeaderHeight)
            .onGloballyPositioned { headerSize = it.size }
            .clip(shape)
            .background(colors.scrim),
    ) {
        if (imageModel != null) {
            AsyncImage(
                model = imageModel,
                contentDescription = photoDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        }

        // Bottom fade to black with a blurred copy of the photo behind the title.
        val fadeHeight = LuxDimens.recipeHeaderFadeHeight
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(fadeHeight)
                .clipToBounds(),
        ) {
            if (isBackdropBlurSupported && imageModel != null && headerSize != IntSize.Zero) {
                val headerWidth = with(density) { headerSize.width.toDp() }
                val headerHeight = with(density) { headerSize.height.toDp() }
                AsyncImage(
                    model = imageModel,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .requiredSize(headerWidth, headerHeight)
                        .offset(y = -(headerHeight - fadeHeight))
                        .blur(24.dp, BlurredEdgeTreatment.Unbounded),
                )
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.42f to colors.scrim.copy(alpha = 0.55f),
                            1f to colors.scrim.copy(alpha = 0.97f),
                        ),
                    ),
            )
        }

        Text(
            text = title.uppercase(Locale.getDefault()),
            style = MaterialTheme.typography.displayLarge.copy(fontSize = 34.sp, lineHeight = 36.sp),
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = LuxDimens.recipeHeaderTitleInset)
                .padding(bottom = LuxDimens.recipeHeaderTitleBottom),
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars.only(WindowInsetsSides.Top))
                .padding(
                    horizontal = LuxDimens.recipeGlassHorizontal,
                    vertical = LuxDimens.recipeGlassTop,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Back arrow + LUX in one glass pill.
            val backLabel = stringResource(R.string.cd_back)
            LiquidGlassSurface(
                shape = CircleShape,
                headerSize = headerSize,
                backdropImageModel = imageModel,
                modifier = Modifier
                    .height(LuxDimens.recipeGlassHeight)
                    .widthIn(min = 108.dp),
            ) {
                val backInteraction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .wrapContentWidth()
                        .clickable(
                            interactionSource = backInteraction,
                            indication = LocalIndication.current,
                            role = Role.Button,
                            onClickLabel = backLabel,
                            onClick = onBack,
                        )
                        .padding(start = 8.dp, end = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = backLabel,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp),
                    )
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
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Round glass save button.
            LiquidGlassSurface(
                shape = CircleShape,
                headerSize = headerSize,
                backdropImageModel = imageModel,
                modifier = Modifier.size(LuxDimens.doughIconButton),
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

