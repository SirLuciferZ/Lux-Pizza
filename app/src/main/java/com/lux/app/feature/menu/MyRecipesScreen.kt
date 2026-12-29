package com.lux.app.feature.menu

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lux.app.R
import com.lux.app.domain.model.Recipe
import com.lux.app.feature.navigation.BottomChromeState
import com.lux.app.feature.redesign.RedesignConfirmCard
import com.lux.app.feature.redesign.recipeMeta
import com.lux.app.feature.redesign.recipeTitle
import com.lux.app.feature.section.RedesignRecipeActionSheet
import com.lux.app.feature.section.RedesignRecipeListScreen

/**
 * My recipes page: the All recipes layout with the user's own recipes only, newest first.
 * Long press opens an action sheet with Edit and Delete.
 */
@Composable
fun MyRecipesRoute(
    onBack: () -> Unit,
    onRecipeClick: (String) -> Unit,
    onEditRecipe: (String) -> Unit,
    onSeeAllResults: (String) -> Unit,
    chrome: BottomChromeState,
    modifier: Modifier = Modifier,
    viewModel: MyRecipesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var actionRecipe by remember { mutableStateOf<Recipe?>(null) }
    var deleteRecipe by remember { mutableStateOf<Recipe?>(null) }

    RedesignRecipeListScreen(
        state = uiState,
        title = stringResource(R.string.redesign_my_recipes_title),
        searchPlaceholder = stringResource(R.string.redesign_my_recipes_search),
        emptyTitle = stringResource(R.string.my_recipes_empty_title),
        emptyBody = stringResource(R.string.my_recipes_empty_body),
        emptyIcon = null,
        onBack = onBack,
        onRecipeClick = onRecipeClick,
        onQueryChange = viewModel::onQueryChange,
        onLongClick = { actionRecipe = it },
        onSeeAllResults = onSeeAllResults,
        chrome = chrome,
        modifier = modifier,
    )

    actionRecipe?.let { recipe ->
        RedesignRecipeActionSheet(
            title = recipeTitle(recipe.name, uppercase = false),
            subtitle = recipeMeta(recipe),
            deleteSubtitle = stringResource(R.string.redesign_my_recipes_delete_sub),
            onEdit = { onEditRecipe(recipe.id) },
            onDelete = { deleteRecipe = recipe },
            onDismiss = { actionRecipe = null },
        )
    }

    deleteRecipe?.let { recipe ->
        RedesignConfirmCard(
            title = stringResource(
                R.string.redesign_my_recipes_delete_title,
                recipeTitle(recipe.name, uppercase = false),
            ),
            body = stringResource(R.string.redesign_my_recipes_delete_body),
            confirmLabel = stringResource(R.string.redesign_delete_confirm),
            onConfirm = {
                viewModel.deleteRecipe(recipe.id)
                deleteRecipe = null
            },
            onDismiss = { deleteRecipe = null },
        )
    }
}
