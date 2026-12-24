package com.lux.app.feature.menu

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lux.app.R
import com.lux.app.feature.navigation.BottomChromeState
import com.lux.app.feature.section.SectionScreen

/**
 * My Recipes page: the same layout as All Recipes, with the user's own recipes only,
 * newest created or edited first.
 */
@Composable
fun MyRecipesRoute(
    onBack: () -> Unit,
    onRecipeClick: (String) -> Unit,
    chrome: BottomChromeState?,
    modifier: Modifier = Modifier,
    viewModel: MyRecipesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SectionScreen(
        state = uiState,
        onBack = onBack,
        onRecipeClick = onRecipeClick,
        onQueryChange = viewModel::onQueryChange,
        onClearQuery = viewModel::clearQuery,
        modifier = modifier,
        titleOverride = stringResource(R.string.menu_my_recipes),
        emptyTitleOverride = stringResource(R.string.my_recipes_empty_title),
        emptyBodyOverride = stringResource(R.string.my_recipes_empty_body),
        chrome = chrome,
    )
}
