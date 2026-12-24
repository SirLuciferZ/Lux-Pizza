package com.lux.app.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

val LuxInk = Color(0xFF171213)
val LuxBar = Color(0xFF3D3837)
val LuxNight = Color(0xFF242323)
val LuxPaper = Color(0xFFD2CEC7)
val LuxWhite = Color(0xFFFFFFFF)
val LuxBlack = Color(0xFF000000)

/** Accent stays the same in both themes. */
val LuxAccent = Color(0xFF49111C)

/** Muted gray in dark mode. Light mode uses a darker gray for readable contrast. */
val LuxMutedDark = Color(0xFFADADAD)
val LuxMutedLight = Color(0xFF575250)

val LuxDanger = Color(0xFFA3211B)
val LuxErrorSoft = Color(0xFFFFB4AB)

/** Settings controls sit on dark cards in both themes, so these colors stay the same. */
val LuxSettingDivider = Color(0xFF575150)
val LuxSwitchOff = Color(0xFF6B6868)

@Immutable
data class LuxColors(
    val background: Color,
    val topBarContent: Color,
    val sectionTitle: Color,
    val sectionChevron: Color,
    val loadingIndicator: Color,
    val errorTitle: Color,
    val errorBody: Color,
    val placeholderTitle: Color,
    val placeholderBody: Color,
    val emptyIcon: Color,
    val navSurface: Color,
    val navContent: Color,
    val navDivider: Color,
    val navArchOutline: Color,
    val overlayPrimary: Color,
    val overlaySecondary: Color,
    val overlayOutline: Color,
    val scrim: Color,
    val badgeSurface: Color,
    val badgeContent: Color,
    val cardImagePlaceholder: Color,
    val categoryPicturePlaceholder: Color,
    val searchSurface: Color,
    val searchContent: Color,
    val searchPlaceholder: Color,
    val searchFocusOutline: Color,
    val ripple: Color,
    // Dough Maker tokens. Nothing in the Dough Maker page hard-codes a color.
    val accent: Color,
    val onAccent: Color,
    val accentThumbRing: Color,
    val sliderThumbBorder: Color,
    val accentSelectedRing: Color,
    val mutedText: Color,
    val divider: Color,
    val pillSurface: Color,
    val pillContent: Color,
    val sliderFilled: Color,
    val sliderUnfilled: Color,
    val sliderTickOnFilled: Color,
    val sliderTickOnUnfilled: Color,
    val cardSurface: Color,
    val cardContent: Color,
    val cardMuted: Color,
    val deleteSurface: Color,
    val deleteContent: Color,
    val errorText: Color,
    val sheetScrim: Color,
)

val DarkLuxColors = LuxColors(
    background = LuxNight,
    topBarContent = LuxWhite,
    sectionTitle = LuxWhite,
    sectionChevron = LuxWhite,
    loadingIndicator = LuxPaper,
    errorTitle = LuxWhite,
    errorBody = LuxPaper,
    placeholderTitle = LuxWhite,
    placeholderBody = LuxPaper,
    emptyIcon = LuxPaper,
    navSurface = LuxBar,
    navContent = LuxWhite,
    navDivider = LuxPaper,
    navArchOutline = LuxPaper,
    overlayPrimary = LuxWhite,
    overlaySecondary = LuxPaper,
    overlayOutline = LuxBlack,
    scrim = LuxInk,
    badgeSurface = LuxPaper,
    badgeContent = LuxBlack,
    cardImagePlaceholder = LuxBar,
    categoryPicturePlaceholder = LuxPaper,
    searchSurface = LuxBar,
    searchContent = LuxWhite,
    searchPlaceholder = LuxWhite.copy(alpha = 0.86f),
    searchFocusOutline = LuxPaper,
    ripple = LuxPaper,
    accent = LuxAccent,
    onAccent = LuxPaper,
    accentThumbRing = LuxPaper,
    sliderThumbBorder = LuxPaper,
    accentSelectedRing = LuxPaper.copy(alpha = 0.55f),
    mutedText = LuxMutedDark,
    divider = LuxWhite.copy(alpha = 0.35f),
    pillSurface = LuxBar,
    pillContent = LuxWhite,
    sliderFilled = Color(0xC73D3837),
    sliderUnfilled = LuxPaper,
    sliderTickOnFilled = LuxPaper.copy(alpha = 0.55f),
    sliderTickOnUnfilled = LuxNight.copy(alpha = 0.60f),
    cardSurface = LuxBar,
    cardContent = LuxWhite,
    cardMuted = LuxMutedDark,
    deleteSurface = LuxDanger,
    deleteContent = LuxWhite,
    errorText = LuxErrorSoft,
    sheetScrim = Color(0x99000000),
)

val LightLuxColors = LuxColors(
    background = LuxPaper,
    topBarContent = LuxNight,
    sectionTitle = LuxNight,
    sectionChevron = LuxNight,
    loadingIndicator = LuxNight,
    errorTitle = LuxNight,
    errorBody = LuxBar,
    placeholderTitle = LuxNight,
    placeholderBody = LuxBar,
    emptyIcon = LuxBar,
    navSurface = LuxBar,
    navContent = LuxWhite,
    navDivider = LuxPaper,
    navArchOutline = LuxPaper,
    overlayPrimary = LuxWhite,
    overlaySecondary = LuxPaper,
    overlayOutline = LuxBlack,
    scrim = LuxInk,
    badgeSurface = LuxNight,
    badgeContent = LuxPaper,
    cardImagePlaceholder = LuxBar,
    categoryPicturePlaceholder = LuxPaper,
    searchSurface = LuxBar,
    searchContent = LuxWhite,
    searchPlaceholder = LuxWhite.copy(alpha = 0.86f),
    searchFocusOutline = LuxPaper,
    ripple = LuxBar,
    accent = LuxAccent,
    onAccent = LuxPaper,
    accentThumbRing = LuxInk,
    sliderThumbBorder = LuxWhite,
    accentSelectedRing = Color.Transparent,
    mutedText = LuxMutedLight,
    divider = LuxNight.copy(alpha = 0.35f),
    pillSurface = LuxBar,
    pillContent = LuxWhite,
    sliderFilled = LuxBar,
    sliderUnfilled = Color(0xFFF1EDE7),
    sliderTickOnFilled = LuxPaper.copy(alpha = 0.75f),
    sliderTickOnUnfilled = LuxNight.copy(alpha = 0.60f),
    cardSurface = LuxBar,
    cardContent = LuxWhite,
    cardMuted = LuxMutedDark,
    deleteSurface = LuxDanger,
    deleteContent = LuxWhite,
    errorText = LuxErrorSoft,
    sheetScrim = Color(0x99000000),
)
