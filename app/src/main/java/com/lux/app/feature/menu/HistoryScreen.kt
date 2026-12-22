package com.lux.app.feature.menu

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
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
 * History page. It uses the All Recipes layout: top bar with back, page title,
 * search bar and the recipe grid. Cards open the recipe detail page.
 */
@Composable
fun HistoryRoute(
    onBack: () -> Unit,
    onRecipeClick: (String) -> Unit,
    chrome: BottomChromeState?,
    modifier: Modifier = Modifier,
    viewModel: HistoryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SectionScreen(
        state = uiState,
        onBack = onBack,
        onRecipeClick = onRecipeClick,
        onQueryChange = viewModel::onQueryChange,
        onClearQuery = viewModel::clearQuery,
        modifier = modifier,
        titleOverride = stringResource(R.string.history_title),
        emptyTitleOverride = stringResource(R.string.history_empty_title),
        emptyBodyOverride = stringResource(R.string.history_empty_body),
        emptyIconOverride = Icons.Rounded.History,
        chrome = chrome,
    )
}
