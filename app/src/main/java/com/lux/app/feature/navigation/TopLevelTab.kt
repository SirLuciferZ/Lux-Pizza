package com.lux.app.feature.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.navigation.NavDestination
import com.lux.app.R

enum class TopLevelTab(
    val graphRoute: String,
    val startRoute: String,
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
    /** True only for the one main page that shows the footer. No sub-page shows it. */
    val showFooter: Boolean = false,
) {
    MENUS(
        graphRoute = "menus_graph",
        startRoute = "menu",
        labelRes = R.string.tab_menus,
        iconRes = R.drawable.ic_tab_menus,
        showFooter = true,
    ),
    BOOKMARKS(
        graphRoute = "bookmarks_graph",
        startRoute = "bookmarks",
        labelRes = R.string.tab_bookmarks,
        iconRes = R.drawable.ic_tab_bookmarks,
    ),
    HOME(
        graphRoute = "home_graph",
        startRoute = "home",
        labelRes = R.string.tab_home,
        iconRes = R.drawable.ic_tab_home,
    ),
    RECIPES(
        graphRoute = "recipes_graph",
        startRoute = "recipes",
        labelRes = R.string.tab_recipes,
        iconRes = R.drawable.ic_tab_recipes,
    ),
    EDUCATION(
        graphRoute = "education_graph",
        startRoute = "education",
        labelRes = R.string.tab_education,
        iconRes = R.drawable.ic_tab_education,
    ),
}

/** What the bottom bar and the footer need to know about the current page. */
data class LuxRouteInfo(
    /** The tab that owns this page. A sub-page opened from a tab keeps that tab selected. */
    val tab: TopLevelTab,
    /** True on the start page of a tab. */
    val isMainPage: Boolean,
    /** Sub-pages always show the footer. A main page shows it only if its tab asks for it. */
    val showFooter: Boolean,
)

fun NavDestination?.owningTab(): TopLevelTab? {
    var current: NavDestination? = this
    while (current != null) {
        val destination = current
        TopLevelTab.entries.firstOrNull { it.graphRoute == destination.route }?.let { return it }
        current = destination.parent
    }
    return null
}

fun NavDestination?.routeInfo(): LuxRouteInfo? {
    val destination = this ?: return null
    val tab = destination.owningTab() ?: return null
    val isMainPage = destination.route == tab.startRoute
    return LuxRouteInfo(
        tab = tab,
        isMainPage = isMainPage,
        showFooter = isMainPage && tab.showFooter,
    )
}
