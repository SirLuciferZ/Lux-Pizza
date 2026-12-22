package com.lux.app.feature.placeholder

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lux.app.R
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.domain.model.SavedItemRef
import com.lux.app.feature.bookmarks.LocalCategoryPicker
import com.lux.app.feature.bookmarks.PickerRequest
import com.lux.app.feature.bookmarks.SaveToggleButton
import com.lux.app.feature.components.AppTopBar
import com.lux.app.feature.doughmaker.DoughBookmarkEvent
import com.lux.app.feature.doughmaker.DoughSnackbarHost
import kotlinx.coroutines.flow.collectLatest

/**
 * Simple placeholder for tabs and Menu pages that are not built yet.
 * With [onBack] the shared top bar shows the back chevron, like the All Recipes page.
 */
@Composable
fun PlaceholderScreen(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    val colors = LuxTheme.colors
    val animationsEnabled = rememberAnimationsEnabled()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                ),
            ),
    ) {
        AppTopBar(
            showBack = onBack != null,
            onBack = { onBack?.invoke() },
            animationsEnabled = animationsEnabled,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = LuxDimens.placeholderHorizontal)
                .padding(
                    bottom = LuxDimens.bottomBarHeight +
                        LuxDimens.archRise +
                        navBottom +
                        LuxDimens.bottomContentClearance,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.placeholderTitle,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(LuxDimens.placeholderGap))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.placeholderBody,
                    textAlign = TextAlign.Center,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Placeholder for the recipe detail screen, which comes in a later step.
 * It already has the save button: tap saves or removes the recipe, long-press opens the
 * category picker. Saved items show a snackbar with UNDO.
 */
@Composable
fun RecipeDetailPlaceholderRoute(
    onBack: () -> Unit,
    viewModel: RecipeDetailPlaceholderViewModel = hiltViewModel(),
) {
    val recipeName by viewModel.recipeName.collectAsStateWithLifecycle()
    val isSaved by viewModel.isSaved.collectAsStateWithLifecycle()
    val colors = LuxTheme.colors
    val animationsEnabled = rememberAnimationsEnabled()
    val picker = LocalCategoryPicker.current
    val snackbarHostState = remember { SnackbarHostState() }
    val savedMessage = stringResource(R.string.dough_saved_message)
    val removedMessage = stringResource(R.string.dough_removed_message)
    val undoLabel = stringResource(R.string.dough_undo)
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { event ->
            val result = snackbarHostState.showSnackbar(
                message = if (event is DoughBookmarkEvent.Saved) savedMessage else removedMessage,
                actionLabel = undoLabel,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undoBookmark(event.change)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                    ),
                ),
        ) {
            AppTopBar(
                showBack = true,
                onBack = onBack,
                animationsEnabled = animationsEnabled,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = LuxDimens.pageTitleHorizontal,
                        end = LuxDimens.pageTitleEnd,
                        top = LuxDimens.pageTitleTop,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = recipeName ?: stringResource(R.string.recipe_detail_placeholder_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.placeholderTitle,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                SaveToggleButton(
                    isSaved = isSaved,
                    animationsEnabled = animationsEnabled,
                    onClick = viewModel::toggleSaved,
                    onLongClick = {
                        picker(PickerRequest(SavedItemRef.recipe(viewModel.recipeId)))
                    },
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = LuxDimens.placeholderHorizontal)
                    .padding(
                        bottom = LuxDimens.bottomBarHeight +
                            LuxDimens.archRise +
                            navBottom +
                            LuxDimens.bottomContentClearance,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.recipe_detail_placeholder_body),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.placeholderBody,
                        textAlign = TextAlign.Center,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        DoughSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(
                    bottom = LuxDimens.bottomBarHeight +
                        LuxDimens.archRise +
                        LuxDimens.doughSnackbarBottomGap,
                ),
        )
    }
}
