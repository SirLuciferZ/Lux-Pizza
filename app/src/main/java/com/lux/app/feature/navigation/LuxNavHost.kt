package com.lux.app.feature.navigation

import android.content.Context
import android.net.Uri
import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lux.app.R
import com.lux.app.core.locale.LocalLuxLanguage
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.theme.LocalHazeState
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.feature.bookmarks.AllCategoriesRoute
import com.lux.app.feature.bookmarks.BookmarksRoute
import com.lux.app.feature.bookmarks.CategoryPickerHost
import com.lux.app.feature.bookmarks.CategoryPickerViewModel
import com.lux.app.feature.bookmarks.CategoryRoute
import com.lux.app.feature.bookmarks.LocalCategoryPicker
import com.lux.app.feature.bookmarks.PickerRequest
import com.lux.app.feature.bookmarks.PickerSnackbarHost
import com.lux.app.feature.components.prettifySectionId
import com.lux.app.feature.doughmaker.DoughHistoryRoute
import com.lux.app.feature.doughmaker.DoughMakerRoute
import com.lux.app.feature.education.AllVideosRoute
import com.lux.app.feature.education.ArticlesRoute
import com.lux.app.feature.education.EducationRoute
import com.lux.app.feature.education.LessonRoute
import com.lux.app.feature.home.HomeRoute
import com.lux.app.feature.menu.HistoryRoute
import com.lux.app.feature.menu.MenuItems
import com.lux.app.feature.menu.MenuRoute
import com.lux.app.feature.menu.MyRecipesRoute
import com.lux.app.feature.newrecipe.NewRecipeRoute
import com.lux.app.feature.onboarding.OnboardingScreen
import com.lux.app.feature.onboarding.OnboardingViewModel
import com.lux.app.feature.placeholder.PlaceholderScreen
import com.lux.app.feature.profile.ProfileViewModel
import com.lux.app.feature.recipe.RecipeDetailRoute
import com.lux.app.feature.recipe.RecipeListKind
import com.lux.app.feature.recipe.RecipeListRoute
import com.lux.app.feature.recipes.RecipesRoute
import com.lux.app.feature.redesign.AllRecipesChip
import com.lux.app.feature.section.AllRecipesRoute
import com.lux.app.feature.section.SectionRoute
import com.lux.app.feature.settings.SettingsRoute
import com.lux.app.timer.DoughStepOpener
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

/** Routes that live inside each tab graph. */
object LuxRoutes {
    const val RECIPE = "recipe/{recipeId}"
    const val RELATED = "recipe/{recipeId}/related"
    const val SECTION = "section?sectionId={sectionId}&chip={chip}&query={query}"
    const val HISTORY = "history"
    const val DOUGH_MAKER = "dough_maker"
    const val DOUGH_HISTORY = "dough_maker/history"
    const val SETTINGS = "settings"
    const val MENU_ITEM = "menu_item/{itemId}"
    const val BOOKMARKS_CATEGORIES = "bookmarks/categories"
    const val BOOKMARKS_CATEGORY = "bookmarks/category/{categoryId}"
    const val NEW_RECIPE = "new_recipe"
    const val MY_RECIPES = "my_recipes"
    const val EDIT_RECIPE = "edit_recipe/{recipeId}"
    const val LESSON = "lesson/{lessonId}"
    const val ALL_VIDEOS = "learn/videos"
    const val ARTICLES = "learn/articles"

    fun lesson(lessonId: String): String = "lesson/${Uri.encode(lessonId)}"

    fun recipe(recipeId: String): String = "recipe/${Uri.encode(recipeId)}"

    fun related(recipeId: String): String =
        "recipe/${Uri.encode(recipeId)}/related"

    fun bookmarksCategory(categoryId: String): String =
        "bookmarks/category/${Uri.encode(categoryId)}"

    fun section(sectionId: String?, chip: String? = null, query: String? = null): String {
        val params = buildList {
            if (!sectionId.isNullOrBlank()) add("sectionId=${Uri.encode(sectionId)}")
            if (!chip.isNullOrBlank()) add("chip=${Uri.encode(chip)}")
            if (!query.isNullOrBlank()) add("query=${Uri.encode(query)}")
        }
        return if (params.isEmpty()) "section" else "section?${params.joinToString("&")}"
    }

    fun menuItem(itemId: String): String = "menu_item/${Uri.encode(itemId)}"

    fun editRecipe(recipeId: String): String = "edit_recipe/${Uri.encode(recipeId)}"
}

@Composable
fun LuxApp(stepOpener: DoughStepOpener) {
    val profileViewModel: ProfileViewModel = hiltViewModel()
    val profile by profileViewModel.profile.collectAsStateWithLifecycle()
    val current = profile
    if (current == null) {
        Box(modifier = Modifier.fillMaxSize().background(LuxTheme.colors.background))
        return
    }
    if (!current.onboardingDone) {
        val onboardingViewModel: OnboardingViewModel = hiltViewModel()
        OnboardingScreen(viewModel = onboardingViewModel)
        return
    }
    LuxAppContent(stepOpener)
}

@Composable
private fun LuxAppContent(stepOpener: DoughStepOpener) {
    val controller = rememberNavController()
    val backStackEntry by controller.currentBackStackEntryAsState()
    val routeInfo = backStackEntry?.destination?.routeInfo()
    val selectedTab = routeInfo?.tab ?: TopLevelTab.HOME
    val animationsEnabled = rememberAnimationsEnabled()
    val pendingDoughStep by stepOpener.requestedStep.collectAsStateWithLifecycle()
    val currentRoute = backStackEntry?.destination?.route

    // A tapped alarm notification opens its step in Dough Maker and keeps the Menus tab selected.
    LaunchedEffect(pendingDoughStep, currentRoute) {
        if (pendingDoughStep == null || currentRoute == LuxRoutes.DOUGH_MAKER) return@LaunchedEffect
        if (routeInfo?.tab == TopLevelTab.MENUS) {
            controller.navigate(LuxRoutes.DOUGH_MAKER) {
                launchSingleTop = true
                popUpTo(LuxRoutes.DOUGH_MAKER) { inclusive = false }
            }
        } else {
            controller.navigate(TopLevelTab.MENUS.graphRoute) { launchSingleTop = true }
            controller.navigate(LuxRoutes.DOUGH_MAKER) { launchSingleTop = true }
        }
    }

    val chrome = remember { BottomChromeState() }
    val hazeState = rememberHazeState()
    val scrollToTop = remember { ScrollToTopRequests() }
    val searchRequests = remember { SearchRequests() }
    val overlayBlockers = remember { OverlayBlockers() }

    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val keyboardVisible = imeBottom > 0.dp

    // Category picker: opened by a long-press on any save icon or card, lives above every page.
    val pickerViewModel: CategoryPickerViewModel = hiltViewModel()
    var pickerRequest by remember { mutableStateOf<PickerRequest?>(null) }

    // A saved dough opened from Bookmarks opens Dough Maker. Dough Maker lives in the Menus
    // tab, so that tab is selected while it is open. Back pops Dough Maker and returns to the
    // page it was opened from (Bookmarks, a category page, or the Menus root).
    val openDough: () -> Unit = {
        controller.navigate(LuxRoutes.DOUGH_MAKER) { launchSingleTop = true }
    }
    val leaveDoughMaker: () -> Unit = { controller.popBackStack() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LuxTheme.colors.background),
    ) {
        CompositionLocalProvider(
            LocalCategoryPicker provides { request -> pickerRequest = request },
            LocalHazeState provides hazeState,
            LocalOverlayBlockers provides overlayBlockers,
        ) {
            val swipeEnabled = routeInfo?.isMainPage == true && !keyboardVisible && !overlayBlockers.anyOpen
            val swipeRtl = LocalLuxLanguage.current.isRtl
            val swipeModifier = rememberTabSwipeModifier(enabled = swipeEnabled) { swipeLeft ->
                val target = tabAfterSwipe(selectedTab, swipeLeft, swipeRtl) ?: return@rememberTabSwipeModifier
                controller.onTabSelected(target, scrollToTop)
            }
            LuxNavHost(
                navController = controller,
                animationsEnabled = animationsEnabled,
                chrome = chrome,
                scrollToTop = scrollToTop,
                searchRequests = searchRequests,
                onOpenDough = openDough,
                onLeaveDoughMaker = leaveDoughMaker,
                modifier = Modifier.fillMaxSize().then(swipeModifier),
            )
            LuxBottomChrome(
                chrome = chrome,
                selectedTab = selectedTab,
                animationsEnabled = animationsEnabled,
                onTabSelected = { tab -> controller.onTabSelected(tab, scrollToTop) },
                modifier = Modifier.align(Alignment.BottomCenter),
                keyboardVisible = keyboardVisible,
            )
        }
        pickerRequest?.let { request ->
            CategoryPickerHost(
                request = request,
                viewModel = pickerViewModel,
                onDismiss = { pickerRequest = null },
            )
        }
        PickerSnackbarHost(
            viewModel = pickerViewModel,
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

@Composable
fun LuxNavHost(
    navController: NavHostController,
    animationsEnabled: Boolean,
    chrome: BottomChromeState,
    scrollToTop: ScrollToTopRequests,
    searchRequests: SearchRequests,
    onOpenDough: () -> Unit,
    onLeaveDoughMaker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rtl = LocalLuxLanguage.current.isRtl
    NavHost(
        navController = navController,
        startDestination = TopLevelTab.HOME.graphRoute,
        modifier = modifier,
        enterTransition = {
            if (!animationsEnabled) return@NavHost EnterTransition.None
            val direction = forwardDirection(initialState, targetState, rtl)
            slideInHorizontally(
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
            ) { width -> width * direction } +
                fadeIn(animationSpec = tween(durationMillis = 220, delayMillis = 30))
        },
        exitTransition = {
            if (!animationsEnabled) return@NavHost ExitTransition.None
            val direction = forwardDirection(initialState, targetState, rtl)
            slideOutHorizontally(
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
            ) { width -> -width * direction } +
                fadeOut(animationSpec = tween(durationMillis = 180))
        },
        popEnterTransition = {
            if (!animationsEnabled) return@NavHost EnterTransition.None
            val direction = popDirection(initialState, targetState, rtl)
            slideInHorizontally(
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
            ) { width -> width * direction } +
                fadeIn(animationSpec = tween(durationMillis = 220, delayMillis = 30))
        },
        popExitTransition = {
            if (!animationsEnabled) return@NavHost ExitTransition.None
            val direction = popDirection(initialState, targetState, rtl)
            slideOutHorizontally(
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
            ) { width -> -width * direction } +
                fadeOut(animationSpec = tween(durationMillis = 180))
        },
    ) {
        navigation(
            route = TopLevelTab.HOME.graphRoute,
            startDestination = TopLevelTab.HOME.startRoute,
        ) {
            composable(TopLevelTab.HOME.startRoute) {
                HomeRoute(
                    onRecipeClick = { recipeId ->
                        navController.navigate(LuxRoutes.recipe(recipeId))
                    },
                    onSectionMore = { sectionId ->
                        navController.navigate(LuxRoutes.section(sectionId))
                    },
                    onLessonClick = { lessonId -> navController.navigate(LuxRoutes.lesson(lessonId)) },
                    onOpenDough = onOpenDough,
                    onSeeAllRecipes = { query ->
                        navController.navigate(LuxRoutes.section(null, null, query))
                    },
                    onSeeAllLearn = { query ->
                        navController.navigateToTab(TopLevelTab.EDUCATION)
                        searchRequests.request(TopLevelTab.EDUCATION, query)
                    },
                    onSeeAllSaved = { query ->
                        navController.navigateToTab(TopLevelTab.BOOKMARKS)
                        searchRequests.request(TopLevelTab.BOOKMARKS, query)
                    },
                    scrollToTop = scrollToTop,
                )
            }
            sectionDestination(navController, chrome)
            recipeDestination(navController, chrome)
            lessonDestination(navController, chrome, onOpenDough)
        }

        navigation(
            route = TopLevelTab.RECIPES.graphRoute,
            startDestination = TopLevelTab.RECIPES.startRoute,
        ) {
            composable(TopLevelTab.RECIPES.startRoute) {
                RecipesRoute(
                    onBack = { navController.navigateToTab(TopLevelTab.HOME) },
                    onRecipeClick = { recipeId ->
                        navController.navigate(LuxRoutes.recipe(recipeId))
                    },
                    onSectionMore = { sectionId ->
                        navController.navigate(LuxRoutes.section(sectionId))
                    },
                    onAllRecipes = { chip ->
                        navController.navigate(LuxRoutes.section(null, chip?.name))
                    },
                    onSeeAllResults = { query ->
                        navController.navigate(LuxRoutes.section(null, null, query))
                    },
                    scrollToTop = scrollToTop,
                )
            }
            sectionDestination(navController, chrome)
            recipeDestination(navController, chrome)
        }

        navigation(
            route = TopLevelTab.MENUS.graphRoute,
            startDestination = TopLevelTab.MENUS.startRoute,
        ) {
            composable(TopLevelTab.MENUS.startRoute) {
                HazeSource {
                MenuRoute(
                    onBack = { navController.navigateToTab(TopLevelTab.HOME) },
                    onMenuItemClick = { route -> navController.navigate(route) },
                    scrollToTop = scrollToTop,
                )
                            }}
            composable(LuxRoutes.HISTORY) {
                HazeSource {
                HistoryRoute(
                    onBack = { navController.popBackStack() },
                    onRecipeClick = { recipeId ->
                        navController.navigate(LuxRoutes.recipe(recipeId))
                    },
                    onSeeAllResults = { query ->
                        navController.navigate(LuxRoutes.section(null, null, query))
                    },
                    chrome = chrome,
                )
                            }}
            composable(LuxRoutes.DOUGH_MAKER) {
                HazeSource {
                DoughMakerRoute(
                    onBack = onLeaveDoughMaker,
                    onHistory = { navController.navigate(LuxRoutes.DOUGH_HISTORY) },
                    chrome = chrome,
                )
                            }}
            composable(LuxRoutes.DOUGH_HISTORY) {
                HazeSource {
                DoughHistoryRoute(
                    onBack = { navController.popBackStack() },
                    chrome = chrome,
                )
                            }}
            composable(LuxRoutes.SETTINGS) {
                HazeSource {
                SettingsRoute(
                    onBack = { navController.popBackStack() },
                    chrome = chrome,
                )
                            }}
            composable(LuxRoutes.NEW_RECIPE) {
                HazeSource {
                NewRecipeRoute(
                    onBack = { navController.popBackStack() },
                    onSaved = { recipeId ->
                        navController.navigate(LuxRoutes.recipe(recipeId)) {
                            popUpTo(LuxRoutes.NEW_RECIPE) { inclusive = true }
                        }
                    },
                    chrome = chrome,
                )
                            }}
            composable(LuxRoutes.MY_RECIPES) {
                HazeSource {
                MyRecipesRoute(
                    onBack = { navController.popBackStack() },
                    onRecipeClick = { recipeId ->
                        navController.navigate(LuxRoutes.recipe(recipeId))
                    },
                    onEditRecipe = { recipeId ->
                        navController.navigate(LuxRoutes.editRecipe(recipeId))
                    },
                    onSeeAllResults = { query ->
                        navController.navigate(LuxRoutes.section(null, null, query))
                    },
                    chrome = chrome,
                )
                            }}
            composable(
                route = LuxRoutes.MENU_ITEM,
                arguments = listOf(navArgument("itemId") { type = NavType.StringType }),
            ) {
                entry ->
                HazeSource {
                val itemId = entry.arguments?.getString("itemId").orEmpty()
                val item = MenuItems.find(itemId)
                val title = if (item != null) {
                    stringResource(item.titleRes)
                } else {
                    prettifySectionId(itemId)
                }
                PlaceholderScreen(
                    title = title,
                    subtitle = stringResource(R.string.menu_placeholder_body),
                    onBack = { navController.popBackStack() },
                )
                            }}
            recipeDestination(navController, chrome)
        }

        navigation(
            route = TopLevelTab.BOOKMARKS.graphRoute,
            startDestination = TopLevelTab.BOOKMARKS.startRoute,
        ) {
            composable(TopLevelTab.BOOKMARKS.startRoute) {
                BookmarksRoute(
                    searchRequests = searchRequests,
                    onBack = { navController.navigateToTab(TopLevelTab.HOME) },
                    onOpenAllCategories = {
                        navController.navigate(LuxRoutes.BOOKMARKS_CATEGORIES)
                    },
                    onOpenCategory = { categoryId ->
                        navController.navigate(LuxRoutes.bookmarksCategory(categoryId))
                    },
                    onRecipeClick = { recipeId ->
                        navController.navigate(LuxRoutes.recipe(recipeId))
                    },
                    onOpenDough = onOpenDough,
                    onOpenLesson = { lessonId -> navController.navigate(LuxRoutes.lesson(lessonId)) },
                )
            }
            composable(LuxRoutes.BOOKMARKS_CATEGORIES) {
                AllCategoriesRoute(
                    onBack = { navController.popBackStack() },
                    onOpenCategory = { categoryId ->
                        navController.navigate(LuxRoutes.bookmarksCategory(categoryId))
                    },
                )
            }
            composable(
                route = LuxRoutes.BOOKMARKS_CATEGORY,
                arguments = listOf(navArgument("categoryId") { type = NavType.StringType }),
            ) {
                HazeSource {
                CategoryRoute(
                    onBack = { navController.popBackStack() },
                    onRecipeClick = { recipeId ->
                        navController.navigate(LuxRoutes.recipe(recipeId))
                    },
                    onOpenDough = onOpenDough,
                    onOpenLesson = { lessonId -> navController.navigate(LuxRoutes.lesson(lessonId)) },
                    chrome = chrome,
                )
                            }}
            recipeDestination(navController, chrome)
            lessonDestination(navController, chrome, onOpenDough)
        }

        navigation(
            route = TopLevelTab.EDUCATION.graphRoute,
            startDestination = TopLevelTab.EDUCATION.startRoute,
        ) {
            composable(TopLevelTab.EDUCATION.startRoute) {
                EducationRoute(
                    searchRequests = searchRequests,
                    onBack = { navController.navigateToTab(TopLevelTab.HOME) },
                    onLessonClick = { lessonId -> navController.navigate(LuxRoutes.lesson(lessonId)) },
                    onOpenVideos = { navController.navigate(LuxRoutes.ALL_VIDEOS) },
                    onOpenArticles = { navController.navigate(LuxRoutes.ARTICLES) },
                    chrome = chrome,
                    scrollToTop = scrollToTop,
                )
            }
            composable(LuxRoutes.ALL_VIDEOS) {
                AllVideosRoute(
                    onBack = { navController.popBackStack() },
                    onLessonClick = { lessonId -> navController.navigate(LuxRoutes.lesson(lessonId)) },
                    chrome = chrome,
                )
            }
            composable(LuxRoutes.ARTICLES) {
                ArticlesRoute(
                    onBack = { navController.popBackStack() },
                    onLessonClick = { lessonId -> navController.navigate(LuxRoutes.lesson(lessonId)) },
                    chrome = chrome,
                )
            }
            lessonDestination(navController, chrome, onOpenDough)
        }
    }
}


/** Marks an old-style screen as a Haze source so the shared bottom bar blurs it. */
@Composable
private fun HazeSource(content: @Composable () -> Unit) {
    val hazeState = LocalHazeState.current
    if (hazeState != null) {
        Box(modifier = Modifier.fillMaxSize().hazeSource(hazeState)) {
            content()
        }
    } else {
        content()
    }
}

private fun NavGraphBuilder.lessonDestination(
    navController: NavHostController,
    chrome: BottomChromeState,
    onOpenDough: () -> Unit,
) {
    composable(
        route = LuxRoutes.LESSON,
        arguments = listOf(navArgument("lessonId") { type = NavType.StringType }),
    ) {
        LessonRoute(
            onBack = { navController.popBackStack() },
            // "Up next" replaces the page, so Back leaves the lessons.
            onLessonClick = { lessonId ->
                navController.navigate(LuxRoutes.lesson(lessonId)) {
                    popUpTo(LuxRoutes.LESSON) { inclusive = true }
                }
            },
            onOpenDough = onOpenDough,
            onOpenArticles = { navController.navigate(LuxRoutes.ARTICLES) },
            chrome = chrome,
        )
    }
}

/** One reusable section page. It lives in the tab graph that opened it, so back returns there. */
private fun NavGraphBuilder.sectionDestination(
    navController: NavHostController,
    chrome: BottomChromeState,
) {
    composable(
        route = LuxRoutes.SECTION,
        arguments = listOf(
            navArgument("sectionId") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            },
            navArgument("chip") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            },
            navArgument("query") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            },
        ),
    ) { entry ->
        val sectionId = entry.arguments?.getString("sectionId")?.takeIf { it.isNotBlank() }
        if (sectionId == null) {
            val chip = entry.arguments?.getString("chip")
                ?.let { name -> AllRecipesChip.entries.firstOrNull { it.name == name } }
            val initialQuery = entry.arguments?.getString("query").orEmpty()
            AllRecipesRoute(
                onBack = { navController.popBackStack() },
                onRecipeClick = { recipeId ->
                    navController.navigate(LuxRoutes.recipe(recipeId))
                },
                initialChip = chip,
                initialQuery = initialQuery,
            )
        } else {
            HazeSource {
                SectionRoute(
                    onBack = { navController.popBackStack() },
                    onRecipeClick = { recipeId ->
                        navController.navigate(LuxRoutes.recipe(recipeId))
                    },
                    onSeeAllResults = { query ->
                        navController.navigate(LuxRoutes.section(null, null, query))
                    },
                    chrome = chrome,
                )
            }
        }
    }
}

private fun NavGraphBuilder.recipeDestination(
    navController: NavHostController,
    chrome: BottomChromeState,
) {
    composable(
        route = LuxRoutes.RECIPE,
        arguments = listOf(navArgument("recipeId") { type = NavType.StringType }),
    ) {
                entry ->
                HazeSource {
        val recipeId = entry.arguments?.getString("recipeId").orEmpty()
        RecipeDetailRoute(
            onBack = { navController.popBackStack() },
            // No launchSingleTop: each tap opens a new page with its own recipe id, so
            // back returns to the recipe that was open before.
            onOpenRecipe = { id ->
                navController.navigate(LuxRoutes.recipe(id))
            },
            onOpenRecipes = { navController.navigateToTab(TopLevelTab.RECIPES) },
            onOpenRelated = { navController.navigate(LuxRoutes.related(recipeId)) },
            onEditRecipe = { id ->
                navController.navigate(LuxRoutes.editRecipe(id))
            },
            chrome = chrome,
        )
                    }}
    composable(
        route = LuxRoutes.EDIT_RECIPE,
        arguments = listOf(navArgument("recipeId") { type = NavType.StringType }),
    ) {
                HazeSource {
        NewRecipeRoute(
            onBack = { navController.popBackStack() },
            onSaved = { navController.popBackStack() },
            chrome = chrome,
        )
                    }}
    composable(
        route = LuxRoutes.RELATED,
        arguments = listOf(navArgument("recipeId") { type = NavType.StringType }),
    ) {
                HazeSource {
        RecipeListRoute(
            kind = RecipeListKind.RELATED,
            onBack = { navController.popBackStack() },
            onRecipeClick = { recipeId ->
                navController.navigate(LuxRoutes.recipe(recipeId))
            },
            onSeeAllResults = { query ->
                navController.navigate(LuxRoutes.section(null, null, query))
            },
            chrome = chrome,
        )
                    }}
}

private fun NavHostController.navigateToTab(tab: TopLevelTab) {
    navigate(tab.graphRoute) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * A tap on a bottom tab:
 * - another tab: switch to it and keep its open sub-page and scroll position;
 * - the current tab on a sub-page: go back to the tab root;
 * - the current tab on its root: ask the root to scroll to the top.
 */
private fun NavHostController.onTabSelected(
    tab: TopLevelTab,
    scrollToTop: ScrollToTopRequests,
) {
    val currentEntry: NavBackStackEntry? = currentBackStackEntry
    val currentTab = currentEntry?.destination?.owningTab()
    if (currentTab == tab) {
        if (currentEntry.destination.route == tab.startRoute) {
            scrollToTop.request(tab)
        } else if (!popBackStack(tab.startRoute, inclusive = false)) {
            navigateToTab(tab)
        }
    } else {
        navigateToTab(tab)
    }
}

/**
 * Slide direction of a forward navigation: +1 enters from the right, -1 from the left. A tab
 * switch follows the bottom-bar order (the next tab enters from the side it sits on); in Persian
 * ([rtl]) the bar is mirrored, so the direction flips and the page follows the finger.
 */
internal fun forwardDirection(
    initial: NavBackStackEntry,
    target: NavBackStackEntry,
    rtl: Boolean,
): Int {
    val initialTab = initial.destination.owningTab()
    val targetTab = target.destination.owningTab()
    val direction = if (initialTab != null && targetTab != null && initialTab != targetTab) {
        if (targetTab.ordinal > initialTab.ordinal) 1 else -1
    } else {
        1
    }
    return if (rtl) -direction else direction
}

/** Slide direction of a back navigation; the opposite of [forwardDirection], mirrored in Persian. */
internal fun popDirection(
    initial: NavBackStackEntry,
    target: NavBackStackEntry,
    rtl: Boolean,
): Int {
    val initialTab = initial.destination.owningTab()
    val targetTab = target.destination.owningTab()
    val direction = if (initialTab != null && targetTab != null && initialTab != targetTab) {
        if (targetTab.ordinal > initialTab.ordinal) 1 else -1
    } else {
        -1
    }
    return if (rtl) -direction else direction
}
