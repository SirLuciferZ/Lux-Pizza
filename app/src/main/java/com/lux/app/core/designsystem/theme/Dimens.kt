package com.lux.app.core.designsystem.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

object LuxDimens {
    // Screen and top bar
    val screenHorizontal = 12.dp
    val contentMaxWidth = 840.dp
    val topBarStart = 24.dp
    val topBarEnd = 20.dp
    val topBarTop = 12.dp
    val topBarBottom = 8.dp
    val topBarIcon = 26.dp
    val topBarBackStart = 4.dp
    val topBarBackSize = 40.dp
    val topBarBackIcon = 30.dp
    val topBarBackStroke = 2.6.dp
    val topBarBackNudge = 3.dp
    val bellGap = 14.dp
    val avatarSize = 34.dp

    // Hero carousel
    val heroHorizontal = 12.dp
    val heroMaxWidth = 720.dp
    val heroMinWidth = 240.dp
    val topBarReservedHeight = 56.dp
    val compactHeightBreakpoint = 560.dp
    const val heroAspectRatio = 2.05f
    val heroPadding = 16.dp
    val heroTitleBottom = 30.dp
    val heroFontScaleExtra = 40.dp
    val heroOutlineWidth = 2.5.dp
    val chevronTouch = 48.dp
    val chevronIcon = 28.dp
    val chevronEdge = 2.dp
    val heroDotsBottom = 10.dp
    val dotSize = 6.dp
    val dotActiveWidth = 10.dp
    val dotHeight = 5.dp
    val dotGap = 5.dp

    // Section rows
    val sectionTopFirst = 20.dp
    val sectionTop = 24.dp
    val sectionTitleVertical = 6.dp
    val sectionTitleMinHeight = 36.dp
    val sectionTitleGap = 8.dp
    val sectionArrowSize = 22.dp
    val sectionChevronNudge = 3.dp
    val sectionCardsTop = 6.dp
    val cardGap = 10.dp

    // Recipe cards. Row size and gradient come from the design layers (700 x 800 px at 6 px per dp).
    val cardRowWidth = 117.dp
    const val cardRowAspectRatio = 0.875f
    const val cardGridAspectRatio = 1.125f
    val cardFontScaleExtra = 46.dp
    const val cardPressScale = 0.96f

    // Row card details (small size)
    val cardPadding = 8.dp
    val cardTitleToInfo = 6.dp
    val cardInfoGap = 6.dp
    val cardInfoRowGap = 4.dp
    val badgeHorizontal = 4.dp
    val badgeVertical = 2.dp
    val starSize = 9.dp
    val starGap = 1.dp
    val hourglassSize = 11.dp
    val timeGap = 3.dp

    // Grid card details. Pill, stars and icons are about 25% larger than on row cards.
    val gridCardPadding = 10.dp
    val gridTitleToInfo = 7.dp
    val gridInfoGap = 7.dp
    val gridInfoRowGap = 5.dp
    val gridBadgeHorizontal = 5.dp
    val gridBadgeVertical = 2.5.dp
    val gridStarSize = 11.25.dp
    val gridStarGap = 1.25.dp
    val gridHourglassSize = 13.5.dp
    val gridTimeGap = 3.5.dp

    // "More recipes" card
    val moreIcon = 30.dp
    val moreGap = 6.dp
    val moreChevronNudge = 4.dp
    const val moreChevronScale = 1.12f
    const val morePressScale = 0.95f

    // Recipe grid and section page
    // Column count is picked from the available width so cards stay near 150-190 dp.
    val gridColumnTargetWidth = 175.dp
    const val gridColumnsMin = 2
    const val gridColumnsMax = 4
    val gridHorizontal = 25.dp
    val gridGapHorizontal = 15.dp
    val gridGapVertical = 16.dp
    val pageTitleHorizontal = 21.dp
    val pageTitleEnd = 25.dp
    val pageTitleTop = 8.dp
    val pageTitleToSearch = 8.dp
    val sectionTitleScrollDistance = 96.dp
    const val sectionTitleScrollFade = 0.65f
    val sectionTitleScrollShift = 6.dp

    // Search bar
    val searchHorizontal = 25.dp
    val searchHeight = 30.dp
    val searchBorderWidth = 1.dp
    const val searchFocusScale = 0.01f
    val searchStartPadding = 9.dp
    val searchEndPadding = 8.dp
    val searchIcon = 16.dp
    val searchIconTextGap = 14.dp
    val searchClearTouch = 28.dp
    val searchClearIcon = 16.dp
    val searchTrailingGap = 4.dp
    val searchToGrid = 12.dp

    // Empty states
    val emptyIcon = 44.dp
    val emptyGap = 10.dp
    val emptyBodyGap = 4.dp
    val emptyTop = 32.dp

    // Bottom bar
    const val tabCount = 5
    val bottomBarMaxWidth = 600.dp
    val bottomBarHeight = 72.dp
    // Arch proportions from the design: the top rises about 9% of the bar height,
    // the width is about 1.09 times the bar height, and the outline is a thin line.
    val archRise = 6.5.dp
    val archWidth = 78.dp
    val bottomBarCorner = 34.dp
    val archOutlineWidth = 0.5.dp

    // End of the arch lines. A gesture pill sits in the lower part of the bottom inset,
    // so the lines stop above it. Button navigation is taller and has no pill, so the
    // lines stop at the top of that area instead.
    val archButtonNavThreshold = 32.dp
    const val archGestureEndFraction = 2f / 3f
    val bottomContentClearance = 24.dp
    val tabIcon = 26.dp
    val tabSelectedTop = 8.dp
    val tabUnselectedTop = 23.dp
    val tabLabelTop = 2.dp
    val tabLabelHorizontal = 2.dp
    val dividerTop = 24.dp
    val dividerBottom = 48.dp
    val dividerWidth = 1.dp
    val dividerFadeDistance = 12.dp
    val dividerClearance = 6.dp

    // Menu page
    val menuListMaxWidth = 520.dp
    val menuTop = 4.dp
    val menuRowHeight = 69.dp
    val menuRowTextInset = 27.dp
    val menuRowEnd = 24.dp
    val menuRowNudge = 4.dp
    const val menuRowPressScale = 0.985f
    val menuRowEntranceOffset = 20.dp
    const val menuRowStaggerMillis = 60L
    val menuDividerInset = 27.dp
    val menuDividerHeight = 1.dp
    const val menuDividerAlpha = 0.35f

    // Footer and bottom chrome
    val footerHeight = 34.dp
    val footerTextBottom = 6.dp
    val footerGap = 10.dp
    val footerReservedHeight = 44.dp
    val bottomChromeScrollThreshold = 10.dp
    const val bottomChromeFade = 0.25f

    // Dough Maker and its History page
    val doughPageHorizontal = 24.dp
    val doughSingleColumnMaxWidth = 560.dp
    val doughTwoColumnMinWindow = 840.dp
    val doughTwoColumnMinWindowWide = 1000.dp
    val doughContentMaxWidth = 1120.dp
    val doughLeftColumnCompact = 340.dp
    val doughColumnGapCompact = 24.dp
    val doughLeftColumnWide = 420.dp
    val doughColumnGapWide = 32.dp
    val doughTitleTop = 8.dp
    val doughTitleToDivider = 8.dp
    val doughIconButton = 48.dp
    val doughHeaderIcon = 28.dp
    val doughHeaderIconGap = 4.dp
    val doughDivider = 1.dp
    val doughTitleToSliders = 18.dp
    val doughSliderBlockGap = 14.dp
    val doughSliderHeight = 48.dp
    val doughSliderTrackHeight = 16.dp
    val doughSliderThumb = 22.dp
    val doughSliderThumbRing = 1.dp
    val doughSliderTickHeight = 10.dp
    val doughSliderLabelGap = 2.dp
    const val doughSliderThumbDragScale = 1.18f
    val doughPillsTop = 14.dp
    val doughPillHeight = 38.dp
    val doughPillWidth = 100.dp
    val doughPillGap = 12.dp
    val doughSummaryTop = 14.dp
    val doughStatsTop = 14.dp
    val doughStatGap = 8.dp
    val doughStatsBottom = 12.dp
    val doughHeadingTop = 10.dp
    val doughHeadingToRows = 6.dp
    val doughIngredientRowGap = 10.dp
    val doughIngredientDividerTop = 5.dp
    val doughIngredientDividerWidth = 64.dp
    val doughIngredientDividerBottom = 5.dp
    val doughInstructionsTop = 22.dp
    val doughStepMinHeight = 48.dp
    val doughStepGap = 2.dp
    val doughStepNumberWidth = 28.dp
    val doughBottomExtra = 16.dp
    val doughSnackbarBottomGap = 12.dp
    val doughSheetCorner = 24.dp
    val doughSheetHorizontal = 24.dp
    val doughSheetBottom = 24.dp
    val doughTimerRingSize = 176.dp
    val doughTimerRingStroke = 10.dp
    val doughRingToControls = 20.dp
    val doughPrimaryButtonHeight = 50.dp
    val doughHistoryListMaxWidth = 720.dp
    val doughHistoryCardCorner = 14.dp
    val doughHistoryCardPadding = 16.dp
    val doughHistoryCardGap = 12.dp

    // Bookmarks and categories
    val categoryTileHeight = 62.dp
    val categoryPicture = 42.dp
    val categoryPictureCorner = 10.dp
    val categoryTilePadding = 10.dp
    val categoryTileGap = 8.dp
    val categoryTileGridGap = 12.dp
    val categoryHeadingTop = 12.dp
    val categoryHeadingChevron = 20.dp
    val categoryAddButton = 48.dp
    val categoryAddIcon = 30.dp
    val bookmarkSearchTop = 14.dp
    val bookmarkSectionTitleTop = 18.dp
    val bookmarkSectionTitleToGrid = 10.dp
    val pickerPicture = 36.dp
    val pickerPictureCorner = 9.dp
    val pickerRowHeight = 56.dp
    val pickerCheckbox = 24.dp
    val pickerSheetMaxHeight = 440.dp
    val sheetCorner = 24.dp
    val sheetButtonGap = 12.dp
    val dialogCorner = 20.dp
    val dialogFieldCorner = 12.dp
    val dialogFieldHeight = 48.dp
    val categoryMenuCorner = 14.dp
    val categoryCoverSize = 48.dp
    val categoryCoverCorner = 10.dp

    // Motion and states
    val entranceOffset = 24.dp
    val loadingSize = 36.dp
    val loadingStrokeWidth = 3.dp
    val placeholderHorizontal = 32.dp
    val placeholderGap = 10.dp

    // Recipe and made-ingredient pages
    val recipeHeaderHeight = 340.dp
    val recipeHeaderCorner = 30.dp
    val recipeHeaderTitleInset = 18.dp
    val recipeHeaderTitleBottom = 14.dp
    val recipeHeaderFadeHeight = 180.dp
    val recipeStatusBarFadeDistance = 40.dp
    val recipeGlassTop = 10.dp
    val recipeGlassHorizontal = 16.dp
    val recipeGlassHeight = 46.dp
    val recipeGlassMinWidth = 108.dp
    val recipeGlassBlur = 18.dp
    val recipeGlassShadow = 10.dp
    val recipeGlassBorder = 1.dp
    val recipeContentMaxWidth = 620.dp
    val recipeContentHorizontal = 16.dp
    val recipeContentTop = 16.dp
    val recipeBlockGap = 22.dp
    val recipeCardCorner = 14.dp
    val recipeCardPadding = 16.dp
    val recipeCardGap = 12.dp
    val recipeRowMinHeight = 46.dp
    val recipeCheckbox = 20.dp
    val recipeCheckboxCorner = 4.dp
    val recipeSubHeadingTop = 12.dp
    val recipeRowDividerAlpha = 0.45f
    val recipeStatsValueHeight = 36.dp
    val recipeStatsDividerTop = 14.dp
    val recipeSliderLabelGap = 2.dp
    val recipeSliderExtraInset = 4.dp
    val recipePillsTop = 16.dp
    val recipeModePillHeight = 48.dp
    val recipeModeGap = 12.dp
    val recipeStepGap = 12.dp
    val recipeStepNumberWidth = 26.dp
    val recipeGridGapVertical = 16.dp
    val recipeNoteFieldMinLines = 3
}

object LuxShapes {
    val hero = RoundedCornerShape(12.dp)
    val card = RoundedCornerShape(9.dp)
    val pill = CircleShape
    val bottomBar = RoundedCornerShape(topStart = LuxDimens.bottomBarCorner, topEnd = LuxDimens.bottomBarCorner)
}
