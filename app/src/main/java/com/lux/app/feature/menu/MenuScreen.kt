package com.lux.app.feature.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.lux.app.R
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.theme.RedesignDimens
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.core.designsystem.theme.RedesignType
import com.lux.app.domain.dough.DoughConfig
import com.lux.app.domain.dough.DoughUnits
import com.lux.app.domain.model.PizzaSizeUnit
import com.lux.app.domain.model.UserProfile
import com.lux.app.feature.doughmaker.DoughFormat
import com.lux.app.feature.navigation.LuxRoutes
import com.lux.app.feature.navigation.ScrollToTopEffect
import com.lux.app.feature.navigation.ScrollToTopRequests
import com.lux.app.feature.navigation.TopLevelTab
import com.lux.app.feature.profile.EditProfileSheet
import com.lux.app.feature.profile.ProfileAvatar
import com.lux.app.feature.profile.ProfileViewModel
import com.lux.app.feature.redesign.ProfileAvatarMenu
import com.lux.app.feature.redesign.RedesignBackButton
import com.lux.app.feature.redesign.RedesignFooter
import com.lux.app.feature.redesign.RedesignGlassButton
import com.lux.app.feature.redesign.RedesignIconCircle
import com.lux.app.feature.redesign.RedesignPinnedScaffold
import com.lux.app.feature.redesign.RedesignRedHeader
import com.lux.app.feature.redesign.glassGradient
import com.lux.app.feature.redesign.glassSurface
import com.lux.app.feature.redesign.headerTopPadding
import kotlin.math.roundToInt
import com.lux.app.core.locale.mirrorInRtl

@Composable
fun MenuRoute(
    onBack: () -> Unit,
    onMenuItemClick: (String) -> Unit,
    scrollToTop: ScrollToTopRequests,
    modifier: Modifier = Modifier,
    viewModel: MenuViewModel = hiltViewModel(),
    profileViewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val profile by profileViewModel.profile.collectAsStateWithLifecycle()
    MenuScreen(
        state = state,
        avatarPath = profile?.picturePath,
        profile = profile,
        profileViewModel = profileViewModel,
        onBack = onBack,
        onItemClick = onMenuItemClick,
        scrollToTop = scrollToTop,
        modifier = modifier,
    )
}

/**
 * Menu tab root: red header with back and avatar, then the Dough maker tile, History and
 * My recipes tiles, New recipe, Settings and the footer. The header scrolls with the page;
 * the back button and avatar stay pinned as glass.
 */
@Composable
fun MenuScreen(
    state: MenuUiState,
    avatarPath: String?,
    profile: UserProfile?,
    profileViewModel: ProfileViewModel,
    onBack: () -> Unit,
    onItemClick: (String) -> Unit,
    scrollToTop: ScrollToTopRequests,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    val animationsEnabled = rememberAnimationsEnabled()
    val scrollState = rememberScrollState()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = RedesignDimens.bottomBarHeight +
        RedesignDimens.bottomBarBottom +
        navBottom +
        RedesignDimens.bottomClearanceExtra
    val topPadding = headerTopPadding()
    var editProfileOpen by rememberSaveable { mutableStateOf(false) }
    var avatarMenuOpen by remember { mutableStateOf(false) }
    var avatarBounds by remember { mutableStateOf<Rect?>(null) }
    val openAvatarMenu: (Rect) -> Unit = { bounds ->
        avatarBounds = bounds
        avatarMenuOpen = true
    }

    ScrollToTopEffect(scrollToTop, TopLevelTab.MENUS, animationsEnabled) { animated ->
        if (animated) scrollState.animateScrollTo(0) else scrollState.scrollTo(0)
    }

    Box(modifier = modifier.background(colors.background)) {
    RedesignPinnedScaffold(
        scrollOffsetPx = { scrollState.value.toFloat() },
        buttonTop = topPadding,
        modifier = Modifier.fillMaxSize(),
        pinned = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RedesignGlassButton(
                    onClick = onBack,
                    contentDescription = stringResource(R.string.cd_back),
                    size = 40.dp,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp).mirrorInRtl(),
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                PinnedAvatar(avatarPath, onClick = openAvatarMenu)
            }
        },
    ) { progress ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState),
        ) {
            RedesignRedHeader(
                title = stringResource(R.string.redesign_menu_title),
                subtitle = stringResource(R.string.redesign_menu_subtitle),
                progress = progress,
                left = { RedesignBackButton(onClick = onBack) },
                right = {
                    HeaderAvatar(avatarPath, onClick = openAvatarMenu)
                },
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = RedesignDimens.pageHorizontal)
                    .padding(top = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DoughMakerTile(
                    config = state.doughConfig,
                    sizeUnit = state.pizzaSizeUnit,
                    onClick = { onItemClick(LuxRoutes.DOUGH_MAKER) },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SmallTile(
                        title = stringResource(R.string.menu_history),
                        subtitle = stringResource(R.string.redesign_menu_history_sub),
                        onClick = { onItemClick(LuxRoutes.HISTORY) },
                        modifier = Modifier.weight(1f),
                    ) {
                        RedesignIconCircle(icon = Icons.Rounded.History)
                    }
                    SmallTile(
                        title = stringResource(R.string.redesign_menu_my_recipes),
                        subtitle = stringResource(R.string.redesign_menu_my_recipes_sub),
                        onClick = { onItemClick(LuxRoutes.MY_RECIPES) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(RedesignTheme.colors.dark),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_tab_recipes),
                                contentDescription = null,
                                tint = RedesignTheme.colors.onDark,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
                NewRecipeTile(onClick = { onItemClick(LuxRoutes.NEW_RECIPE) })
                SettingsTile(onClick = { onItemClick(LuxRoutes.SETTINGS) })
            }
            RedesignFooter(modifier = Modifier.padding(top = 24.dp))
            Spacer(modifier = Modifier.height(bottomClearance))
        }
    }
        if (avatarMenuOpen) {
            ProfileAvatarMenu(
                anchorBounds = avatarBounds,
                onDismiss = { avatarMenuOpen = false },
                onEditPfp = {
                    avatarMenuOpen = false
                    editProfileOpen = true
                },
            )
        }
        if (editProfileOpen && profile != null) {
            EditProfileSheet(
                profile = profile,
                viewModel = profileViewModel,
                onDismiss = { editProfileOpen = false },
            )
        }
    }
}

@Composable
private fun HeaderAvatar(
    avatarPath: String?,
    onClick: (Rect) -> Unit,
) {
    var bounds by remember { mutableStateOf(Rect.Zero) }
    ProfileAvatar(
        picturePath = avatarPath,
        size = 40.dp,
        modifier = Modifier
            .onGloballyPositioned { bounds = it.boundsInWindow() }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = { onClick(bounds) },
            ),
    )
}

@Composable
private fun PinnedAvatar(
    avatarPath: String?,
    onClick: (Rect) -> Unit,
) {
    val shape = CircleShape
    var bounds by remember { mutableStateOf(Rect.Zero) }
    Box(
        modifier = Modifier
            .size(40.dp)
            .glassSurface(shape)
            .background(glassGradient())
            .border(1.dp, Color.White.copy(alpha = 0.40f), shape)
            .clip(shape)
            .onGloballyPositioned { bounds = it.boundsInWindow() }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = { onClick(bounds) },
            ),
    ) {
        ProfileAvatar(
            picturePath = avatarPath,
            size = 40.dp,
        )
    }
}

@Composable
private fun DoughMakerTile(
    config: DoughConfig,
    sizeUnit: PizzaSizeUnit,
    onClick: () -> Unit,
) {
    val colors = RedesignTheme.colors
    val context = LocalContext.current
    val shape = RoundedCornerShape(24.dp)
    val imageModel = remember(context) {
        ImageRequest.Builder(context)
            .data("file:///android_asset/images/hero_margherita.webp")
            .build()
    }
    val countLabel = if (config.count == 1) {
        stringResource(R.string.redesign_menu_pizzas_one)
    } else {
        stringResource(R.string.redesign_menu_pizzas, config.count)
    }
    val sizeLabel = if (sizeUnit == PizzaSizeUnit.INCH) {
        stringResource(R.string.redesign_menu_size_in, config.sizeInches)
    } else {
        stringResource(
            R.string.redesign_menu_size_cm,
            DoughUnits.inchesToCentimeters(config.sizeInches).roundToInt(),
        )
    }
    val values = stringResource(
        R.string.redesign_menu_dough_values,
        countLabel,
        sizeLabel,
        DoughFormat.formatHydrationPercent(config.hydrationTenths),
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 190.dp)
            .clip(shape)
            .background(colors.card)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        AsyncImage(
            model = imageModel,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        0f to Color(0xFF171213).copy(alpha = 0.94f),
                        0.42f to Color(0xFF171213).copy(alpha = 0.62f),
                        0.78f to Color(0xFF171213).copy(alpha = 0.10f),
                        1f to Color.Transparent,
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 84.dp, bottom = 14.dp),
        ) {
            Text(
                text = stringResource(R.string.redesign_menu_dough_maker_title),
                style = RedesignType.bigPickTitle,
                color = Color.White,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = values,
                style = RedesignType.subtitle,
                color = colors.onRedMuted,
                maxLines = 2,
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp)
                .size(52.dp)
                .clip(CircleShape)
                .background(colors.light),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = colors.onLight,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun SmallTile(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
) {
    val colors = RedesignTheme.colors
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = modifier
            .heightIn(min = 150.dp)
            .clip(shape)
            .background(colors.card)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        icon()
        Column {
            Text(
                text = title,
                style = RedesignType.tileTitle,
                color = colors.title,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = RedesignType.tileSub,
                color = colors.gray,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun NewRecipeTile(onClick: () -> Unit) {
    val colors = RedesignTheme.colors
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 130.dp)
            .clip(shape)
            .background(colors.light)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        RedesignIconCircle(icon = Icons.Rounded.Add)
        Column {
            Text(
                text = stringResource(R.string.redesign_menu_new_recipe),
                style = RedesignType.tileTitleBig,
                color = colors.onLight,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.redesign_menu_new_recipe_sub),
                style = RedesignType.tileSub,
                color = colors.onLight.copy(alpha = 0.78f),
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun SettingsTile(onClick: () -> Unit) {
    val colors = RedesignTheme.colors
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 120.dp)
            .clip(shape)
            .background(colors.dark)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Icon(
            imageVector = Icons.Rounded.Tune,
            contentDescription = null,
            tint = colors.onDark,
            modifier = Modifier.size(24.dp),
        )
        Column {
            Text(
                text = stringResource(R.string.menu_settings),
                style = RedesignType.tileTitle,
                color = colors.onDark,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.redesign_menu_settings_sub),
                style = RedesignType.tileSub,
                color = colors.gray,
                maxLines = 2,
            )
        }
    }
}
