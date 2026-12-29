package com.lux.app.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lux.app.R
import dev.chrisbanes.haze.HazeState

/** Archivo, bundled in res/font. Used only by the five redesigned screens and the bottom bar. */
val Archivo: FontFamily = FontFamily(
    Font(R.font.archivo_medium, FontWeight.Medium),
    Font(R.font.archivo_semibold, FontWeight.SemiBold),
    Font(R.font.archivo_extrabold, FontWeight.ExtraBold),
    Font(R.font.archivo_black, FontWeight.Black),
)

@Immutable
data class RedesignColors(
    val isLight: Boolean,
    val background: Color,
    val red: Color,
    val card: Color,
    val dark: Color,
    val light: Color,
    val gray: Color,
    val title: Color,
    val titleOnPhoto: Color,
    val metaOnPhoto: Color,
    val bodyText: Color,
    val onRed: Color,
    val onRedMuted: Color,
    val onLight: Color,
    val searchSurface: Color,
    val searchText: Color,
    val searchPlaceholder: Color,
    val searchIcon: Color,
    val filterButton: Color,
    val filterButtonIcon: Color,
    val filterButtonActive: Color,
    val filterButtonActiveIcon: Color,
    val chipUnselected: Color,
    val chipUnselectedText: Color,
    val chipSelected: Color,
    val chipSelectedText: Color,
    val circleRingSelected: Color,
    val circleRingUnselected: Color,
    val circleLabelSelected: Color,
    val circleLabelUnselected: Color,
    val moreCard: Color,
    val moreCardContent: Color,
    val glassFallback: Color,
    val statusBarScrim: Color,
    val popupPanel: Color,
    val popupChipUnselected: Color,
    val popupChipUnselectedText: Color,
    val popupChipSelected: Color,
    val popupChipSelectedText: Color,
    val popupReset: Color,
    val popupLabel: Color,
    val searchPopupPanel: Color,
    val searchPopupChip: Color,
    val searchPopupChipText: Color,
    val searchPopupDivider: Color,
    val searchPopupClear: Color,
    val searchPopupSeeAllIcon: Color,
    val searchPopupBannerText: Color,
    val applyButton: Color,
    val applyButtonText: Color,
    val backdropScrim: Color,
    val emptyIcon: Color,
    val emptyTitle: Color,
    val emptyBody: Color,
    val divider: Color,
    val dividerLine: Color,
    val switchOff: Color,
    val ringTrack: Color,
    val ringProgress: Color,
    val ringingRing: Color,
    val fieldBackground: Color,
    val fieldText: Color,
    val outline: Color,
    val scrim: Color,
    val onDark: Color,
)

val DarkRedesignColors = RedesignColors(
    isLight = false,
    background = Color(0xFF242323),
    red = Color(0xFF49111C),
    card = Color(0xFF3D3837),
    dark = Color(0xFF171213),
    light = Color(0xFFD2CEC7),
    gray = Color(0xFFADADAD),
    title = Color(0xFFFFFFFF),
    titleOnPhoto = Color(0xFFFFFFFF),
    metaOnPhoto = Color(0xFFD2CEC7),
    bodyText = Color(0xFFD2CEC7),
    onRed = Color(0xFFFFFFFF),
    onRedMuted = Color(0xFFD2CEC7),
    onLight = Color(0xFF171213),
    searchSurface = Color(0xFFD2CEC7),
    searchText = Color(0xFF171213),
    searchPlaceholder = Color(0xFF171213).copy(alpha = 0.90f),
    searchIcon = Color(0xFF171213),
    filterButton = Color(0xFF171213),
    filterButtonIcon = Color(0xFFFFFFFF),
    filterButtonActive = Color(0xFFD2CEC7),
    filterButtonActiveIcon = Color(0xFF171213),
    chipUnselected = Color(0xFF3D3837),
    chipUnselectedText = Color(0xFFFFFFFF),
    chipSelected = Color(0xFFD2CEC7),
    chipSelectedText = Color(0xFF171213),
    circleRingSelected = Color(0xFFD2CEC7),
    circleRingUnselected = Color(0xFF3D3837),
    circleLabelSelected = Color(0xFFFFFFFF),
    circleLabelUnselected = Color(0xFFADADAD),
    moreCard = Color(0xFF3D3837),
    moreCardContent = Color(0xFFFFFFFF),
    glassFallback = Color(0xFF171213),
    statusBarScrim = Color(0xFF171213),
    popupPanel = Color(0xFF3D3837),
    popupChipUnselected = Color(0xFF171213),
    popupChipUnselectedText = Color(0xFFFFFFFF),
    popupChipSelected = Color(0xFFD2CEC7),
    popupChipSelectedText = Color(0xFF171213),
    popupReset = Color(0xFFD2CEC7),
    popupLabel = Color(0xFFADADAD),
    searchPopupPanel = Color(0xFF3D3837),
    searchPopupChip = Color(0xFF171213),
    searchPopupChipText = Color(0xFFFFFFFF),
    searchPopupDivider = Color(0xFF575150),
    searchPopupClear = Color(0xFFD2CEC7),
    searchPopupSeeAllIcon = Color(0xFFD2CEC7),
    searchPopupBannerText = Color(0xFFD2CEC7),
    applyButton = Color(0xFF49111C),
    applyButtonText = Color(0xFFFFFFFF),
    backdropScrim = Color(0xFF171213).copy(alpha = 0.35f),
    emptyIcon = Color(0xFFADADAD),
    emptyTitle = Color(0xFFFFFFFF),
    emptyBody = Color(0xFFADADAD),
    divider = Color(0xFFFFFFFF).copy(alpha = 0.12f),
    dividerLine = Color(0xFF575150),
    switchOff = Color(0xFF6B6868),
    ringTrack = Color(0xFF3D3837),
    ringProgress = Color(0xFFB03448),
    ringingRing = Color(0xFFD2CEC7),
    fieldBackground = Color(0xFF171213),
    fieldText = Color(0xFFFFFFFF),
    outline = Color(0xFFFFFFFF).copy(alpha = 0.35f),
    scrim = Color(0xFF000000).copy(alpha = 0.68f),
    onDark = Color(0xFFFFFFFF),
)

val LightRedesignColors = RedesignColors(
    isLight = true,
    background = Color(0xFFD2CEC7),
    red = Color(0xFF49111C),
    card = Color(0xFFE7E3DC),
    dark = Color(0xFF171213),
    light = Color(0xFFF7F4EF),
    gray = Color(0xFF575250),
    title = Color(0xFF171213),
    titleOnPhoto = Color(0xFFFFFFFF),
    metaOnPhoto = Color(0xFFD2CEC7),
    bodyText = Color(0xFF171213),
    onRed = Color(0xFFFFFFFF),
    onRedMuted = Color(0xFFF7F4EF),
    onLight = Color(0xFF171213),
    searchSurface = Color(0xFFF7F4EF),
    searchText = Color(0xFF171213),
    searchPlaceholder = Color(0xFF171213).copy(alpha = 0.80f),
    searchIcon = Color(0xFF171213),
    filterButton = Color(0xFF171213),
    filterButtonIcon = Color(0xFFFFFFFF),
    filterButtonActive = Color(0xFFD2CEC7),
    filterButtonActiveIcon = Color(0xFF171213),
    chipUnselected = Color(0xFFE7E3DC),
    chipUnselectedText = Color(0xFF171213),
    chipSelected = Color(0xFF171213),
    chipSelectedText = Color(0xFFF7F4EF),
    circleRingSelected = Color(0xFF171213),
    circleRingUnselected = Color(0xFFE7E3DC),
    circleLabelSelected = Color(0xFF171213),
    circleLabelUnselected = Color(0xFF575250),
    moreCard = Color(0xFFE7E3DC),
    moreCardContent = Color(0xFF171213),
    glassFallback = Color(0xFF171213),
    statusBarScrim = Color(0xFFD2CEC7),
    popupPanel = Color(0xFFF7F4EF),
    popupChipUnselected = Color(0xFFE7E3DC),
    popupChipUnselectedText = Color(0xFF171213),
    popupChipSelected = Color(0xFF171213),
    popupChipSelectedText = Color(0xFFF7F4EF),
    popupReset = Color(0xFF575250),
    popupLabel = Color(0xFF575250),
    searchPopupPanel = Color(0xFFE7E3DC),
    searchPopupChip = Color(0xFFD2CEC7),
    searchPopupChipText = Color(0xFF171213),
    searchPopupDivider = Color(0xFFBFBAB2),
    searchPopupClear = Color(0xFF3D3837),
    searchPopupSeeAllIcon = Color(0xFF49111C),
    searchPopupBannerText = Color(0xFFD2CEC7),
    applyButton = Color(0xFF49111C),
    applyButtonText = Color(0xFFFFFFFF),
    backdropScrim = Color(0xFF171213).copy(alpha = 0.25f),
    emptyIcon = Color(0xFF575250),
    emptyTitle = Color(0xFF171213),
    emptyBody = Color(0xFF575250),
    divider = Color(0xFF171213).copy(alpha = 0.12f),
    dividerLine = Color(0xFF171213).copy(alpha = 0.14f),
    switchOff = Color(0xFF6B6868),
    ringTrack = Color(0xFFB9B4AC),
    ringProgress = Color(0xFFB03448),
    ringingRing = Color(0xFFD2CEC7),
    fieldBackground = Color(0xFFF7F4EF),
    fieldText = Color(0xFF171213),
    outline = Color(0xFF171213).copy(alpha = 0.35f),
    scrim = Color(0xFF000000).copy(alpha = 0.68f),
    onDark = Color(0xFFFFFFFF),
)

val LocalRedesignColors = staticCompositionLocalOf { DarkRedesignColors }

/** Shared Haze state for the frosted glass surfaces. Null in previews and tests. */
val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }

object RedesignTheme {
    val colors: RedesignColors
        @Composable
        @ReadOnlyComposable
        get() = LocalRedesignColors.current
}

object RedesignType {
    private val base = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.Medium)

    val pageTitle = base.copy(
        fontSize = 40.sp,
        lineHeight = 42.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = (-1).sp,
    )
    val sectionTitle = base.copy(
        fontSize = 22.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.4).sp,
    )
    val bigPickTitle = base.copy(
        fontSize = 32.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = (-1).sp,
    )
    val smallPickTitle = base.copy(
        fontSize = 19.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.3).sp,
    )
    val cardTitle = base.copy(
        fontSize = 17.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.2).sp,
    )
    val meta = base.copy(
        fontSize = 12.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.SemiBold,
    )
    val subtitle = base.copy(
        fontSize = 13.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold,
    )
    val allLink = base.copy(
        fontSize = 13.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold,
    )
    val searchText = base.copy(
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium,
    )
    val chip = base.copy(
        fontSize = 13.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.ExtraBold,
    )
    val circleLabel = base.copy(
        fontSize = 12.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.SemiBold,
    )
    val greeting = base.copy(
        fontSize = 12.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.Medium,
    )
    val name = base.copy(
        fontSize = 17.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.ExtraBold,
    )
    val more = base.copy(
        fontSize = 16.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.ExtraBold,
    )
    val filterTitle = base.copy(
        fontSize = 28.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = (-0.6).sp,
    )
    val filterLabel = base.copy(
        fontSize = 13.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold,
    )
    val filterChip = base.copy(
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.ExtraBold,
    )
    val reset = base.copy(
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.ExtraBold,
    )
    val applyButton = base.copy(
        fontSize = 16.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.ExtraBold,
    )
    val settingLabel = base.copy(fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.ExtraBold)
    val settingSub = base.copy(fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium)
    val pill = base.copy(fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.ExtraBold)
    val segment = base.copy(fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.ExtraBold)
    val stepperValue = base.copy(fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Black)
    val button = base.copy(fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.ExtraBold)
    val sheetTitle = base.copy(fontSize = 32.sp, lineHeight = 34.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.8).sp)
    val confirmTitle = base.copy(fontSize = 28.sp, lineHeight = 30.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp)
    val body = base.copy(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium)
    val rowTitle = base.copy(fontSize = 20.sp, lineHeight = 24.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.3).sp)
    val bigNumber = base.copy(fontSize = 34.sp, lineHeight = 38.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.8).sp)
    val timerTime = base.copy(fontSize = 58.sp, lineHeight = 62.sp, fontWeight = FontWeight.Black, letterSpacing = (-1.5).sp)
    val timerTitle = base.copy(fontSize = 34.sp, lineHeight = 36.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.8).sp)
    val hydrationValue = base.copy(fontSize = 64.sp, lineHeight = 66.sp, fontWeight = FontWeight.Black, letterSpacing = (-1.5).sp)
    val recipeHeroTitle = base.copy(fontSize = 40.sp, lineHeight = 42.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.8).sp)
    val heroDescription = base.copy(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium)
    val recipeHeading = base.copy(fontSize = 24.sp, lineHeight = 28.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.4).sp)
    val statLabel = base.copy(fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.ExtraBold)
    val statValue = base.copy(fontSize = 26.sp, lineHeight = 28.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp)
    val statSub = base.copy(fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold)
    val groupLabel = base.copy(fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.ExtraBold)
    val ingredientName = base.copy(fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold)
    val ingredientAmount = base.copy(fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.Black)
    val infoValue = base.copy(fontSize = 20.sp, lineHeight = 24.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.3).sp)
    val infoText = base.copy(fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.ExtraBold)
    val tipText = base.copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.ExtraBold)
    val noteLink = base.copy(fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.ExtraBold)
    val stepTitle = base.copy(fontSize = 24.sp, lineHeight = 28.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp)
    val stepText = base.copy(fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold)
    val note = base.copy(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold)
    val tileTitle = base.copy(fontSize = 24.sp, lineHeight = 26.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp)
    val tileTitleBig = base.copy(fontSize = 28.sp, lineHeight = 30.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.6).sp)
    val tileSub = base.copy(fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold)
    val learnTitle = base.copy(fontSize = 16.sp, lineHeight = 19.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.2).sp)
    val learnWideTitle = base.copy(fontSize = 24.sp, lineHeight = 26.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp)
    val learnBody = base.copy(fontSize = 15.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium)
    val learnTileValue = base.copy(fontSize = 20.sp, lineHeight = 24.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.3).sp)
    val learnChapter = base.copy(fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold)
    val learnRowTitle = base.copy(fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.ExtraBold)
    val learnRowSub = base.copy(fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium)
    val learnTipText = base.copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
    val learnHeroDescription = base.copy(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium)
    val popupTitle = base.copy(fontSize = 18.sp, lineHeight = 22.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.2).sp)
    val popupRecentTitle = base.copy(fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.1).sp)
    val popupBanner = base.copy(fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium)
    val popupBannerStrong = base.copy(fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.ExtraBold)
}

object RedesignDimens {
    val pageHorizontal = 20.dp
    val cardGap = 10.dp
    val cardRadius = 24.dp
    val cardTextStart = 14.dp
    val cardTextBottom = 12.dp
    val cardTitleToMeta = 4.dp

    val headerCorner = 36.dp
    val subHeaderTop = 46.dp
    val subHeaderBottom = 22.dp
    val backSize = 40.dp
    val backBorder = 1.dp
    val backIcon = 20.dp
    val actionSize = 40.dp
    val actionIcon = 22.dp
    val titleToButtons = 16.dp
    val titleToSubtitle = 8.dp
    val subtitleToSearch = 16.dp
    val searchHeight = 52.dp
    val searchRadius = 16.dp
    val searchIcon = 18.dp
    val searchIconStart = 14.dp
    val searchIconGap = 10.dp
    val searchEnd = 12.dp
    val filterSize = 52.dp
    val filterRadius = 16.dp
    val filterIcon = 22.dp
    val searchGap = 8.dp

    val popupTopGap = 8.dp
    val popupRadius = 24.dp
    val popupBottom = 24.dp
    val popupInset = 16.dp
    val popupHeaderTop = 18.dp
    val popupHeaderBottom = 8.dp
    val popupBannerTop = 12.dp
    val popupBannerHeight = 40.dp
    val popupBannerRadius = 12.dp
    val popupBannerHorizontal = 14.dp
    val popupBannerGap = 6.dp
    val popupRowHeight = 58.5.dp
    val popupThumb = 46.dp
    val popupThumbRadius = 14.dp
    val popupThumbGap = 13.dp
    val popupTitleGap = 2.dp
    val popupArrow = 16.dp
    val popupDividerHeight = 1.dp
    val popupSeeAllHeight = 52.dp
    val popupSeeAllIcon = 18.dp
    val popupSeeAllGap = 10.dp
    val popupRecentRowHeight = 44.dp
    val popupRecentIcon = 16.dp
    val popupRecentGap = 14.dp
    val popupRecentClose = 16.dp
    val popupRecentCloseTouch = 40.dp
    val popupSectionGap = 16.dp
    val popupChipTop = 12.dp
    val popupCookTop = 14.dp
    val popupCookBottom = 4.dp

    val homeHeaderHeight = 300.dp
    val homeHeaderTop = 46.dp
    val avatarSize = 44.dp
    val avatarGap = 12.dp
    val bellSize = 40.dp
    val bellIcon = 20.dp
    val greetingGap = 2.dp
    val homeTitleTop = 22.dp
    val homeSearchTop = 16.dp
    val homeSearchButton = 40.dp
    val homeSearchButtonInset = 6.dp

    val circleSize = 62.dp
    val circleRing = 2.dp
    val circleRingGap = 2.dp
    val circleLabelTop = 8.dp
    val circleGap = 12.dp

    val sectionHeadingTop = 12.dp
    val sectionHeadingBottom = 6.dp
    val homeCirclesTop = 16.dp
    val allLinkGap = 8.dp
    val allLinkTouch = 40.dp

    val bigPickWidth = 214.dp
    val bigPickHeight = 250.dp
    val smallPickWidth = 126.dp
    val smallPickHeight = 120.dp
    val rowCardWidth = 150.dp
    val rowCardHeight = 200.dp
    val recommendedWidth = 230.dp
    val recommendedHeight = 170.dp
    val savedCategoryHeight = 116.dp
    val allCategoryHeight = 170.dp
    val savedCardHeight = 200.dp
    val allRecipesCardHeight = 210.dp
    val savedBadge = 34.dp
    val savedBadgeInset = 10.dp
    val savedBadgeIcon = 16.dp
    val moreArrow = 28.dp
    val moreGap = 6.dp

    val chipHeight = 36.dp
    val chipRadius = 18.dp
    val chipHorizontal = 14.dp
    val chipGap = 8.dp
    val chipsTop = 16.dp
    val chipsBottom = 14.dp

    val bottomBarSide = 34.dp
    val bottomBarBottom = 20.dp
    val bottomBarHeight = 66.dp
    val bottomBarRadius = 33.dp
    val selectedCircle = 52.dp
    val tabIcon = 26.dp
    val bottomClearanceExtra = 24.dp

    val glassButton = 48.dp
    val glassTop = 8.dp
    val glassSide = 20.dp
    val glassGap = 8.dp
    val glassIcon = 20.dp
    val glassBlur = 14.dp

    val filterPanelRadius = 24.dp
    val filterPanelPadding = 16.dp
    val filterPanelTop = 20.dp
    val filterPanelBottom = 20.dp
    val filterArrowWidth = 16.dp
    val filterArrowHeight = 8.dp
    val filterChipHeight = 40.dp
    val filterChipRadius = 14.dp
    val filterChipGap = 8.dp
    val filterGroupGap = 16.dp
    val filterLabelGap = 8.dp
    val filterApplyHeight = 50.dp
    val filterApplyRadius = 25.dp
    val filterApplyTop = 20.dp

    val emptyTop = 48.dp
    val emptyIcon = 44.dp
    val emptyGap = 10.dp
    val emptyBodyGap = 4.dp
    val emptyActionGap = 10.dp
    val cardReasonGap = 2.dp

    val learnFeaturedHeight = 220.dp
    val learnVideoWidth = 232.dp
    val learnVideoHeight = 160.dp
    val learnWideVideoHeight = 196.dp
    val learnSearchCardHeight = 170.dp
    val learnContinueHeight = 88.dp
    val learnThumbWidth = 96.dp
    val learnThumbHeight = 68.dp
    val learnNextThumbWidth = 104.dp
    val learnArticleRowHeight = 95.dp
    val learnArticleThumb = 75.dp
    val learnArticleFeatureHeight = 243.dp
    val learnArticleFeaturePhoto = 140.dp
    val learnProgressHeight = 6.dp
    val learnTileHeight = 68.dp
    val learnHeroHeight = 290.dp
    val learnArticleHeroHeight = 320.dp
    val learnChapterHeight = 56.dp
    val learnChapterGap = 8.dp
    val learnPlayFeatured = 56.dp
    val learnPlayVideo = 44.dp
    val learnPlayWide = 52.dp
    val learnPlayHero = 64.dp
    val learnPlayThumb = 32.dp
}
