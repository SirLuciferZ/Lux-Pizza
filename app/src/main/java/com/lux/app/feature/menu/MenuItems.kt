package com.lux.app.feature.menu

import androidx.annotation.StringRes
import com.lux.app.R
import com.lux.app.feature.navigation.LuxRoutes

/** One row on the Menu page. */
data class MenuItem(
    val id: String,
    @StringRes val titleRes: Int,
    val route: String,
)

/**
 * Menu rows. Add, remove or reorder entries here; the page and its graph follow.
 * A new placeholder item needs only a new entry and its string resource.
 */
object MenuItems {
    val all: List<MenuItem> = listOf(
        MenuItem(
            id = "dough_maker",
            titleRes = R.string.menu_dough_maker,
            route = LuxRoutes.DOUGH_MAKER,
        ),
        MenuItem(
            id = "history",
            titleRes = R.string.menu_history,
            route = LuxRoutes.HISTORY,
        ),
        MenuItem(
            id = "new_recipe",
            titleRes = R.string.menu_new_recipe,
            route = LuxRoutes.menuItem("new_recipe"),
        ),
        MenuItem(
            id = "my_recipes",
            titleRes = R.string.menu_my_recipes,
            route = LuxRoutes.menuItem("my_recipes"),
        ),
        MenuItem(
            id = "settings",
            titleRes = R.string.menu_settings,
            route = LuxRoutes.menuItem("settings"),
        ),
    )

    fun find(itemId: String): MenuItem? = all.firstOrNull { it.id == itemId }
}
