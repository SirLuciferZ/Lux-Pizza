package com.lux.app.core.designsystem.component

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.core.view.WindowCompat
import coil3.compose.AsyncImage
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxTheme
import kotlin.math.roundToInt

/** Real backdrop blur needs Android 12 (API 31) or newer. */
val isBackdropBlurSupported: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** Translucent dark fill drawn over the blurred photo copy. */
private val GlassBlurFill = Color(0x66242323)

/** Darker translucent fill used on phones below Android 12. */
private val GlassFallbackFill = Color(0xBD242323)

/**
 * Liquid glass surface, used only by the two header buttons of the recipe and made-ingredient
 * pages. It draws a blurred copy of the header photo behind a translucent fill, with a thin
 * light border, an inner highlight and a soft shadow. Below Android 12 the photo copy is
 * skipped and the darker translucent fill is used instead.
 *
 * [headerSize] is the size of the photo area and [backdropImageModel] is the same photo that
 * sits behind the surface. The surface must be placed directly inside the header container,
 * so its position in that parent matches the photo.
 */
@Composable
fun LiquidGlassSurface(
    shape: Shape,
    headerSize: IntSize,
    backdropImageModel: Any?,
    modifier: Modifier = Modifier,
    backdropShiftPx: Int = 0,
    content: @Composable BoxScope.() -> Unit,
) {
    var offset by remember { mutableStateOf(IntOffset.Zero) }
    val density = LocalDensity.current
    val blur = isBackdropBlurSupported && backdropImageModel != null && headerSize != IntSize.Zero

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                val position = coords.positionInParent()
                offset = IntOffset(position.x.roundToInt(), position.y.roundToInt())
            }
            .shadow(
                elevation = LuxDimens.recipeGlassShadow,
                shape = shape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.55f),
                spotColor = Color.Black.copy(alpha = 0.55f),
            )
            .clip(shape),
    ) {
        if (blur) {
            Box(modifier = Modifier.matchParentSize().clipToBounds()) {
                AsyncImage(
                    model = backdropImageModel,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .requiredSize(
                            with(density) { headerSize.width.toDp() },
                            with(density) { headerSize.height.toDp() },
                        )
                        .offset { IntOffset(-offset.x, -offset.y - backdropShiftPx) }
                        .blur(LuxDimens.recipeGlassBlur, BlurredEdgeTreatment.Unbounded),
                )
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(GlassBlurFill),
            )
        } else {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(GlassFallbackFill),
            )
        }
        // Inner highlight: light falls in from the top edge.
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.White.copy(alpha = 0.24f),
                        0.48f to Color.Transparent,
                    ),
                ),
        )
        // Thin light border.
        Box(
            modifier = Modifier
                .matchParentSize()
                .border(
                    width = LuxDimens.recipeGlassBorder,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.62f),
                            Color.White.copy(alpha = 0.16f),
                        ),
                    ),
                    shape = shape,
                ),
        )
        content()
    }
}

/** Keeps the status bar icons light while a photo header sits behind them. Restores the old value on exit. */
@Composable
fun WhiteStatusBarIcons() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previous = controller?.isAppearanceLightStatusBars ?: false
        controller?.isAppearanceLightStatusBars = false
        onDispose { controller?.isAppearanceLightStatusBars = previous }
    }
}

/**
 * Status bar icons for pages with a photo header: light while the photo sits behind the status
 * bar, otherwise the app's normal icon color, so they stay readable over the page background.
 * Restores the normal value when the page closes.
 */
@Composable
fun HeaderStatusBarIcons(overPhoto: Boolean) {
    val view = LocalView.current
    val controller = remember(view) {
        val window = (view.context as? Activity)?.window
        window?.let { WindowCompat.getInsetsController(it, view) }
    }
    // Same rule as the app theme: the status bar sits on the page background.
    val normalLightIcons by rememberUpdatedState(LuxTheme.colors.background.luminance() > 0.5f)
    SideEffect {
        controller?.isAppearanceLightStatusBars = if (overPhoto) false else normalLightIcons
    }
    DisposableEffect(controller) {
        onDispose { controller?.isAppearanceLightStatusBars = normalLightIcons }
    }
}
