package com.lux.app.core.designsystem.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.lux.app.core.locale.LocalLuxLanguage
import com.lux.app.core.locale.LuxLanguage

val LocalLuxColors = staticCompositionLocalOf { DarkLuxColors }

@Composable
fun LuxTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    val target = if (darkTheme) DarkLuxColors else LightLuxColors
    val colorSpec = tween<Color>(durationMillis = 380)
    val language = LocalLuxLanguage.current
    val persian = language == LuxLanguage.PERSIAN
    val fontFamily = if (persian) Vazirmatn else Archivo
    val redesignType = remember(language) { RedesignTypography(fontFamily, persian = persian) }
    val typography = if (persian) LuxTypographyPersian else LuxTypography

    val animated = LuxColors(
        background = animateColorAsState(target.background, colorSpec, label = "background").value,
        topBarContent = animateColorAsState(target.topBarContent, colorSpec, label = "topBarContent").value,
        sectionTitle = animateColorAsState(target.sectionTitle, colorSpec, label = "sectionTitle").value,
        sectionChevron = animateColorAsState(target.sectionChevron, colorSpec, label = "sectionChevron").value,
        loadingIndicator = animateColorAsState(target.loadingIndicator, colorSpec, label = "loadingIndicator").value,
        errorTitle = animateColorAsState(target.errorTitle, colorSpec, label = "errorTitle").value,
        errorBody = animateColorAsState(target.errorBody, colorSpec, label = "errorBody").value,
        placeholderTitle = animateColorAsState(target.placeholderTitle, colorSpec, label = "placeholderTitle").value,
        placeholderBody = animateColorAsState(target.placeholderBody, colorSpec, label = "placeholderBody").value,
        emptyIcon = animateColorAsState(target.emptyIcon, colorSpec, label = "emptyIcon").value,
        navSurface = animateColorAsState(target.navSurface, colorSpec, label = "navSurface").value,
        navContent = animateColorAsState(target.navContent, colorSpec, label = "navContent").value,
        navDivider = animateColorAsState(target.navDivider, colorSpec, label = "navDivider").value,
        navArchOutline = animateColorAsState(target.navArchOutline, colorSpec, label = "navArchOutline").value,
        overlayPrimary = animateColorAsState(target.overlayPrimary, colorSpec, label = "overlayPrimary").value,
        overlaySecondary = animateColorAsState(target.overlaySecondary, colorSpec, label = "overlaySecondary").value,
        overlayOutline = animateColorAsState(target.overlayOutline, colorSpec, label = "overlayOutline").value,
        scrim = animateColorAsState(target.scrim, colorSpec, label = "scrim").value,
        badgeSurface = animateColorAsState(target.badgeSurface, colorSpec, label = "badgeSurface").value,
        badgeContent = animateColorAsState(target.badgeContent, colorSpec, label = "badgeContent").value,
        cardImagePlaceholder = animateColorAsState(target.cardImagePlaceholder, colorSpec, label = "cardImagePlaceholder").value,
        categoryPicturePlaceholder = animateColorAsState(target.categoryPicturePlaceholder, colorSpec, label = "categoryPicturePlaceholder").value,
        searchSurface = animateColorAsState(target.searchSurface, colorSpec, label = "searchSurface").value,
        searchContent = animateColorAsState(target.searchContent, colorSpec, label = "searchContent").value,
        searchPlaceholder = animateColorAsState(target.searchPlaceholder, colorSpec, label = "searchPlaceholder").value,
        searchFocusOutline = animateColorAsState(target.searchFocusOutline, colorSpec, label = "searchFocusOutline").value,
        ripple = animateColorAsState(target.ripple, colorSpec, label = "ripple").value,
        accent = animateColorAsState(target.accent, colorSpec, label = "accent").value,
        onAccent = animateColorAsState(target.onAccent, colorSpec, label = "onAccent").value,
        accentThumbRing = animateColorAsState(target.accentThumbRing, colorSpec, label = "accentThumbRing").value,
        sliderThumbBorder = animateColorAsState(target.sliderThumbBorder, colorSpec, label = "sliderThumbBorder").value,
        accentSelectedRing = animateColorAsState(target.accentSelectedRing, colorSpec, label = "accentSelectedRing").value,
        mutedText = animateColorAsState(target.mutedText, colorSpec, label = "mutedText").value,
        divider = animateColorAsState(target.divider, colorSpec, label = "divider").value,
        pillSurface = animateColorAsState(target.pillSurface, colorSpec, label = "pillSurface").value,
        pillContent = animateColorAsState(target.pillContent, colorSpec, label = "pillContent").value,
        sliderFilled = animateColorAsState(target.sliderFilled, colorSpec, label = "sliderFilled").value,
        sliderUnfilled = animateColorAsState(target.sliderUnfilled, colorSpec, label = "sliderUnfilled").value,
        sliderTickOnFilled = animateColorAsState(target.sliderTickOnFilled, colorSpec, label = "sliderTickOnFilled").value,
        sliderTickOnUnfilled = animateColorAsState(target.sliderTickOnUnfilled, colorSpec, label = "sliderTickOnUnfilled").value,
        cardSurface = animateColorAsState(target.cardSurface, colorSpec, label = "cardSurface").value,
        cardContent = animateColorAsState(target.cardContent, colorSpec, label = "cardContent").value,
        cardMuted = animateColorAsState(target.cardMuted, colorSpec, label = "cardMuted").value,
        deleteSurface = animateColorAsState(target.deleteSurface, colorSpec, label = "deleteSurface").value,
        deleteContent = animateColorAsState(target.deleteContent, colorSpec, label = "deleteContent").value,
        errorText = animateColorAsState(target.errorText, colorSpec, label = "errorText").value,
        sheetScrim = animateColorAsState(target.sheetScrim, colorSpec, label = "sheetScrim").value,
    )

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = animated.overlaySecondary,
            onPrimary = animated.overlayOutline,
            secondary = animated.badgeSurface,
            onSecondary = animated.badgeContent,
            background = animated.background,
            onBackground = animated.topBarContent,
            surface = animated.navSurface,
            onSurface = animated.navContent,
            surfaceVariant = animated.navSurface,
            onSurfaceVariant = animated.overlaySecondary,
            outline = animated.navDivider,
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
        )
    } else {
        lightColorScheme(
            primary = animated.badgeSurface,
            onPrimary = animated.badgeContent,
            secondary = animated.navSurface,
            onSecondary = animated.navContent,
            background = animated.background,
            onBackground = animated.topBarContent,
            surface = animated.navSurface,
            onSurface = animated.navContent,
            surfaceVariant = animated.background,
            onSurfaceVariant = animated.placeholderBody,
            outline = animated.placeholderBody,
            error = Color(0xFFBA1A1A),
            onError = Color.White,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                // The status bar sits on the screen background, so its icons follow the theme.
                isAppearanceLightStatusBars = !darkTheme
                // The bottom dock stays dark in both themes, so its gesture/nav icons stay light.
                isAppearanceLightNavigationBars = false
            }
        }
    }

    CompositionLocalProvider(
        LocalLuxColors provides animated,
        LocalRedesignColors provides if (darkTheme) DarkRedesignColors else LightRedesignColors,
        LocalLuxFontFamily provides fontFamily,
        LocalRedesignType provides redesignType,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = androidx.compose.material3.Shapes(
                small = LuxShapes.card,
                medium = LuxShapes.hero,
                large = LuxShapes.bottomBar,
            ),
            content = content,
        )
    }
}

object LuxTheme {
    val colors: LuxColors
        @Composable
        @ReadOnlyComposable
        get() = LocalLuxColors.current
}
