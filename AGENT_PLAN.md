# AGENT_PLAN — LUX redesign (five screens)

Status: **Phase 2 — waiting for Lucifer's approval.** No app code has been changed yet.

## 1. Goal

Redesign five screens of the LUX Android app (Kotlin, Jetpack Compose) to match the five
mockups (390 dp wide, 2x exports):

1. **Home**
2. **Saved** (the Bookmarks tab)
3. **All categories**
4. **Recipes**
5. **All recipes**

Plus the shared **bottom bar** (floating frosted glass, icons only, never hides on scroll),
which appears on every page of the app.

Everything else stays: existing features, data, navigation, Room database, age gate,
"show alcoholic drinks" setting, Dough Maker, Learn, Settings, recipe pages, section pages.
Only the five screens get the new look; other screens keep their current UI and font and
only receive the new bottom bar.

## 2. Baseline (Phase 0 — done)

- **Machine:** device LUX (Windows 11), workspace
  `C:\Users\Lucifer\.capy\worktrees\jam_01MAT7M7XTTPZ4K483YB19FKPW` (a git worktree of
  `F:\11\PizzaApp\Buff`; the owner's folder is untouched).
- **Branch:** `feature/redesign`, fast-forwarded to the owner's **0.0.8** release
  (`7f18689 Release 0.0.8`). The owner's folder stays on `fix/reliability-data-safety`.
- **Build:** `export JAVA_HOME='D:\Apps\AndroidStudio\jbr'; export PATH="/d/Apps/AndroidStudio/jbr/bin:$PATH"; ./gradlew ...`
- **Emulator:** `emulator-5554` (Pixel 9 class, Android 17, 1280×2856, 480 dpi ≈ 426 dp wide).
  `adb` is at `C:\Users\Lucifer\AppData\Local\Android\Sdk\platform-tools\adb.exe`.
- **Installed app:** `com.lux.app` 0.0.7, signed with the LUX release key. `installDebug`
  was refused because debug builds use a different signing key. A release-signed 0.0.7 APK
  was installed over it, keeping app data.
- **Baseline checks:** `testDebugUnitTest` and `lintDebug` pass (`BUILD SUCCESSFUL`).
- **Before screenshots:** `~/.capy/work/lux-phase0/before/01-home.png` … `05-all-recipes.png`
  (the 5th is the closest existing page, Recommended, because the current app has no button
  that opens All recipes).
- **Mockups:** `~/.capy/work/lux-phase0/mockups/` (copies of the five attached PNGs; never
  committed).
- **0.0.8 facts that matter for the redesign:**
  - `RecipeKind` now has `PIZZA, FOOD, DRINK, BAKERY, DOUGH, INGREDIENT`.
  - Preloaded recipes live in `assets/preloaded/{pizza,drink,bakery,food,dough,ingredient}_recipes.json`.
    `food`, `dough` and `ingredient` are empty for now; their sections (`food`, `dough`,
    `ingredients`) exist in the configs and appear when recipes are added.
  - `recipes_seed.json` (seed version 4) holds the shared sections: `recommended`,
    `quick_bake`, `easy_options`, `weekend_favorites`; its recipes array is empty.
  - Drinks and bakery exist (6 each). The "show alcoholic drinks" setting exists and is
    already applied to every list.

## 3. Phase 1 answers (the contract)

Lucifer's answers:

1. **Debug signing:** yes — sign debug builds with the LUX release key so `installDebug`
   updates the installed app and keeps emulator data.
2. **Test data:** yes — add test bookmarks/categories on the emulator only (not in the app
   seed).
3. **Home rows:** turn on "Easy options" for Home in the seed data and keep "Weekend picks"
   too → Home rows: Quick bake, Easy options, Weekend picks.
4. **Today's picks:** top 3 hero recipes — #1 big card, #2 and #3 small cards.
5. **Home category circles:** filter the Home feed below; Pizza selected by default.
   Mapping: Pizza = `kind PIZZA`; Spicy = recipes with "spicy" in the name or spicy recipes
   (Spicy Margherita, Diavola, Calabrese); Dough = `kind DOUGH`; Bakery = `kind BAKERY`;
   Drinks = `kind DRINK`.
6. **Greeting:** show "Lucifer"; greeting changes by time of day (Good morning / Good
   afternoon / Good evening).
7. **Bell:** visual button only (no notifications screen exists).
8. **Reaching All recipes:** add a new **All recipes row** above the Drinks row on the
   Recipes page; its "All →" and "More" card open the All recipes page.
9. **Search:** filters the cards on the current screen by name (rows with no matches hide;
   empty state when nothing matches). All recipes combines search with the chips.
10. **All recipes chips:** filter by recipe type, not by "user-created": All = everything;
    Pizza = `kind PIZZA`; Dough = `kind DOUGH`; Drinks = `kind DRINK`; Bakery = `kind BAKERY`.
    App-side (preloaded) recipes of every type are included; `FOOD` and `INGREDIENT` recipes
    appear under All only.
11. **Ingredients row:** placed below the new All recipes row (see 8). The existing "Made
    ingredients" row (Fresh Mozzarella) is restyled as a normal row and stays reachable.
12. **Card meta:** follow the mockup — Home row cards show time only ("25 min"); Recipes,
    Saved and All recipes cards show "time · difficulty" ("25 min · Easy"), and "18+"
    instead of difficulty for alcoholic drinks. Time format: under 60 min → "45 min";
    exact hours → "1 h"; otherwise "1 h 10 min".
13. **Filter popup:** use the recipes filter popup Lucifer designed (pictures received:
    `B - Filter recipes@2x.png` and `B - Filter Learn@2x.png`) everywhere a filter is
    needed — Saved, All categories, Recipes, All recipes — and not on Learn. The Learn
    filter is not touched. See section 4.1 for the exact design.
14. **Saved subtitle:** real counts of all saved items and all categories, wording
    "N recipes in M categories".
15. **Saved badge:** tap removes the item from Saved; long press opens the category picker.
16. **Light mode:** background #D2CEC7, card #E7E3DC, text #171213, secondary gray #575250,
    red header stays #49111C; photo cards keep the dark fade so white titles stay readable.
17. **Footer:** keep the footer on the Menu tab, moved above the new floating bar.
18. **Other screens:** do not touch their UI; only add the new bottom bar to all pages.
19. **Libraries/fonts:** Haze (`haze` + `haze-blur`) for blur, solid dark fallback on
    Android below 12; Archivo 500/600/800/900 from Google Fonts with the OFL license.
    **Version note:** Haze **2.0.1** is used instead of 2.3.0: 2.3.0 pulls Compose 1.13.0,
    which needs compileSdk 37.1 (only android-37.0 is installed); 2.0.1 uses Compose 1.12.1
    and the same Haze 2 API.
20. **Version:** bump to **0.0.9** (versionCode 9) at the end; one commit per task on
    `feature/redesign`.

### Interpretation to confirm in this plan

- **Recipes page row order:** Recommended (230×170), Quick bake, Easy options, **All
  recipes** (new row, 150×200 cards + More card → opens All recipes), **Ingredients**
  (existing Made ingredients row, restyled), Drinks, Bakery, then any data sections
  (Food, Dough, Ingredients) when they have recipes.
- **All recipes row:** shows all visible recipes (up to 6 cards + More card), title "All
  recipes", "All →" and "More" open the All recipes page.
- **Search overlay:** tapping the glass search button opens the search field + filter button
  across the top and shows the keyboard; Android Back closes it and keeps the scroll
  position and the typed query.

## 4. Design tokens

### Colours (redesign scope)

| Token | Dark | Light |
| --- | --- | --- |
| background | #242323 | #D2CEC7 |
| red (header) | #49111C | #49111C |
| card | #3D3837 | #E7E3DC |
| dark | #171213 | #171213 |
| light | #D2CEC7 | #F7F4EF |
| gray | #ADADAD | #575250 |
| title on photo | #FFFFFF | #FFFFFF |
| meta on photo | #D2CEC7 | #D2CEC7 |
| on red | #FFFFFF | #FFFFFF |
| on light (search text, selected chip) | #171213 | #171213 |

- Photo cards keep the dark fade in both modes: transparent at 45% → #171213 at 92%.
- Bottom bar stays dark frosted glass in both modes (white 20% → #171213 28% → #171213 45%,
  1 dp white 40% border, soft top highlight and shadow). Selected circle: #D2CEC7 with
  #171213 icon; unselected icons white.
- Status bar icons: white in dark mode, dark in light mode (existing behaviour). A top
  scrim (dark in dark mode, light in light mode) fades in when content scrolls under the
  status bar so the icons stay readable over photos.

### Font — Archivo (bundled)

- `res/font/archivo_medium.ttf` (500), `archivo_semibold.ttf` (600),
  `archivo_extrabold.ttf` (800), `archivo_black.ttf` (900); `assets/fonts/Archivo-OFL.txt`.
- Styles: page title 40/900 letterSpacing −1; section title 22/800; big pick title 32/900;
  small pick title 19/800; standard card title 17/800; meta 12/600; subtitle 13/600;
  "All →" / "Newest" 13/600 gray; search text 15/500; chips 13/800; category labels 12/600;
  greeting 12/500 + name 17/800; "More" 16/800; counts 13/600.
- Old screens keep New Amsterdam and the existing `LuxTypography`.

### 4.1 Filter popup (recipes filter — used on Saved, All categories, Recipes, All recipes)

From `B - Filter recipes@2x.png` (390 dp wide):

- **Trigger:** the 52×52 filter button next to the search field. While the popup is open
  the button turns light (#D2CEC7) with a dark filter icon (normally dark #171213 with a
  white icon). The popup opens anchored under the filter button, with a small upward
  arrow (≈16×8 dp) pointing at the button.
- **Backdrop:** the whole screen behind the popup (header, content, bottom bar) is blurred
  (Haze blur ≈ 16 dp) with a soft dark scrim. The filter button and the popup stay sharp.
- **Panel:** 20 from each side (350 wide on 390), radius 24, colour #3D3837, padding 16
  sides / 20 top / 20 bottom.
  - Header row: "Filter" 28/900 white on the left; "Reset" 14/700 underlined #D2CEC7 on
    the right.
  - Group label 13/600 #ADADAD, 8 below it the chips.
  - **Type** (3 columns × 2 rows): All, Pizza, Dough / Food, Drinks, Bakery.
  - **Level** (4 columns): Any, Easy, Normal, Hard.
  - **Time** (4 columns): Any, Under 30, 30–60, Over 60.
  - Chips: 40 high, radius 14, 8 gap, text 14/800. Unselected: #171213 background, white
    text. Selected: #D2CEC7 background, #171213 text.
  - **Apply button:** full width inside the padding, 50 high, radius 25, #49111C, white
    16/800 text: "Apply" when no filter is set, "Apply · 1 filter", "Apply · 3 filters".
  - **Reset** puts Type=All, Level=Any, Time=Any (pending, applied with Apply).
  - Tapping outside or Back closes the popup without applying; Apply commits and closes.
- **How the filters apply per screen:**
  - **All recipes:** Type is shared with the chips (All/Pizza/Dough/Drinks/Bakery; Type=Food
    leaves no chip selected); Level = difficulty; Time = cook time (Under 30: < 30 min,
    30–60: 30–60 min, Over 60: > 60 min). Search + chips + popup combine.
  - **Recipes:** filters the recipes inside every row (Type/Level/Time); rows with no
    matches hide; the Made ingredients row follows Level/Time and hides when Type ≠ All;
    empty state when nothing matches.
  - **Saved:** filters the saved items: recipes by Type/Level/Time; non-recipe items
    (doughs, made ingredients, lessons) stay only when no recipe filter is active.
  - **All categories:** shows the categories that contain at least one item matching the
    active filters (all categories when no filter is active).
- **State:** each screen keeps its own filter state (rememberSaveable) and resets it with
  Reset + Apply. The filter button shows the light state while the popup is open.

### Sizes

- Page sides 20; card gap 10; card radius 24; card text inset 14 left / 12 bottom.
- Sub-page header: red, bottom corners 36, top padding 46 (including status bar), sides 20,
  bottom 22; back 40 round with 1 dp white 35% border; title 40/900 16 below buttons;
  subtitle 13/600 8 below; search row 16 below: field 52 high radius 16 + 8 gap + 52×52
  dark filter button radius 16.
- Home header: red block 300 high, bottom corners 36; avatar 44; bell 40 round; title
  40/900; search field 52 with a 40×40 dark button inside.
- Bottom bar: 34 from each side, 20 above the system navigation area, height 66, radius 33;
  selected circle 52; icons only.
- Collapsed glass buttons: 48 round, top = status bar + 8; back left 20; search right 20;
  All categories + left of search (right 76).
- Cards: Home big pick 214×250, small picks 126×120; rows 150×200; Recommended 230×170;
  Saved categories 116 high; All categories 170 high; Saved grid 200 high; All recipes
  210 high; category circles 62 with 2 dp ring.
- Bottom clearance for lists on the five screens: nav inset + 20 + 66 + 24.

## 5. Architecture

### New shared code (`feature/redesign/`)

- `RedesignTheme.kt` — `RedesignColors` (dark/light), `RedesignTypography` (Archivo styles),
  `RedesignDimens`; provided from `LuxTheme` through a `LocalRedesignColors` /
  `LocalRedesignType` composition local so the five screens and the bottom bar use it while
  old screens keep `LuxTheme.colors` / `LuxTypography`.
- `RedesignFormat.kt` — pure helpers: `recipeMeta(recipe)` ("45 min · Easy", "5 min · 18+",
  "1 h"), `recipeTime(minutes)`, `recipeCategory(recipe)` (PIZZA / DOUGH / DRINK / BAKERY /
  FOOD / INGREDIENT from `RecipeKind`), `isSpicy(recipe)`, `savedCounts(...)`.
- `RedesignComponents.kt` — `PhotoCard` (radius 24, crop, gradient, title/meta bottom-left,
  optional saved badge, long-press category picker), `MoreCard` (card colour, arrow 28,
  "More" 16), `SectionHeading` (22/800 + "All →" 13 gray), `CategoryCircle`, `Chip`,
  `RedesignSearchBar` (field 52 + filter 52×52), `GlassButton` (48 round frosted glass),
  `GlassSurface` (Haze blur 14 + gradient/border/highlight/shadow, solid fallback),
  `RedesignEmptyState`.
- `RedesignBottomBar.kt` — floating frosted bar (replaces the arch bar). Icons only, 52
  light circle sliding to the selected tab, always visible (no scroll hiding), hidden only
  behind the keyboard. Uses the existing `TopLevelTab` icons/tints.
- `RedesignHeader.kt` — collapsing header system:
  - `HomeHeader` (300 high) and `SubPageHeader` (Saved / All categories / Recipes / All
    recipes), both rendered as item 0 of the screen's scroll container so they scroll with
    the content.
  - `RedesignHeaderScaffold` — wraps the scroll container + pinned overlay. Computes
    `headerScroll` from the list/grid state (item 0 offset; clamped to header height).
    Pinned glass back button fades/scales in when the header's back button reaches the
    pinned position (top = status bar + 8, left 20); pinned glass search button fades in as
    the header search row reaches the pinned position (right 20); All categories adds the
    pinned glass + button (right 76). The header's own buttons fade out over the same
    scroll range. Everything is a pure function of scroll position (no timed animation, no
    jump, no flicker). The glass state stays until the page is scrolled back to the very
    top, where it crossfades back to the normal header.
  - `SearchOverlay` — tapping the glass search button shows the search field + filter
    button across the top (below the status bar), focuses it and opens the keyboard.
    `BackHandler` closes it and keeps the scroll position and query.
  - Top status-bar scrim, alpha tied to scroll.
- `RedesignFilterPopup.kt` — the recipes filter popup from Lucifer's picture (section 4.1),
  reused on Saved, All categories, Recipes and All recipes. Includes the blurred backdrop,
  the sharp light filter button, the arrow and the panel with Type / Level / Time / Apply.

### Navigation / chrome changes

- `LuxNavHost.kt`: wrap the NavHost content with `Modifier.hazeSource(hazeState)`; pass the
  haze state to the bar; route `section` with no `sectionId` to the new `AllRecipesRoute`
  (old `SectionRoute` stays for section pages with an id); add `onOpenAllRecipes` to Home /
  Recipes callbacks as needed.
- `LuxBottomBar.kt`: replaced by the new floating bar (old arch drawing removed).
- `BottomChrome.kt`: remove hide-on-scroll state; keep `ScrollToTopRequests` /
  `ScrollToTopEffect` and keyboard visibility; footer stays on Menu, moved above the new
  bar.
- `app/build.gradle.kts`: add Haze 2.3.0 (`haze`, `haze-blur`); debug build type signs with
  the release signing config (keystore is gitignored, copied into the worktree); version
  0.0.9 at the end.
- `gradle/libs.versions.toml`: Haze version/libraries.
- `app/src/main/assets/recipes_seed.json`: `easy_options.showOnHome = true` (seed
  fingerprint changes automatically, so existing installs re-sync; no data is deleted).

## 6. Tasks (Phase 3)

After **every** task: `./gradlew installDebug testDebugUnitTest lintDebug` (fix all
failures), open the affected screen(s) on the emulator, capture with
`adb exec-out screencap -p`, compare with the mockup, fix differences, scroll with
`adb shell input swipe` and check the header at top / halfway / collapsed / back at top,
update this file, and commit on `feature/redesign`.

### Task 1 — Theme, font and shared parts

**Files:** `gradle/libs.versions.toml`, `app/build.gradle.kts`, `res/font/archivo_*.ttf`,
`assets/fonts/Archivo-OFL.txt`, `core/designsystem/theme/Type.kt`, `Theme.kt`,
`feature/redesign/RedesignTheme.kt`, `RedesignFormat.kt`, `RedesignComponents.kt`,
`RedesignBottomBar.kt`, `feature/navigation/LuxBottomBar.kt`, `BottomChrome.kt`,
`LuxNavHost.kt`, `res/values/strings.xml`, tests `RedesignFormatTest.kt`.

**Steps:**
1. Download the four Archivo static TTFs from Google Fonts + OFL license; add the
   `Archivo` FontFamily and redesign styles.
2. Add Haze 2.3.0 (`haze`, `haze-blur`); add `RedesignColors` dark/light and provide them
   from `LuxTheme`.
3. Build the shared parts: photo card (all sizes), More card, section heading, category
   circle, chip, search bar + filter button, glass button/surface, empty state, and the
   floating frosted bottom bar (Haze blur 14, gradient, border, highlight, shadow, solid
   fallback below API 31, sliding 52 light circle, icons only, always visible).
4. Replace the old arch bar in `LuxBottomChrome`; remove hide-on-scroll; keep the footer on
   Menu above the new bar; add `hazeSource` to the NavHost content.
5. Sign debug builds with the release key so `installDebug` keeps emulator data.
6. Unit tests for `RedesignFormat` (time, meta, category, spicy, counts).

**How to test:** build + unit tests + lint; install on the emulator; screenshot Home/Menu
to check the new bottom bar (position, size, blur, selected circle, icons); tap all five
tabs and confirm the circle slides and every tab opens; scroll a list and confirm the bar
never hides; check light mode (Settings → Theme → Light) for the bar; confirm the footer on
Menu sits above the bar. Commit.

### Task 2 — Collapsing header

**Files:** `feature/redesign/RedesignHeader.kt`, `RedesignScroll.kt`,
`feature/home/HomeScreen.kt` (header wired first), `res/values/strings.xml`.

**Steps:**
1. Build `HomeHeader` (red 300, avatar 44, greeting + name, bell 40, "WHAT ARE / WE
   BAKING?", search 52 + dark 40×40 button) and `SubPageHeader` (back 40, optional right
   action, title 40/900, subtitle, search row 52 + filter 52×52).
2. Build `RedesignHeaderScaffold`: header as item 0, scroll-linked pinned glass back /
   search / + buttons, header buttons fading out, status bar scrim, search overlay with
   keyboard + BackHandler.
3. Wire the header into Home first (content stays for Task 3) so the scroll behaviour can
   be tested on the emulator.

**How to test:** build + tests + lint; on the emulator open Home, scroll with
`adb shell input swipe` and capture screenshots at top, halfway, fully collapsed, and back
at top; confirm the header scrolls with the finger, the back/search/+ glass buttons appear
at the pinned positions, no jump/flicker, the glass state stays until the very top, the
status bar icons stay readable, tapping the glass search opens the field + filter with the
keyboard, and Back closes it keeping the scroll position. Check light mode. Commit.

### Task 3 — Home

**Files:** `feature/home/HomeScreen.kt`, `HomeUiState.kt`, `HomeViewModel.kt`,
`feature/redesign/RedesignComponents.kt` (if additions needed),
`assets/recipes_seed.json` (`easy_options.showOnHome = true`), `LuxNavHost.kt` (callbacks),
strings, tests `HomeRedesignTest.kt`.

**Steps:**
1. Category circles (62, ring 2, labels 12): Pizza, Spicy, Dough, Bakery, Drinks; sideways
   scroll; Pizza selected by default; tapping filters the feed below.
2. "Today's picks" 22/800: big card 214×250 (title 32) + two small 126×120 (title 19);
   top 3 hero recipes of the selected category; meta time only on small cards, "time ·
   difficulty" on the big card.
3. Rows Quick bake, Easy options, Weekend picks: heading 22/800 + "All →" 13 gray; cards
   150×200 + More card; meta time only; "All →" / "More" open that section's page.
4. Search filters the Home cards by name; empty state when nothing matches.
5. Bottom clearance for the bar.

**How to test:** build + tests + lint; on the emulator compare Home with the mockup
(header, circles, Today's picks, rows, More card, bottom bar); tap circles and confirm the
feed filters; tap cards (opens the exact recipe) and long-press (category picker); tap
"All →" and "More" (section page); type in search; scroll and check the header at top /
halfway / collapsed / back at top; check light mode. Commit.

### Task 4 — Saved

**Files:** `feature/bookmarks/BookmarksScreen.kt`, `BookmarksViewModel.kt`,
`BookmarkUi.kt` (shared category/saved cards), strings, tests `SavedRedesignTest.kt`.

**Steps:**
1. Header: "Saved", "N recipes in M categories" (real counts of all saved items and all
   categories), search "Search saved" + filter button.
2. "Categories" 22/800 + "All →": 4 most recently used categories in 2 columns, 116 high,
   title 17, "N saved"; tap opens the category, long press opens edit/merge/delete.
3. "All saved" 22/800 + "Newest": 2 columns, 200 high, 34 round glass saved badge top
   right; tap badge unsaves, long press opens the category picker; card tap opens the item
   (recipe, dough, made ingredient, lesson).
4. Search filters saved items by name; filter popup (recipes filter design) for type/sort;
   empty states restyled.
5. Bottom clearance for the bar.

**How to test:** add test bookmarks/categories on the emulator (test data only); compare
Saved with the mockup; check counts update after saving/unsaving; tap/long-press cards and
badges; search; filter popup; scroll header checks; light mode. Commit.

### Task 5 — All categories

**Files:** `feature/bookmarks/AllCategoriesScreen.kt`, `BookmarkUi.kt`, strings, tests
`AllCategoriesRedesignTest.kt`.

**Steps:**
1. Header: "All categories" on two lines, "Hold a category to edit, merge or delete",
   search "Search categories" + filter button, 40 light + button on the right (stays as
   glass left of the search glass button when collapsed).
2. 2 columns, 170 high category cards (photo crop, title 17, "N saved"); tap opens, long
   press opens edit/merge/delete; + opens New Category.
3. Search filters categories by name; filter popup; empty state.
4. Bottom clearance for the bar.

**How to test:** compare with the mockup; create a category with +; rename/merge/delete
via long press; search; filter popup; scroll header checks including the glass + button;
light mode. Commit.

### Task 6 — Recipes

**Files:** `feature/recipes/RecipesScreen.kt`, `RecipesViewModel.kt`,
`feature/ingredient/IngredientCards.kt` (restyled made-ingredient row),
`feature/redesign/RedesignComponents.kt`, `LuxNavHost.kt`, strings, tests
`RecipesRedesignTest.kt`.

**Steps:**
1. Header: "Recipes", "Pizza, drinks and bakery", search "Search all recipes" + filter
   button.
2. Rows in order: Recommended (230×170), Quick bake, Easy options, All recipes (new row,
   150×200 + More card → All recipes page), Ingredients (Made ingredients row restyled),
   Drinks, Bakery, then any data sections (Food, Dough, Ingredients) when non-empty.
3. Cards: title 17/800, meta "time · difficulty" ("18+" for alcoholic drinks); "All →" and
   "More" open the section page (All recipes row opens All recipes).
4. Search filters recipes in the rows by name (hide empty rows; empty state); filter popup;
   respect the "show alcoholic drinks" setting (already applied in the ViewModel).
5. Bottom clearance for the bar.

**How to test:** compare with the mockup; check all rows and the All recipes / Ingredients
rows; tap "All →" and "More" on each row; search; filter popup; toggle "Show alcoholic
drinks" off in Settings and confirm alcoholic drinks hide; scroll header checks; light
mode. Commit.

### Task 7 — All recipes (+ version 0.0.9)

**Files:** `feature/section/AllRecipesScreen.kt` (new), `AllRecipesViewModel.kt` (new),
`feature/section/SectionFilters.kt` (if shared), `LuxNavHost.kt`, strings, tests
`AllRecipesRedesignTest.kt`, `app/build.gradle.kts` (version 0.0.9).

**Steps:**
1. Header: "All recipes" on two lines, "N recipes" (real visible count), search "Search
   recipes" + filter button.
2. Chips: All, Pizza, Dough, Drinks, Bakery — 36 high, radius 18, 13/800; selected light
   with dark text; filter by `RecipeKind` (preloaded and user recipes alike; FOOD /
   INGREDIENT under All only).
3. 2 columns, 210 high cards (title 17/800, meta "time · difficulty" / "18+"); tap opens
   the recipe, long press opens categories.
4. Search + chips combine; filter popup; empty state; respect the alcohol setting.
5. Route `section` with no `sectionId` to this screen; bump version to 0.0.9 (versionCode
   9); update this plan.

**How to test:** open All recipes from the Recipes page's All recipes row; compare with the
mockup; tap every chip and confirm counts/cards; search + chip combinations; tap cards;
long press; filter popup; scroll header checks; light mode; confirm the version shows
0.0.9 in Settings. Commit.

## 7. Phase 4 — strict self-review

- Use a subagent (or a direct strict review if no subagent is available) to review the
  whole diff against the SPEC and the mockups.
- Mark every SPEC line PASS / FAIL / NOT TESTED in a table; fix every FAIL and re-test on
  the emulator.
- Re-check existing features: all five tabs, recipe pages, section pages, Dough Maker,
  Learn, Settings, age gate, "show alcoholic drinks", bookmarks/categories, search, long
  press, back navigation, light/dark mode, bottom bar on every page.

## 8. Phase 5 — final report

- What changed, by task.
- The PASS / FAIL / NOT TESTED table for every SPEC line.
- Before / after screenshots of all five screens (and collapsed header states).
- Simple step-by-step instructions for Lucifer to test on the emulator / his phone.

## 9. Status log

| Task | Status | Notes |
| --- | --- | --- |
| Phase 0 — explore, build, before screenshots | Done | Emulator confirmed; 0.0.7 installed keeping data; baseline tests + lint pass; before screenshots captured. |
| Phase 1 — questions | Done | Lucifer answered all 20 questions (see section 3). |
| Phase 2 — plan | Approved | Lucifer approved the plan and sent the filter popup pictures; section 4.1 added. |
| Task 1 — theme, font, shared parts, bottom bar | Done | Archivo 500/600/800/900 + OFL; redesign colours/type/dimens; shared cards, More card, section heading, circle, chip, search bar + filter button, glass button/surface, saved badge, empty/loading/error states, filter popup; new floating frosted bottom bar (Haze 2.0.1, blur 14, solid fallback < API 31, sliding 52 light circle, icons only, never hides on scroll, footer on Menu above bar); debug signed with LUX key so installDebug keeps data. `installDebug testDebugUnitTest lintDebug` pass (66 tests). Emulator: bar checked on Home/Menu/Recipes, scrolled Recipes (stays visible, blurs content), light mode (dark glass gradient strengthened for readable white icons). |
| Task 2 — collapsing header | Done | `RedesignHeader.kt`: `HomeHeader` (300 high, avatar 44, greeting + name, bell 40, two-line title, search 52 + dark 40×40 button), `SubPageHeader` (back 40, optional right action, title, subtitle, search row + filter 52), `RedesignHeaderScaffold` (header as item 0, scroll-linked pinned glass back/search/+ buttons, header buttons fade out, status-bar scrim, search overlay with FocusRequester + keyboard + BackHandler, filter popup; keyboard hides when the popup opens). Wired into Home first (old hero + rows content kept for Task 3); Home removed from the old `HazeSource` wrapper and its LazyColumn is the Haze source. `RedesignComponents.kt`: `focusRequester` on search field/row, `onBounds` on filter button/row. Strings: `redesign_search_cd`; fixed `\n` in the three two-line titles. `installDebug testDebugUnitTest lintDebug` pass (106 tests). Emulator: header scrolls with the finger, glass search button pinned at status bar + 8 / right 20, no jump, glass state stays until the very top, status bar icons readable (dark + light scrim), search overlay opens with keyboard, Back closes keeping scroll position, filter popup opens from the overlay (blurred backdrop, sharp light button, arrow, panel, Apply · 1 filter), light mode checked. Back/+ glass buttons are implemented in the scaffold and will be verified on Saved / All categories (Tasks 4–5). |
| Task 3 — Home | Done | `HomeRedesign.kt`: `HomeCirclesRow` (Pizza, Spicy, Dough, Bakery, Drinks; 62 circles, sideways scroll, Pizza default; sample photo = first matching recipe with an image), `HomeTodaysPicks` (big 214×250 title 32 with balanced line break + "time · difficulty"; up to two small cards 126 wide × 120, flexible width on wider screens, title 19 + time only), `HomeRecipeRow` (sentence-case heading + "All →", 150×200 cards + More card, time only), `HomeEmptyState` (search vs circle wording), `rememberRecipeImageModel` (blank ref → placeholder), `rememberRecipeLongClick` (category picker). `HomeUiState.kt`: `allRecipes`, `HomeRowUi`, `HomeFeed`, `buildHomeFeed(state, circle, query, filters)` — top 3 hero recipes of the circle (fallback: first 3 recipes of the circle when it has no heroes, e.g. Drinks/Bakery), rows filtered by circle + search + filter popup, hidden when empty. `HomeScreen.kt`: header + circles + Today's picks + rows + empty state in one LazyColumn, search + circle + filter state (saveable), bottom clearance, redesign loading/error states. `recipes_seed.json`: `easy_options.showOnHome = true`. `RedesignFormat.kt`: `RecipeFiltersSaver`. `RedesignHeader.kt`: clear (×) button in the Home search field when text is entered. Tests `HomeRedesignTest.kt` (7 tests). `installDebug testDebugUnitTest lintDebug` pass (113 tests). Emulator: Home vs mockup (header, circles, Today's picks, rows, More card, bottom bar); circles filter the feed (Spicy → Spicy Margherita + Diavola, Weekend picks; Drinks → 3 drinks, no rows); card tap opens the recipe; long press opens the category picker; "All →" opens the section page; search "bianca" filters, "zzz" shows the empty state; filter popup Hard → Capricciosa + Calabrese; scroll top/halfway/collapsed/back at top; light mode. Note: big card is 214 wide and the small cards fill the remaining width (126 on a 390 dp screen, ~162 on the 426 dp device); the big title uses balanced line breaking ("MARG / HERITA"). |
| Task 4 — Saved | Done | `BookmarksViewModel.kt`: `categoryCount` (all categories) for the subtitle, `unsave(ref)` + `undo(snapshot)` + `BookmarkEvent.Removed`. `SavedFeed.kt`: `buildSavedFeed(state, query, filters, nameOf)` — items filtered by name + recipe filters (non-recipe items stay only when no recipe filter is active); categories = recent ones, or only those with a matching item/name while searching/filtering. `BookmarkUi.kt`: `RedesignCategoryCard` (116 high, photo crop, title 17/800, "N saved", long-press Edit/Merge/Delete menu), `RedesignSavedItemCard` (200 high, title case, "time · difficulty" / "18+", dough meta "N pizzas · size · style", "Made ingredient" / "Lesson" meta, 34 glass saved badge: tap unsaves, long press opens picker). `BookmarksScreen.kt`: `RedesignHeaderScaffold` + `RedesignSubPageHeader` ("Saved", "N recipes in M categories", "Search saved" + filter), 2-column grid with Categories (4 recent) + All saved ("Newest"), empty states (no bookmarks vs no matches), REMOVED + UNDO snackbar above the bar. `LuxNavHost.kt`: Saved removed from the old `HazeSource` wrapper. Header fixes found here: top padding now `max(46, statusBar + 8)` (the Pixel 9 Pro status bar is 52 dp), metrics are composable (`headerTopPadding`, `homeHeaderMetrics`, `subPageHeaderMetrics`), glass-button progress starts at 0 when the header button starts at/above the pinned position, scaffold passes the filter anchor setter to the content. `RedesignComponents.kt`: `rememberRecipeImageModel` / `rememberRecipeLongClick` moved here from Home. Tests `SavedRedesignTest.kt` (5 tests). `installDebug testDebugUnitTest lintDebug` pass (116 tests). Emulator: test data added via the UI (My Favorites, Easy Pizza, Spicy Things + saved Margherita, Spicy Margherita, Marinara, Test Loaf, Test Fizz); Saved vs mockup; counts update on unsave/undo; badge tap → REMOVED + UNDO; badge long press → picker; category tap → category page; category long press → Edit/Merge/Delete; search "marg" filters items + categories; filter Drinks → empty state; Reset; scroll top/halfway/collapsed/back at top with glass back + search; glass back tap returns to Home; light mode. |
| Task 5 — All categories | Done | `AllCategoriesScreen.kt`: `RedesignHeaderScaffold` + `RedesignSubPageHeader` ("All\ncategories" two lines, "Hold a category to edit, merge or delete", "Search categories" + filter, 40 light + button as `rightAction`), 2-column grid of 170-high `RedesignCategoryCard`s (new `height` param), empty state, dialogs + snackbar kept, `chrome` param removed. `SavedFeed.kt`: `buildAllCategoriesFeed(categories, query, filters, nameOf)` — search by category or item name; with a filter active only categories containing a matching item stay. `LuxNavHost.kt`: All categories removed from the old `HazeSource` wrapper. Tests `SavedRedesignTest.kt` (+1 test). `installDebug testDebugUnitTest lintDebug` pass (117 tests). Emulator: All categories vs mockup; + opens New Category (created Sweet Bakes, Party Drinks, Weekend Bakes, Quick Lunches, Desserts); long press → Edit/Merge/Delete; search "pizza" → Pizza Dough + Easy Pizza; filter Drinks → "No categories found", Reset; scroll top/halfway/collapsed/back at top with glass back + glass + (right 76) + glass search; glass + opens New Category; light mode. |
| Task 6 — Recipes | Done | `RecipesViewModel.kt`: `allRecipes` (visible recipes, alcohol setting applied). `RecipesFeed.kt`: `buildRecipesFeed(state, query, filters, ingredients, ingredientNames)` — rows in order: Recommended (230×170), Quick bake, Easy options, All recipes (new row, 150×200 cards + More card → All recipes), Ingredients (Made ingredients row restyled: heading without link, 150×200 photo cards, "1 h · Normal" meta, long press → picker), Drinks, Bakery (from their data sections when present, else built from recipes of that kind → All recipes with that chip), then any other data sections (Food, Dough, Ingredients) when non-empty. Search filters recipes by name in every row; filter popup filters type/level/time; Ingredients follows Level/Time, is searched by name and hides when Type ≠ All; empty rows hide; empty state. `RedesignFormat.kt`: `ingredientMeta`, `sentenceCase` moved here, `recipeDisplayOrder` (preloaded first, grouped by family, then sort order + name). `RecipesScreen.kt`: `RedesignHeaderScaffold` + `RedesignSubPageHeader` ("Recipes", "Pizza, drinks and bakery", "Search all recipes" + filter), `RecipesRecipeRow`, `RecipesIngredientsRow`, `RedesignIngredientCard`, bottom clearance, loading/error states. `RedesignComponents.kt`: `rememberIngredientLongClick`. `LuxNavHost.kt`: Recipes removed from the old `HazeSource` wrapper; `onAllRecipes(chip)` → `LuxRoutes.section(null, chip)`; `SECTION` route gained an optional `chip` argument (`section?sectionId={sectionId}&chip={chip}`) for Task 7. Spacing fix found while comparing with the mockups: `sectionHeadingTop` 22 → 12, `sectionHeadingBottom` 12 → 6, `RedesignSectionHeading` always 40 high (same rhythm with and without "All →"), Home circles top 16 → heading glyph top now ~25 dp below the header and cards ~33 dp below the heading glyph top, matching the mockups on Home, Saved and Recipes. Tests `RecipesRedesignTest.kt` (14 tests). `installDebug testDebugUnitTest lintDebug` pass (126 tests). Emulator: Recipes vs mockup (header, Recommended 230×170, Quick bake, Easy options, All recipes, Ingredients, Drinks, Bakery, bottom clearance); "All →" on Recommended opens the section page; More card opens the section page; "All →" on All recipes opens the old All Recipes page (Task 7 replaces it); search "margherita" filters rows, "zzz" shows the empty state; filter Drinks → All recipes + Drinks only, Reset; "Show alcoholic drinks" off hides alcoholic drinks (Drinks row shows Test Fizz, Virgin Mojito, Berry Smoothie), back on restores them (age gate YES); scroll top/halfway/collapsed/back at top with glass back + search; light mode. |
| Task 7 — All recipes, version 0.0.9 | Done | `AllRecipesViewModel.kt` (new): `AllRecipesUiState` (`allRecipes` = visible recipes, alcohol setting applied). `AllRecipesFeed.kt` (new): `chipFor(type)` (All/Pizza/Dough/Drinks/Bakery; Type=Food → no chip) and `buildAllRecipesFeed(state, query, filters)` — search + chips + filter popup combine, `recipeDisplayOrder` (preloaded first, grouped by family, then sort order + name). `AllRecipesScreen.kt` (new): `RedesignHeaderScaffold` + `RedesignSubPageHeader` ("All\nrecipes" two lines, "N recipes" = count of the recipes shown, "Search recipes" + filter), `AllRecipesChipsRow` (36 high, radius 18, 13/800, selected light; sideways scroll), 2-column grid of 210-high `RedesignPhotoCard`s (title case, "time · difficulty" / "18+", tap opens the recipe, long press opens the category picker), empty state ("No recipes found" / "Try a different name or filter."; "No recipes yet" when there are no recipes at all), bottom clearance, loading/error states. `LuxNavHost.kt`: `sectionDestination` shows `AllRecipesRoute` when `sectionId` is null (with the optional `chip` argument as the initial chip) and the old `SectionRoute` (inside `HazeSource`) for named sections. `app/build.gradle.kts`: version 0.0.9 (versionCode 9). Tests `AllRecipesRedesignTest.kt` (7 tests). `installDebug testDebugUnitTest lintDebug` pass (133 tests). Emulator: opened All recipes from the Recipes page's All recipes row; vs mockup (two-line title, "28 recipes", search + filter, chips, 210-high cards, 10 gap, 20 sides); chips All 28 / Pizza 13 / Dough 0 (empty state) / Drinks 8 / Bakery 7; search "margherita" → 2 recipes, + Drinks chip → empty state; filter popup Type Food → no chip selected + empty state, Type Drinks → Drinks chip + 8 recipes, Reset → All + 28; card tap opens the recipe; long press opens the category picker; scroll top/halfway/collapsed/back at top with glass back + search; light mode; Settings shows VERSION 0.0.9. |
| Phase 4 — strict review | Done | A review subagent was started on the shared machine but stalled without a report (stopped after ~135 turns), so the strict review was done directly: every SPEC line checked against the diff, the plan and the mockups, plus fresh emulator checks. Two spacing mismatches found and fixed (Saved heading → first card row 10 → 6 dp; All categories first card row 16 → 20 dp), rebuilt and re-measured on the emulator. No FAIL items remain; see section 10 for the full table. `installDebug testDebugUnitTest lintDebug` pass (133 tests). |
| Phase 5 — final report | Done | Final report sent to Lucifer with the changes by task, the PASS/FAIL table, before/after screenshots and how to test (section 11). |

## 10. Phase 4 — strict self-review results

**Method.** A review subagent was started on the shared machine to review `5d96673..HEAD`
against this plan and the mockups, but it stalled without producing a report (stopped after
~135 turns). The strict review was therefore done directly: every line of the brief
(section 3), the tokens and sizes (section 4), the filter popup (section 4.1) and the task
steps (section 6) were checked against the code, the mockups and fresh emulator screenshots
(`~/.capy/work/lux-phase0/task1..task7`, `phase4/`).

**Defects found and fixed during the review (all rebuilt, re-installed and re-measured):**

1. Saved: the first card row after a heading used `cardGap` (10 dp) instead of the mockup's
   ~6 dp, so the heading sat 38.6 dp above the cards instead of 33 dp. First row after a
   heading now uses `sectionHeadingBottom` (6 dp); measured 35.3 dp (mockup 33 dp).
2. All categories: the first card row was 16 dp below the header instead of the mockup's
   20.5 dp. Changed to 20 dp; measured 20.3 dp.
3. (Found in Task 6, kept here for the record) the section heading rhythm was ~8 dp too low
   and the heading-to-cards gap ~6 dp too big: `sectionHeadingTop` 22 → 12,
   `sectionHeadingBottom` 12 → 6, `RedesignSectionHeading` always 40 dp high, Home circles
   top 16 dp. Measured on the emulator: header → heading glyph 23.7 dp (mockup 25.5),
   heading glyph → cards 34.6 dp (mockup 33), cards → next heading 23.4 dp (mockup 25).

No FAIL item remains. Items that could not be verified on this emulator are marked
NOT TESTED.

### A. Phase 1 answers (section 3)

| # | Requirement | Result | Evidence |
| --- | --- | --- | --- |
| Q1 | Home header: avatar, greeting + "Lucifer", bell, "WHAT ARE WE BAKING?", search | PASS | `RedesignHomeHeader`; task3/01-home-top.png, phase4/14 |
| Q2 | Home circles: Pizza, Spicy, Dough, Bakery, Drinks; Pizza default | PASS | `HomeCirclesRow`, `HomeCircle`; task3/01, 02, 03 |
| Q3 | Home rows: Quick bake, Easy options, Weekend picks | PASS | `recipes_seed.json` easy_options.showOnHome = true; task3/01 |
| Q4 | Today's picks: top 3 heroes, big + 2 small | PASS | `HomeTodaysPicks`, `buildHomeFeed`; task3/01; `HomeRedesignTest` |
| Q5 | Circles filter the Home feed | PASS | `HomeCircle.matches`; task3/02-spicy-circle, 03-drinks-circle |
| Q6 | Greeting changes by time of day | PASS | `rememberGreeting`; emulator at 01:05 shows "Good morning" |
| Q7 | Bell is visual only | PASS | no click handler in `RedesignHomeHeader` |
| Q8 | All recipes row above Drinks row on Recipes | PASS | `buildRecipesFeed` order; task6/03, task7/00c |
| Q9 | Search filters cards by name, rows hide, empty state; All recipes combines search + chips | PASS | `buildRecipesFeed`, `buildAllRecipesFeed`; task6/05, 06; task7/07, 08; tests |
| Q10 | All recipes chips filter by recipe type (preloaded + user; FOOD/INGREDIENT under All only) | PASS | `AllRecipesChip`, `chipFor`, `recipeCategory`; task7/02–06, 10; `AllRecipesRedesignTest` |
| Q11 | Ingredients row below the All recipes row | PASS | `buildRecipesFeed`; task6/03, phase4/10 |
| Q12 | Card meta: Home time only; Recipes/Saved/All recipes "time · difficulty", "18+" for alcoholic; time format | PASS | `recipeMeta`, `recipeTimeMeta`, `recipeTime`, `ingredientMeta`; task6/01, 03; task7/04; `RedesignFormatTest` |
| Q13 | Filter popup on Saved, All categories, Recipes, All recipes; not on Learn | PASS | `RedesignFilterPopup` in `RedesignHeaderScaffold`; task4/16, task5/05, task6/07, task7/09; Learn untouched (phase4/02) |
| Q14 | Saved subtitle "N recipes in M categories" | PASS | `savedSubtitle`; phase4/08 ("4 recipes in 9 categories") |
| Q15 | Saved badge: tap unsaves, long press opens picker | PASS | `RedesignSavedBadge`, `BookmarksViewModel.unsave/undo`; task4/10, 11, 12 |
| Q16 | Light mode colours | PASS | `LightRedesignColors`; task3/13, task4/23, task5/12, task6/08, task7/20 |
| Q17 | Footer on Menu above the bar | PASS | `LuxBottomChrome`; phase4/01-menu |
| Q18 | Other screens untouched, only the bottom bar added | PASS | diff touches only the five screens, shared parts, bottom bar, nav host; phase4/01, 02, 04, 05, 06, 11, 12 |
| Q19 | Haze + Archivo 500/600/800/900 with OFL | PASS | `libs.versions.toml` (Haze 2.0.1), `res/font/archivo_*`, `assets/fonts/Archivo-OFL.txt` |
| Q20 | Version 0.0.9 (versionCode 9), one commit per task | PASS | `app/build.gradle.kts`; task7/18-settings-version ("VERSION 0.0.9"); commits 4748680, 7d4e867, 83910aa, d8225f8, ab4d033, a7c7c18, 739a49d |

### B. Tokens and sizes (section 4)

| Requirement | Result | Evidence |
| --- | --- | --- |
| Dark/light colour tokens (background, red, card, dark, light, gray, title, meta, etc.) | PASS | `RedesignTheme.kt` DarkRedesignColors / LightRedesignColors |
| Archivo type styles (40/900 title, 22/800 section, 32/900 big pick, 19/800 small pick, 17/800 card, 12/600 meta, 13/600 subtitle/all link, 15/500 search, 13/800 chip, 12/600 circle, 28/900 filter, 14/800 filter chip, 16/800 apply) | PASS | `RedesignType` |
| Page sides 20, card gap 10, card radius 24, text inset 14/12 | PASS | `RedesignDimens`; measured on screenshots |
| Sub-page header: red, bottom corners 36, top 46 (status bar + 8 on tall cutouts), sides 20, bottom 22; back 40 + 1 dp 35% border; title 40/900 16 below; subtitle 13/600 8 below; search row 16 below: 52 field radius 16 + 8 gap + 52×52 dark filter radius 16 | PASS | `RedesignSubPageHeader`, `subPageHeaderMetrics`, `headerTopPadding`; measured header bottom 271 dp on the 52 dp status bar device |
| Home header: red block 300 high, bottom corners 36; avatar 44; bell 40; title 40/900; search 52 with 40×40 dark button inside | PASS | `RedesignHomeHeader`, `homeHeaderMetrics`; task3/01 |
| Bottom bar: 34 sides, 20 above nav, 66 high, radius 33, selected circle 52, icons only, never hides on scroll | PASS | `LuxBottomBar`; task3/10, task4/20, task6/02; phase4/01 |
| Collapsed glass buttons: 48 round, top = status bar + 8; back left 20; search right 20; All categories + right 76 | PASS | `RedesignHeaderScaffold`; task4/21, task5/08, task6/02, task7/15 |
| Cards: big pick 214×250, small picks 126×120 (flexible width), rows 150×200, Recommended 230×170, Saved categories 116, All categories 170, Saved grid 200, All recipes 210, circles 62 + 2 dp ring | PASS | `RedesignDimens`; measured: Recommended 170, rows 200, All recipes 210, Saved categories 116, Saved grid 200, All categories 170 |
| Bottom clearance: nav inset + 20 + 66 + 24 | PASS | all five screens; task6/06, task7/16 |

### C. Filter popup (section 4.1)

| Requirement | Result | Evidence |
| --- | --- | --- |
| Trigger: 52×52 filter button, light while open; popup anchored under it with arrow | PASS | `RedesignFilterButton`, `RedesignFilterPopup`; task6/07, task7/09 |
| Backdrop blurred + scrim; button and panel sharp | PASS | Haze blur 16 + `backdropScrim`; task6/07 |
| Panel: 20 sides, radius 24, #3D3837, padding 16/20/20 | PASS | `RedesignFilterPopup`; task6/07 |
| Header: "Filter" 28/900, "Reset" 14/700 underlined #D2CEC7 | PASS | task6/07 |
| Group labels 13/600 #ADADAD, 8 below chips | PASS | task6/07 |
| Type 3×2: All, Pizza, Dough / Food, Drinks, Bakery | PASS | task6/07 |
| Level 4: Any, Easy, Normal, Hard; Time 4: Any, Under 30, 30–60, Over 60 | PASS | task6/07 |
| Chips 40 high radius 14 gap 8, 14/800; unselected #171213 white; selected #D2CEC7 dark | PASS | `FilterChipRow`; task6/07 |
| Apply: full width, 50 high, radius 25, #49111C, 16/800, "Apply" / "Apply · 1 filter" / "Apply · N filters" | PASS | task6/07, task7/09; `applyLabel` test |
| Reset sets Type=All, Level=Any, Time=Any (pending until Apply) | PASS | task6/09, task7/12 |
| Outside tap / Back closes without applying; Apply commits and closes | PASS | `RedesignFilterPopup`; verified on emulator |
| All recipes: Type shared with chips (Food → no chip); Level/Time; search + chips + popup combine | PASS | `chipFor`, `buildAllRecipesFeed`; task7/10, 11, 12; tests |
| Recipes: filters every row; rows hide; Ingredients follows Level/Time and hides when Type ≠ All; empty state | PASS | `buildRecipesFeed`; task6/08; `RecipesRedesignTest` |
| Saved: recipes by Type/Level/Time; non-recipe items only when no recipe filter active | PASS | `buildSavedFeed`; task4/17; `SavedRedesignTest` |
| All categories: categories with at least one matching item | PASS | `buildAllCategoriesFeed`; task5/06; `SavedRedesignTest` |
| Each screen keeps its own filter state (rememberSaveable); Reset + Apply | PASS | `RecipeFiltersSaver` on all four screens |

### D. Tasks 1–7 (section 6)

| Task | Result | Evidence |
| --- | --- | --- |
| 1 — Theme, Archivo, shared parts, bottom bar | PASS | `RedesignTheme.kt`, `RedesignComponents.kt`, `RedesignFilterPopup.kt`, `LuxBottomBar.kt`, `BottomChrome.kt`; commit 4748680 |
| 2 — Collapsing header (scroll-linked, glass buttons, scrim, search overlay, filter popup) | PASS | `RedesignHeader.kt`; task3/09–12, task4/20–22, task6/02, task7/15–17; commit 7d4e867 |
| 3 — Home (circles, Today's picks, rows, search, filter, empty state) | PASS | `HomeRedesign.kt`, `HomeUiState.kt`, `HomeScreen.kt`; task3/01–15; commit 83910aa |
| 4 — Saved (categories, All saved, badge unsave + UNDO, picker, search, filter, empty states) | PASS | `BookmarkUi.kt`, `SavedFeed.kt`, `BookmarksScreen.kt`, `BookmarksViewModel.kt`; task4/01–26; commit d8225f8 |
| 5 — All categories (two-line title, + button, 170 cards, search, filter, dialogs) | PASS | `AllCategoriesScreen.kt`; task5/01–14; commit ab4d033 |
| 6 — Recipes (header, rows, All recipes row, Ingredients row, Drinks, Bakery, search, filter, alcohol) | PASS | `RecipesFeed.kt`, `RecipesScreen.kt`, `RecipesViewModel.kt`; task6/01–23; commit a7c7c18 |
| 7 — All recipes (two-line title, count, chips, 210 cards, search + chips + filter, empty state, alcohol, version 0.0.9) | PASS | `AllRecipesScreen.kt`, `AllRecipesFeed.kt`, `AllRecipesViewModel.kt`; task7/01–22; commit 739a49d |

### E. Existing features re-check (emulator, `phase4/`)

| Feature | Result | Evidence |
| --- | --- | --- |
| All five tabs switch and show the bottom bar with the right tab selected | PASS | phase4/01 (Menu), 02 (Learn), 03 (Saved), 05 (recipe, Home), 04 (Dough Maker, Menu), 06 (category, Saved), 07 (All categories, Saved) |
| Recipe page opens from Home, Recipes, All recipes; back returns | PASS | task3/04, task7/13, phase4/14 |
| Section pages (Recommended, Drinks) open from "All →" and More; back returns | PASS | task6/10, 14, phase4/12 |
| Dough Maker opens from Menu; bottom bar present | PASS | phase4/04 |
| Learn keeps its own UI and filter; bottom bar present | PASS | phase4/02 |
| Settings: theme, alcohol toggle, age gate, version 0.0.9 | PASS | task6/15–22, task7/18 |
| Age gate: turning alcoholic drinks on asks YES/NO; YES enables | PASS | task6/21, 22; DataStore shows show_alcoholic_drinks = true, answer YES |
| "Show alcoholic drinks" off hides alcoholic drinks (Recipes Drinks row, All recipes) | PASS | task6/18; `AllRecipesViewModel` filters with `isAlcoholVisible` |
| Bookmarks/categories: category page, All categories, + dialog, long-press menu | PASS | task4/13, 14; task5/02, 03; phase4/06, 07 |
| Search on Home, Saved, All categories, Recipes, All recipes | PASS | task3/07, 08; task4/15; task5/04; task6/05, 06; task7/07, 08 |
| Long press: recipe cards → picker; category cards → Edit/Merge/Delete; saved badge → picker | PASS | task3/05, task4/12, 13, task5/03, task7/14 |
| Back navigation: sub-pages pop back; tab roots' back goes Home; system back exits from Home | PASS | verified throughout |
| Light/dark mode on all five screens and the bottom bar | PASS | task3/13, 14; task4/23, 24; task5/12, 13; task6/08, 09; task7/20, 21 |
| Bottom bar on every page (redesigned and old screens) | PASS | `LuxBottomChrome` above the NavHost; phase4/01–07, 11, 12 |

### F. NOT TESTED on this emulator

| Item | Why |
| --- | --- |
| Solid glass fallback on Android < 12 (API < 31) | Only a Pixel 9 Pro (API 37) emulator is available; the fallback branch is in `glassSurface` |
| Haze blur on API < 31 | Same as above |
| Tablet / landscape layouts | Emulator is portrait phone only |
| TalkBack / accessibility traversal | Not exercised with a screen reader; content descriptions and custom actions are in the code |
| Reduce-motion setting | Animations-off paths exist (`animationsEnabled`), not toggled on the emulator |
| Process-death restore of search/filter state | `rememberSaveable` + `RecipeFiltersSaver` are in place; not killed under memory pressure |
| Loading and load-error states of the five screens | Data loads instantly from Room; the states are implemented (`RedesignLoadingState`, `RedesignLoadErrorState`) |
| "No recipes yet" empty state on All recipes and the `chip` route fallback (Drinks/Bakery without data sections) | The emulator data has recipes and both data sections; both paths are covered by unit tests |
| Food / Dough recipes in the data | The preloaded set has no FOOD or DOUGH recipes; the Type=Food filter and Dough chip show the empty state |

## 11. Phase 5 — final report

The final report to Lucifer covers: what changed by task (Tasks 1–7), the PASS / FAIL /
NOT TESTED table above, before/after screenshots of all five screens and the collapsed
header states (`~/.capy/work/lux-phase0/before`, `task3..task7`, `phase4`), and simple
step-by-step instructions to test on the emulator and on his phone.

## 12. Second redesign — expanded brief (plan for Lucifer's OK)

Scope: Menu, Settings, Single recipe (all 4 kinds), Dough maker, Dough history, History page,
My recipes page, category picker popup, timer popup (ready / running / ringing), hydration
editor, category sheets and dialogs (new category, edit category, long-press actions, confirm
delete, confirm merge, confirm clear all). Look and header behaviour only; all logic, data and
navigation stay. Version 0.0.10 (versionCode 10). One commit per screen/popup.

### Answers received (Lucifer, 27 Dec)

- Recipe steps open the existing step timer sheet like Dough maker; every step (first to last)
  has a popup; first to one before last: "Next step" button instead of Done, moves the popup to
  the next step; last step: "Done".
- Dough maker tile photo: bundled pizza photo as a placeholder.
- Settings footer: keep it (also on Settings).
- Manage data: expand in place, 4 actions; every red confirm button is hold-to-confirm (~2 s
  hold, fill animation, release resets).
- Notifications and Exact alarms pills: "Allowed" / "Allow"; the "Blocked. Timers may ring late"
  warning line disappears when allowed and comes back when blocked in phone settings.
- Dough maker subtitle is live but only the numbers change when sliders move (sentence stays).
- No total line at the bottom of Dough maker ingredients (heading hint "1451 g total" stays).
- Hydration editor and step timer popup restyled per the new pictures.
- Dough history: written description only (no picture); "Use again" and tapping the card both
  restore values and go back to Dough maker; swipe-left delete and long-press bookmark picker
  stay; Clear all confirm text per picture; Today / Earlier; empty words stay.
- Category picker: dough note and locked Pizza Dough row stay; "Done · N selected" live count.
- Menu: avatar visual only; Dough maker tile shows last values; History = viewed recipes,
  My recipes = user recipes.
- History and My recipes pages: use the All recipes redesigned layout, only the names change;
  long-press on a card opens the action sheet (History: Delete only; My recipes: Delete + Edit;
  Edit opens the same edit screen as the Edit button inside the recipe).
- Category management: long-press sheet (Edit / Merge / Delete), New category sheet, Edit
  category sheet, Confirm delete, Confirm merge, Confirm clear all — per the 8 new pictures.
- Light theme: reuse the first-redesign light tokens. Bottom bar unchanged (hides while the
  keyboard is open). Plan waits for OK. Version 0.0.10, one commit per screen/popup.

### Assumed answers to the last 8 questions (suggested answers; Lucifer's reply was not visible in the thread)

1. Hold-to-confirm applies to every red confirm button (Clear, Delete, Merge, Reset).
2. Merge becomes the single dialog from the picture (pick category -> Merge; merged category
   keeps the target's name and picture; Pizza Dough keeps its own).
3. New category sheet: "Add picture" picker works (same photo picker as Edit category).
4. Edit category sheet keeps "Remove picture" as a small link under "Change picture".
5. History / My recipes: All recipes layout, titles "History" and "My recipes", subtitle =
   recipe count; long-press opens the action sheet instead of the category picker.
6. History Delete removes one viewed entry ("Remove from history?" / "This recipe will be
   removed from your history."); My recipes Delete deletes the user recipe ("Delete <name>?" /
   "This cannot be undone.") and removes its bookmarks and category links.
7. Keep the "1451 g total" heading hint; no bottom total line.
8. Timed steps get a small secondary "Next step" / "Done" text button under the note.

### Shared pieces (first commit)

- Popup look: bottom sheet (top corners 36, #242323, handle 44x5 at 12 from top, 40dp round
  close button, dimmed 68% + blurred background, covers the bottom bar, swipe down / Back
  closes); centered confirm card (radius 32, #3D3837, title 900, body 13/500 gray, Cancel dark
  #171213 + action red #49111C, 56 high, radius 18).
- Hold-to-confirm red button: hold ~2 s, fill animation, release resets.
- Section title 22/800 + right hint 13/600 gray; card radius 24 #3D3837 padding 4/16; rows
  min 60 with 1dp dividers, label 15/800, sublabel 12/500 gray; segmented (#171213 track,
  radius 18, padding 4, gap 4, items 36 high radius 14 13/800, selected #D2CEC7 / #171213);
  stepper (36dp round #171213 buttons, value 52 wide 16/900); switch (52x30, on #49111C, off
  #6B6868, thumb 24 #D2CEC7); pill (8x14, radius 16, #49111C, 12/800); light button (58 high,
  radius 22, #D2CEC7, dark text); red button (58 high, radius 22, #49111C, light text).
- Light theme: first-redesign light tokens. Footer: 11/600 gray, letter spacing 1 (Menu and
  Settings). Bottom bar unchanged.

### Order of work (one commit each)

1. Shared popup / hold-to-confirm / form components.
2. Menu.
3. Settings (+ restyled confirm dialogs).
4. Single recipe (pizza, dough, drink, bakery, user).
5. Dough maker + hydration editor.
6. Step popup (ready / running / ringing) + recipe step timers + Next step / Done.
7. Dough history.
8. Category picker.
9. Category sheets and dialogs (long-press, new, edit, delete, merge, clear all).
10. History and My recipes pages (+ long-press action sheets, delete, edit).
11. Version 0.0.10, final emulator checks, final list of changes and differences.

### Verification per step

Build + install + unit tests + lint; adb screenshots dark and light; compare with the mockup;
scroll to check header buttons pin and turn glass, and restore at the top; check nothing hides
behind the bottom bar; check popups on a small screen; check the timer rings while the app is
closed at the end.

### Update — Lucifer's reply (27 Dec, 22:55)

- Merge: single dialog as in the picture. Nothing can merge with the Pizza Dough category, and
  the Pizza Dough category has no Delete or Merge button (only Edit). So the merge target list
  excludes the built-in category, and the long-press sheet on Pizza Dough shows Edit only.
- Dough history picture received (`B - Dough history@2x.png`): red header with back circle left
  and "Clear all" pill right (40 high, radius 20, 1dp white border); title "Dough history" on
  2 lines; subtitle "3 doughs you made". "Today" / "Earlier" section titles 22/800. Card radius
  24 #3D3837 padding 16: top row "3 × 16 in · Regular" 20/900 + red pill "62%" right; under it
  the time "01:13" (today) or "Dec 22 · 18:40" (earlier) 12/600 gray; three boxes #242323 radius
  16 (label 11/600 gray, value 22/900 + small "g"); bottom row "Use again →" light button (44
  high, radius 16, #D2CEC7, dark text) + 44dp round dark bookmark button (filled when saved).
  Bottom bar with Menu active.
- The other 7 questions: proceed with the suggested answers (no objection).

### Status log — second redesign (Part B)

All items done on branch `feature/redesign`, one commit per screen/popup, version 0.0.10:

- `b141f1c` shared popup, form and header pieces (RedesignTheme tokens, RedesignForm, RedesignPopup, RedesignPageHeader).
- `5f43e52` Menu screen.
- `b2d6eca` Settings screen.
- `f57f867` step timer popup (ready / running / paused / ringing, range stepper, Next step / Done) + recipe step timers (TimerKeys recipeDoughStep / recipePizzaStep, notifier + receiver).
- `ba9682e` Dough maker screen + hydration sheet (RedesignSlider, RedesignPinnedScaffold scrim).
- `139bcc6` Single recipe screen for all kinds (pizza, dough, drink, bakery, user recipes; RecipeRedesign.kt, note dialog, step timer popup).
- `c6a25ff` Dough history screen (Today / Earlier, cards, Use again, bookmark, swipe delete, Clear all confirm).
- `2d7c641` category picker popup + category sheets and dialogs (long-press action sheet, new category with picture, edit category, confirm delete, single-dialog merge excluding Pizza Dough, confirm clear all; fixed CategoryPictureStore.import which always returned null because decodeStream returns null with inJustDecodeBounds).
- `3000d4e` category picker subtitle shows the item name ("Margherita · pick one or more").
- `e76ec87` History and My recipes pages (All recipes layout, long-press action sheets, Delete from history, Delete user recipe with bookmark/category/history cleanup, Edit opens the edit screen).
- `b117c20` version 0.0.10 (versionCode 10).

Verified on emulator-5554 (dark + light): every screen/popup against the mockups; hold-to-confirm on Clear all, Delete, Merge; category picker (locked Pizza Dough row, live "Done · N selected", new category with picture, edit/remove picture, merge, delete); History delete; My recipes edit + delete; timer rings while the app is closed (alarm notification "TIME'S UP / Step 3 is done" after `am kill`, ringing sheet on relaunch). Tests + lint pass.

Differences from the pictures (reported to Lucifer):
- Hydration editor has no typed input or reset (picture shows −/+, slider, Apply only).
- Dough maker and recipe step text is sentence case.
- Recipe related card titles 22sp (Archivo is wider than the mockup font).
- Recipe step timer popup has a small "Next step" / "Done" link under the note.
- Drink third tile is Strength or Glasses; bakery Storage is its own info card; user recipe steps use timerMinutes * 60.
- Dough history card has "Use again" + bookmark; pinned header scrim added to RedesignPinnedScaffold.
- Category picker subtitle shows the item name; category names are shown as stored.

### Status log — third redesign (Learn tab, made ingredient, list and section pages)

All items done on branch `feature/redesign`, version 0.0.11:

- `104062f` Learn tab, All videos, Articles, lesson video and article reader (shared Learn components in LearnRedesign.kt, LearnListScreens.kt, LearnFilterPopup, article rows/tip blocks, player position callback).
- `51d8d20` made-ingredient page (single recipe page layout) and "You might also like" / "Used in" list pages (All recipes layout).
- `2525258` section pages (All recipes layout, section title split over two lines, Drinks / Bakery old chips in the filter popup as a "Category" group).
- `00be6e3` card name text rules on every photo card (RedesignCardName: no mid-word breaks, scale to fit, one-word names cut after 10 letters + "...", multi-word names at most 3 lines + "...").

Verified on emulator-5554 (dark + light): Learn main (featured, continue watching with seeded half-watched progress, videos row, articles, filter popup with Type / Level, search, chips), All videos (4 videos including featured, Level-only filter), Articles (featured card + rows), Lesson video (hero, tiles, chapters, Open Dough maker, Up next, bookmark tap + long-press picker), Article reader (rows card, tip card, Read next), made-ingredient page (amount slider scales ingredients, storage, tips, Used in row), Used in / You might also like list pages, Quick bake / Drinks section pages with Category filter, card names on Home / related row. Tests + lint pass (143 tests, 0 lint errors).

### Status log — 0.0.12 (drink Units label, age check screen)

- `92108e3` Units label on the left of the ml / fl oz segmented control in the Glasses card on the drink recipe page (content-sized control on the right).
- `1a472e4` Redesigned +18 age check screen (full-screen #242323, red block #49111C to 61% with 36 bottom corners, 140dp light circle with "18+", 40sp/900 title, 13sp/600 subtitle, "Yes, I am" light button + "No" dark button 58 high radius 22, 20 side margins, 10 gap; Yes / No / Back logic unchanged).

Verified on emulator-5554 (dark + light): Classic Martini drink page shows the Units label and ml / fl oz still switches the ingredient amounts; age check opened from Settings (Show alcoholic drinks toggle) and from an alcoholic recipe page; Yes turns the setting on, No turns it off, Back closes the dialog; light theme readable. Tests + lint pass.

### Status log — 0.0.13 (Dessert, Starter and Side dish recipe types)

- `9e6016c` Data: RecipeKind.DESSERT / STARTER / SIDE_DISH, DishRecipe payload, 3 preloaded config files with 6 sample recipes each (18 total), seed loader + version hash, repository section mapping, related recipes, placeholder palettes, RecipeCategory / RecipeTypeFilter / AllRecipesChip enums, database version 9 (`dishJson`, MIGRATION_8_9), tests.
- `3695c76` Recipe page for the new types (DishRecipeContent: 3 tiles, Servings stepper with scaled ingredients, Ingredients, Instructions with step timers, Baking card when oven settings exist, Tips, You might also like; no Pizzas/Size/Thickness card, no Pizza/Dough switch).
- `a4dfca6` Recipes tab rows: Drinks, Bakery, Desserts, Starters, Side dishes (data section when present, otherwise kind row opening All recipes with that chip).
- `966772c` Home circles: Pizza, Spicy, Dough, Bakery, Drinks, Desserts, Starters, Side dishes.
- `336b610` Filter popup Type in 3 rows of 3 and the new All recipes chips.

Verified on emulator-5554 (dark + light): Home circles row (8 circles, Desserts / Starters / Side dishes filter the feed), Recipes tab rows order (Drinks, Bakery, Desserts, Starters, Side dishes), Desserts and Starters section pages (6 recipes each), All recipes (46 recipes, new chips filter to their family), filter popup (3 rows of 3, fits on screen with the Category group on Drinks), Chocolate Brownies page (tiles Prep 15 min / Bake 25 min, Servings 9 → 11 scales amounts, step timer popup, Baking card, Tips, You might also like), Tomato Soup page (Cook tile, no Baking card), Garlic Bread page (Bake tile, Baking card), long-press category picker, Saved card, existing Mojito and Margherita pages unchanged. Tests + lint pass (166 tests, 0 lint errors).

### Status log — 0.1.0 (real content: 2,104 recipes with photos, 138 Learn lessons, made-ingredient catalog removed)

- `c387354` Recipes data: 2,104 real recipes in the nine preloaded files (pizza 201, bakery 226, dough 218, drinks 228, food 267, ingredients 214, desserts 250, starters 250, side dishes 250). Candidate ids, sourceName / sourceUrl / country kept; derivedFields and missingFields stripped; sortOrder renumbered 1..N per file; shared sections and the app section objects kept; `PreloadedRecipeConfigs.toRecipe` copies `sectionIds` for Food / Dough / Ingredient / Dish; `PreloadedAssetsTest` added.
- `6397820` Recipe photos: 2,104 JPEGs in `assets/images/recipes` (53.7 MiB, average 26.8 KB, max 640 px wide); `imageRef` and `heroImageRef` = `file:///android_asset/images/recipes/<id>.jpg`; `PreloadedAssetsTest` checks every photo file.
- `68141f0`, `3bc548e` Photo fixes: 24 impasto.pizza text banners replaced with the site's real dish photos; the Bruschetta sample photo (black-and-white olive grove) replaced with a real bruschetta photo.
- `0c395f3` Made-ingredient catalog removed: MadeIngredientCatalog, feature/ingredient, route, bookmarks, related links and fresh_mozzarella.jpg; database version 10 (`MIGRATION_9_10` deletes MADE_INGREDIENT bookmarks and category items); Recipes rows order A (Recommended, Quick bake, Easy options, All recipes, Drinks, Bakery, Desserts, Starters, Side dishes, Food, Dough, Ingredients); Recipes subtitle is a daily quote (24 quotes, one per day); Settings clear-bookmarks text updated.
- `1c8050f` Learn: lessons.json replaced with 138 lessons (71 videos, 67 articles, 1 featured) across 9 topics (new Cooking, Drinks, Ingredients with their colors); 71 video thumbnails and 28 article images in `assets/images/lessons` (99 JPEGs, 1.6 MB); `Lesson.thumbnail` and `thumbnailUrl` use the local asset; `LessonsTest` updated.
- Release commit: version 0.1.0 (versionCode 14), CHANGELOG 0.1.0.

Verified on emulator-5554 (fresh install after `pm clear com.lux.app`, light + dark): Home with real photos; Recipes rows in order A with real photos; subtitle quote ("Warm oven, warm heart."); recipe pages for all 9 types with photos (Pizza Prosciutto E Funghi, Drink Alexander through the age gate, Bakery Yellow Cake, Dough Neapolitan Pizza Dough, Food Chicken Tikka Masala, Ingredient Bang Bang Sauce, Dessert Tiramisu, Starter Bruschetta, Side dish French Fries); search "pizza" and "Alexander"; filter popup 9 types in 3 rows of 3; All recipes 2104 recipes; Recommended section 237 recipes; Learn 138 lessons, 9 topic chips, All videos 71, video lesson page, article page, article image shown offline in airplane mode; Saved bookmark and category page; note dialog; related cards; step timer 43:00 on Yellow Cake step 7; age gate Yes persists. Tests + lint pass (172 tests, 0 failures, 0 lint errors). Release APK 80,517,015 bytes (LUX-v0.1.0.apk).

### Status log — 0.1.1 (recipe instructions cleanup, duplicate list)

- `1e849a5` Recipe instructions cleaned for all 2,104 preloaded recipes (1,249 changed, 20,196 → 25,752 steps): junk steps removed (FAQ, comments, bios, meta, URLs, health claims, section headings, promos, duplicate NOTE steps, closing fluff); other recipes' steps dropped on 14 multi-recipe pages (Barfi 61 → 12, Granita 37 → 5, Sharbat Nana 24 other-recipe steps, Zefir, Gozinaki, Akwadu, Frozen Bananas, Khiar Shoor, Ghare Ghoroot, Iranian White Cheese, Rose Sharbat Mojito, Thai Iced Tea, Sukuma Wiki, Onion Rings); long steps split to one action per step (max 245 chars, 0 over 250); numbering stripped with short titles kept ("Combine and simmer: ..."); 1,316 tips moved into the Tips field across 689 recipes (appended to existing tips); 2 recipes with no real instructions keep empty steps (Persian Tea with Mint and Dried Lime, Shir Khorma). Only `steps` and `tips` changed; ingredients, amounts, times, titles, descriptions, ids, recipe count (2,104) and schema unchanged.
- `cd3c407` Trim fluff from classic Doogh steps ("That's it. No fancy ingredients..." and "It's the bestest thirst quencher... Enjoy!" removed).
- Duplicate list (not committed; `~/.capy/artifacts/captain-luxy/reports/BUFA-6-duplicate-recipes.md`): 115 duplicate groups covering 275 recipes (8 exact-name, 75 cross-type, 32 near), 131 variant pairs listed separately (gluten-free, sugar-free, vegan, air-fryer, no-knead, etc.), 318 similar-name pairs judged different. No recipes deleted.
- Release commit: version 0.1.1 (versionCode 15), CHANGELOG 0.1.1.

Verified on emulator-5554 (fresh install after `pm clear com.lux.app`, light + dark): Home with real photos; Recipes tab; search "Ghormeh" → Khoresh Ghormeh Sabzi page with 13 clean steps (short titles "Combine and simmer:", "Slow cooking:", "Adjust seasoning:" kept, numbering removed) and appended Tips (Cooling down, Freezing, Remove Limoo Amani, Thawing & Reheating, Wash the herbs, Lavash bread); search "Doogh" → Doogh page with 4 clean steps ("Blitz until done.", "Serve chilled in tall glasses.") in light and dark; search "Challah" → Challah Dough page with 11 short steps (longest source step 1,631 chars split); search "Granita" → Granita page with only the 5 main-recipe steps (other granita recipes dropped) in light and dark. Tests + lint pass (172 tests, 0 failures, 0 lint errors). Release APK versionCode 15, versionName 0.1.1.

### Status log — 0.2.0 (search improvements)

- `9bf4d36` Search engine: `domain/search/` (SearchText, FuzzySearch with match reasons and synonyms, RecipeSearch, LessonSearch, SavedItemSearch, GlobalSearch, IngredientSearch, Synonyms), `SearchHistoryRepository` + DataStore implementation, `NoteRepository.observeAllNotes()`, voice search helper + `<queries>` manifest entry, suggestions / "Did you mean" / reason components, SortFilter + filter popup Sort group, card name highlight, strings, tests.
- `f88cf40` Every search bar wired to the engine with 2-column result grids: Home global search (Recipes / Learn / Saved groups + See all), recent search chips, "Cook with what I have" toggle, voice mic, All recipes, Recipes tab, section pages, Saved, All categories, category page, Learn, All videos, Articles, History, My recipes; `SearchRequests` for See all navigation; tests.
- Release commit: version 0.2.0 (versionCode 16), CHANGELOG 0.2.0.

### Status log — 0.3.0 (welcome flow + profile)

- `4a1e594` Profile data: `UserProfile` (name, picturePath, onboardingDone; `PROFILE_NAME_MAX_LENGTH` 30, `DEFAULT_PROFILE_NAME` "Chef", `displayName`), `UserProfileRepository` + DataStore implementation (keys `profile_name`, `profile_picture`, `onboarding_done`; name trimmed/truncated, blank clears), `ProfilePictureStore` (copy to `filesDir/profile`, max side 512, JPEG 88, openWithRetry, delete only own files), DI binding, `ProfileViewModel`, `ProfileAvatar`, new placeholder `avatar_default.png`, `<cache-path name="profile_photos" path="profile_photo/" />`, profile + onboarding strings (removed `redesign_user_name`), 8 repository unit tests.
- `07cbd94` Welcome flow: `OnboardingViewModel` + `OnboardingScreen` (3 steps, red block fractions 0.4502 / 0.3555 and step 1 30dp above Next, LUX wordmark, glass back circle, progress pill + dots, 40sp title, 13sp subtitle, 62dp outlined name field with "N / 30" counter, 180dp dashed picture circle with camera icon, 52dp Camera / Gallery buttons, Next/Done + Skip, keyboard lifts the button and hides Skip), `LuxApp` gate on `onboarding_done` with background-only loading state.
- `2584b06` Home avatar menu + Edit profile sheet: Home greeting name and avatar from the profile, `ProfileAvatarMenu` popup (8dp below the avatar, left-aligned, dark #171213, 48dp, pencil + "Edit pfp", grows from top-left 160ms), `EditProfileSheet` (picture picker + chooser sheet Camera / Gallery / Remove picture, name field + counter, Save changes; unsaved picture deleted on dismiss; Remove picture only with a custom picture), Menu header + pinned avatars, `RedesignCategoryNameField` field tokens + placeholder/maxLength, public `CategoryPicturePicker`.
- `869e0e5` Release 0.3.0: versionCode 17, versionName 0.3.0, CHANGELOG 0.3.0.

Verified on emulator-5554 (Pixel 9 Pro, 1280x2856 @ 480dpi, dark + light, debug + release APK): fresh install (`pm clear com.lux.app`) opens step 1 with no bottom bar; steps 1/2/3 match the mockups in dark and light (outlined camera icon on step 3); back circle and system back go to the previous step, system back on step 1 leaves the app; name "Ali" typed with counter → Done → Home greeting "Ali" with placeholder; Skip on step 2 → "Chef"; Skip on step 3 with a Gallery picture saves name + picture; Gallery pick shows in the circle and on Home; relaunch goes straight to Home; `pm clear` → welcome again; Home avatar tap → menu 8dp below the avatar left-aligned (x=20, w=112.7, h=48) → Edit pfp → Edit profile sheet → Gallery pick → Save changes → Home avatar updates; dismiss without saving deletes the unsaved file and keeps the old values; Remove picture → Save → placeholder and old file deleted; empty name → "Chef"; Menu header + pinned avatars show the picture; Edit category sheet light theme field now readable; Recipes / Learn / Saved smoke tests pass. Not verified on device: camera shutter capture (the emulator's Camera2 app ANRs on shutter; the intent launches with the FileProvider URI and cancel returns to the sheet cleanly) and the soft-keyboard lift on step 2 (Gboard draws no keyboard in this headless AVD). Tests + lint pass (251 tests, 0 failures, 0 lint errors). Release APK 80,638,523 bytes (LUX-v0.3.0.apk), pre-release v0.3.0, PR #3 (base `feature/search`).

### Status log — 0.3.1 (performance and app size)

- `428cc1d` Images: all 2,104 recipe photos and 99 lesson images converted from JPEG (640 px max) to WebP (longest side 420 px, quality 55, metadata stripped): recipes 53.68 MB -> 33.14 MB, lessons 1.59 MB -> 1.09 MB; hero_margherita.png (1.47 MB) and more_card.png (1.18 MB) -> WebP (43 KB, 44 KB); unused card_spicy_margherita.png deleted; imageRef / heroImageRef in the 9 preloaded JSON files, lessons.json, MenuScreen, MoreCard and PreloadedAssetsTest point to .webp; `.gitattributes` keeps `app/src/main/assets/**` byte-exact; Coil: hardware bitmaps at view size, 20% memory cache, crossfade removed from RecipeCard, HeroCarousel, RedesignComponents, MenuScreen and MoreCard.
- `be24626` Startup and data loading: `SeedRecipeLoader.SEED_VERSION` (-7560323) + `SeedVersionTest`; `RecipeRepositoryImpl.syncPreloaded()` returns without reading or parsing the assets when the stored version matches and preloaded recipes exist; `SeedSynchronizer` + `@ApplicationScope` runs the sync once per process from `LuxApplication.onCreate()`; the five ViewModels (Home, Recipes, AllRecipes, Section, Bookmarks) use `seedSynchronizer.failed` instead of their own init sync; `RecipeDao.observeStamps()` / `getByIds()` + `RoomRecipeDataSource` memoizes decoded recipes by (id, updatedAt, sectionIds) and clears the cache on seed replace; `RecipeRepositoryImpl` shares one `recipes` flow and one `sectionsWithRecipes` flow (`shareIn`, 5 s stop timeout, replay 1) and builds all section lists in one pass.
- `f729d59` Release build: `isMinifyEnabled = true`, `isShrinkResources = true`, proguard rules for kotlinx.serialization and enums; hand-written `app/src/main/baseline-prof.txt` (402 rules: Application/Activity/Hilt, di, data, domain, core, timer and the main feature packages) merged with the library profiles and R8-rewritten by AGP; installed by `androidx.profileinstaller`.
- `6fa6216` Release 0.3.1: versionCode 18, versionName 0.3.1, CHANGELOG 0.3.1.

Before/after (release build, emulator-5554 Pixel 9 Pro, existing data): cold start on Home 1197/1830/997 ms -> 574/781/831/899/898/935/689 ms (median 1197 -> 831 ms; welcome-flow cold start 366-695 ms); janky frames Home scroll 26.8% (95th 129 ms) -> 19.6% (95th 53 ms), Recipes 47.7% (133 ms) -> 15.2% (53 ms), All recipes 67.5% (101 ms) -> 13.0% (36 ms), recipe page 15.6% (48 ms) -> 12.5% (42 ms); TOTAL PSS Home 138 MB -> 77 MB, All recipes 173 MB -> 97 MB, recipe page 160 MB -> 92 MB; Java heap Home 77 MB -> 18.6 MB; APK 80,638,523 -> 41,092,461 bytes (recipes 33.14 MB, lessons 1.09 MB, preloaded JSON 1.26 MB in the APK, dex 2.26 MB, res 0.60 MB, baseline.prof 10 KB); fresh install 10.5 s -> 4.3 s; first launch after install 2.1 s -> 1.3 s. Verified on emulator-5554 with the R8 + baseline release APK (dark + light): fresh install welcome flow, Home, Recipes, Learn, Saved, Menu, search "Prosciutto" -> results, recipe pages of every kind (pizza Prosciutto E Funghi, bakery Yellow Cake, dough Neapolitan, dessert Tiramisu, drink Doogh, ingredient Bang Bang Sauce, food Chicken Tikka Masala), 18+ age gate on Alexander, bookmark -> Saved, lesson video page; tests + lint pass (252 tests, 0 failures, 0 lint errors, 255 warnings).

### Status log — 0.3.2 (search popup, voice search removed, Edit profile)

- `a41275e` Search popup: `feature/redesign/SearchPopup.kt` (SearchPopupPanel — dark #3D3837 / light #E7E3DC, radius 24, soft shadow, grow animation 190 ms from the bar bottom; empty state Recent with Clear + per-row X, Cook with what I have chip, Popular chips; typing state "Did you mean" pill, up to 4 rows with 46dp photo, bold name, "Pizza · 25 min" / "Drink · 5 min · 18+" / "Video · 5 min" / "Article · 4 min read", arrow and "See all N results"; 24dp bottom padding, capped at the space above the keyboard, scrolls when taller; folder thumb fallback for categories without a picture; `SearchFieldActions` / `LocalSearchFieldActions` / `LocalSearchFieldFocus`, `Modifier.searchFieldTap`), `SearchPopupViewModel` (shared last-3 recent searches), `SearchHistoryRepository.clear()` + DataStore implementation, RedesignTheme popup tokens + `popupTitle` / `popupRecentTitle` / `popupBanner` / `popupBannerStrong` type, `recipeKindLabel` / `recipePopupMeta`, `redesign_search_clear` / `redesign_search_popular` / `redesign_search_see_all` / `redesign_search_lesson_video` / `redesign_search_lesson_article` / `redesign_search_dough`, `GlobalSearchResult.recipeCorrection` + `HomeGlobalSearch.recipeCorrection`, `HighlightMatch.kt` (moved `highlightMatch`).
- `a41275e` Wiring: `RedesignHeaderScaffold` hosts the popup (BoxWithConstraints panel position from the pinned search row, scrim below the header, outside tap / back / filter open / row / chip / See all / IME Search close, recent recording, focus recovery when the page swaps its list while typing), `RedesignHomeHeader` + `RedesignSearchField` + `RedesignSearchRow` read `LocalSearchFieldActions` and drop the mic button; Home, Recipes, All recipes, section pages, History, My recipes, Related, Learn, All videos, Articles, Saved, All categories and the old-theme category page (`CategoryScreen` + `components/SearchBar.kt` `onSubmit`) build `SearchPopupContent` from their own search; `LuxNavHost` `onSeeAllResults` opens All recipes with the query; Home loses the under-bar recent chips and ingredient toggle (Cook chip in the popup); `HomeViewModel` drops search history; removed `RedesignSearchSuggestions.kt`, `SearchSuggestions.kt`, `VoiceSearch.kt`, the mic buttons, `redesign_voice_cd` / `redesign_voice_unavailable`, `voiceIcon` and the speech-recognizer `<queries>` block; "Edit pfp" → "Edit profile"; tests for `recipeKindLabel` / `recipePopupMeta`, `searchPopularChips`, `SearchPopupContent.hasTypingContent`, `GlobalSearch` `recipeCorrection`, `SearchHistoryRepository.clear`.
- `6d1eee1` Release 0.3.2: versionCode 19, versionName 0.3.2, CHANGELOG 0.3.2.

Verified on emulator-5554 (Pixel 9 Pro, API 37, 1280x2856 @ 480dpi, fresh install of the release APK, dark + light against the 4 mockups): Home empty popup (Cook chip above Popular, Popular chips in mockup order), typing "margrita" → "Did you mean margherita?" pill + 4 recipe rows (photo, name, "Drink · 5 min · 18+", arrow) + "See all 7 results" (scrolls inside the panel above the keyboard), See all → All recipes with the query, recent pick fills the query, Clear empties Recent, per-row X, filter open closes the popup, scrim tap closes popup + hides keyboard, system back hides the keyboard then closes the popup, IME Search closes the popup + hides the keyboard, Popular chip runs the search, row tap opens the recipe, Learn popup (lesson rows "Video · 16 min" / "Article · 9 min read", "See all 34 results", typing + IME Search), Saved with no matches closes the popup to the page's own empty state, All categories category rows (folder thumb fallback), old-theme category page popup under its search bar, Cook chip on/off (popup closes keeping focus + keyboard, active chip state when blank, typing popup suppressed in ingredient mode), avatar menu "Edit profile", no mic icon on any search bar. Tests + lint pass (257 tests, 0 failures, 0 lint errors). Release APK 41,110,377 bytes (LUX-v0.3.2.apk, sha256 6e732b94ff52581e82a8f7d3800cebe8a8f069c30c344d105564b571a550e0fa), pre-release v0.3.2, PR #5 (base `feature/performance`).

### Status log — 0.4.0 (Persian language + Persian recipes)

- `68f4ce9` Language setting: `AppLanguage` (Match phone / English / فارسی) in `AppSettings`, `SettingsRepository.setLanguage` + SharedPreferences mirror (`lux_locale`, `language_choice`), `core/locale/LuxLocale.kt` (`LuxLanguage`, `resolveLanguage`, `LocalLuxLanguage`, `LocalizedContext`, `Context.localized`, `AppLocaleState`, `localizedForApp`, `LuxLocaleState`, `localizeDigits`), MainActivity localized context / configuration / layout direction, Settings Language block, DoughTimerNotifier and VideoPlayer localized, `LuxLocaleTest`.
- `f2380f8` Persian UI: `values-fa/strings.xml` (939 strings, 22 plurals, 2 arrays — regenerated from 6 translated parts with placeholder / digit / Latin / punctuation checks), Vazirmatn font (6 weights, `res/font/vazirmatn_*.ttf`, OFL licence in `assets/fonts`), `RedesignTypography` / `LocalRedesignType` / `LocalLuxFontFamily` / `LuxTypographyPersian`, `LuxStrings` + `localizeNumber` / `normalizeDigits` / `Int.luxDigits()`, localized `RedesignFormat` / `DoughFormat` / `RecipeFormat` / `BakeryRecipeCalculator` / `DrinkRecipeCalculator`, `LuxMirror.mirrorInRtl()` on chevrons, back icons and sliders, `LuxLocalizedContent` wrapping dialogs, sheets, popups and dropdowns.
- `c4e0ee4` Persian recipes + search: `data/localization/RecipeLocalizer.kt` (loads `assets/translations/recipes_fa.json` — 34,424 English strings → Persian, 2.36M Persian characters; built-in "Pizza Dough" → «خمیر پیتزا» via `LuxStrings`), `RecipeRepositoryImpl` combines raw recipes with `LuxLocaleState.languageFlow` and localizes preloaded recipes (`RecipeOriginals` keeps the English originals), `BookmarkRepositoryImpl` saved items + categories follow the language, `SearchText` folds Arabic/Persian letters (ي→ی، ك→ک، آ→ا، ة→ه، ۀ→ه، ٱ→ا), Persian/Arabic digits, ZWNJ and tatweel, `PersianCollation` (Persian alphabet order) for A–Z, sections and categories, `Synonyms.persian`, `RecipeSearch` / `IngredientSearch` Latin-query fallback to the English originals, `SearchPopup` Popular chips from `search_popular_chips`, `RecipeFormat` converts Persian «درجه» in imperial mode, `PersianSearchTest` (6 tests).
- `2bfb5ae` Persian lessons: `data/localization/LessonLocalizer.kt` (loads `assets/translations/lessons_fa.json` — 937 strings), `LessonRepository.localizedLessons` StateFlow + `findLocalized`, `LessonOriginals` for Latin queries, `LessonSearch` Persian topic field + Latin fallback, `LessonLabels` (topic and level shown via resources; canonical English keys kept for filters), `LearnRedesign` / `LessonScreen` / `EducationViewModel` / `LessonViewModel` / `HomeViewModel` collect localized lessons, Persian-digit timestamps, `PersianLessonSearchTest` (4 tests).
- `1c5f635` Release 0.4.0: versionCode 20, versionName 0.4.0, CHANGELOG 0.4.0.
- `9bda015` Release fix: `res/raw/keep.xml` keeps `@string/section_*` in release builds (found on the release APK: "Recommended / Quick bake / Easy options" showed in English on the Recipes tab) and `rememberSectionTitle` keys on `LocalLuxLanguage` so section titles refresh on language switch.

Verified on emulator-5554 (Pixel 9 Pro, API 37, 1280x2856 @ 480dpi, fresh install of the release APK, Persian dark + light and English): Settings (language open with Match phone / English / فارسی, theme, units), Home (categories, Today's picks, section title «زودپخت»), Recipes («پیشنهاد سرآشپز»، «زودپخت»، «بی‌دردسرها»), search popup (Popular chips مارگاریتا / رول دارچینی / فوکاچا / کیک شکلاتی / زودپخت، Recent «جستجوهای اخیر» + «پاک کن»), «مارگاریتا» → «دستورها (۲۵)» with Persian names and meta, pizza page (ingredients, steps, «پخت» oven card, «فوت کوزه‌گری», related), drink page («سرو»، «طرز تهیه»، «تزئین»), bakery page (ingredients, «سختی»، «آماده‌سازی»، «پخت»), Latin query "lemon" / "mint" in Persian mode returning Persian recipes, did-you-mean «منظورت croissants بود؟», Saved with built-in category «خمیر پیتزا», Learn (Persian topic chips خمیر / سس / پنیر / پخت / نظافت / ابزار, «ویدیو · ۱۰ دقیقه · آسون»), video lesson page (Persian title and description, «سطح آسون», Persian-digit timestamps and chapter labels), article page (Persian title, bullets, «منبع: https://…», «بعدی رو بخون»), empty state «دستوری پیدا نشد»; switching back to English updates every screen instantly with the English content unchanged. Tests + lint pass (271 tests, 0 failures, 0 lint errors). Release APK 43,480,395 bytes (LUX-v0.4.0.apk, sha256 24db5416064be981a840c909b81bc7280a8d5f27a925aff08677293bdb27d122), pre-release v0.4.0, PR #6 (base `feature/search-popup`).

### Status log — 0.5.0 (recipe name popup + swipe between main tabs)

- `6b8dc8b` Recipe names data: `assets/translations/recipe_names.json` (464,021 bytes; 158 countries {fa, code} with Scotland → GB; 2,104 recipes {country, it, fa, ar, es, fr}; fa from `recipes_fa.json`; existing country kept for 1,350, 387 Persian recipes → Iran, rest by dish origin), `domain/model/RecipeNames.kt` (RecipeNameLanguage IT/FA/AR/ES/FR, LocalizedRecipeName, RecipeNameInfo, @Serializable RecipeNameEntry/RecipeCountryEntry/RecipeNamesFile with info(id) and flagEmoji(code)), `data/localization/RecipeNamesLocalizer.kt` (lazy asset load, app-scope warmup), `RecipeDetailViewModel` injects it and exposes `nameInfo`, `RecipeNamesAssetTest` (8 tests).
- `85d784e` Recipe name popup: `feature/recipe/RecipeNamePopup.kt` (RedesignSheet: full title, description, Origin card radius 22dp with flag emoji in 44×30dp rounded box + country, collapsible Translation card radius 22dp — 56dp header with rotating chevron, 5 rows 46dp + 1dp dividers inset 16dp, AnimatedVisibility 220 ms, collapsed on every open, scrollable, bottom padding 140dp), `RecipeRedesign.kt` hero title clickable (`onTitleClick`), `RecipeDetailScreen.kt` `namePopupOpen`, `RedesignCloseButton` size/iconSize params, `RedesignTheme.kt` recipeNameTitle (28sp/31sp Black) + recipeNameDescription (14sp/22sp Medium), strings EN + FA (Origin/خاستگاه, Translation/ترجمه, Italian…French/ایتالیایی…فرانسوی, open/expanded/collapsed descriptions).
- `625f5d7` Swipe between main tabs: `feature/navigation/TabSwipe.kt` (`tabAfterSwipe(current, swipeLeft, rtl)` — step = if (swipeLeft != rtl) 1 else -1; `swipeLeftDecision`; thresholds 72dp distance / 420dp/s velocity; `rememberTabSwipeModifier` parent-level pointer detector), `OverlayBlockers.kt` + `LocalOverlayBlockers`, `RedesignHeaderScaffold` reports search/filter/popup/focused-field state, `LuxNavHost` enables the gesture only on root tabs when the keyboard is closed and no overlay is open and calls `controller.onTabSelected(target, scrollToTop)`, `TabSwipeTest` (5 tests incl. RTL).
- `022fe3d` Release 0.5.0: versionCode 21, versionName 0.5.0, CHANGELOG 0.5.0.
- `1960ad0` Release fix: once a horizontal swipe is recognised, remaining moves are consumed ahead of the children in the Initial pass so a pressed card cancels its tap (swiping across the Learn featured lesson card used to open the lesson instead of switching tabs); children that consumed first (horizontal rows, carousels) still cancel the swipe.

Verified on emulator-5554 (Pixel 9 Pro, API 37, 1280x2856 @ 480dpi, fresh install of the release APK, English + Persian, dark + light): popup opened from the hero title on all nine recipe kinds with full name, description, Origin card (flag + country) and collapsed Translation card — pizza Prosciutto E Funghi Pizza → Italy, drink Doogh → Iran, bakery Back-to-Basics Yellow Cake → USA, dough Neapolitan Pizza Dough (62% Hydration) → Italy, food Chicken Tikka Masala → India, ingredient Bang Bang Sauce → USA, dessert Tiramisu → Italy, starter Bruschetta → Italy, side dish French Fries → Belgium — each expanded to the five names (Italian, Persian, Arabic, Spanish, French); English dark + light and Persian dark + light match the 6 mockups (RTL sheet, Persian title/description, خاستگاه / ایتالیا, ترجمه with five rows and Persian labels); user recipe (debug build) shows name and description only; close via X, dimmed background and system back; swipe English Home → Recipes → Learn, Recipes → Learn, Learn boundary stays, Recipes carousel and Home circles row consume the swipe (stay put), vertical scroll untouched, Learn featured-card swipes switch tabs without opening the lesson; swipe Persian Home left → Saved → Menu, Menu right → Saved → Home → Recipes → Learn, Learn boundary, Recipes → Learn, featured-card swipes switch tabs without opening the lesson. Tests + lint pass (284 tests, 0 failures, 0 lint errors). Release APK 43,620,770 bytes (LUX-v0.5.0.apk, sha256 0a6feb8a6d9e27126ad6edd880eea538c0edae201cdf84a3ef8cda7bcbe1f285), versionCode 21 / versionName 0.5.0, pre-release v0.5.0, PR #7 (base `feature/persian`).

### Status log — 0.5.1 (bug-fix round: swipe direction, Persian layout, translations, article links)

- `ad758de` Swipe direction: `TabSwipe.kt` `tabAfterSwipe(current, swipeLeft)` drops the RTL flip (left swipe → next tab in bottom-bar order Menu → Saved → Home → Recipes → Learn, right → previous, stops at the ends); `rememberTabSwipeModifier(enabled, onSwipe)` no longer takes `rtl`; `LuxNavHost` updated; `TabSwipeTest` rewritten (5 tests: left next, right previous, Persian same physical direction, every tab steps through bottom-bar order, distance/velocity thresholds).
- `a742ea2` Home drops the Spicy circle: `HomeCircle.SPICY` removed from `RedesignFormat.kt` (matches no longer has a SPICY branch), `HomeRedesign.kt` placeholderKind, `HomeRedesignTest` (`homeHasNoSpicyCircle`, order without Spicy) and `RedesignFormatTest`; spicy search tag/synonyms untouched.
- `e59044a` Profile picture on the Menu tab: `MenuScreen` takes `profile` + `profileViewModel` (from `MenuRoute`), `HeaderAvatar` and `PinnedAvatar` are clickable and report their own `boundsInWindow` on tap → `ProfileAvatarMenu` ("Edit profile", now `internal` in `RedesignHeader.kt`) → `EditProfileSheet`; LTR + RTL.
- `e647a8d` Persian layout fixes: Menu cards grow with their text (`heightIn(min)` + `SpaceBetween`, subtitles maxLines 2, DoughMakerTile/SmallTile/NewRecipeTile/SettingsTile); Home header `heightIn(min)` so the search pill keeps 52dp; `RedesignSlider` rewritten for RTL without `mirrorInRtl` (explicit `rtl`, `snap()` inverts the fraction, fill from the thumb to the right end, ticks on the unfilled side, thumb placed with a direction-independent `layout` at `thumbCenterX`); `StepTimerSheet` scrollable middle with adaptive ring (`BoxWithConstraints` + measured step text, ring 150–260dp) and pinned Start/Stop/Resume button, Pause / Next step / Done links and permission notes (`heightIn(max)` when not tall); search popup positioned from the measured search bar (`SearchBarBounds` + `LocalSearchBarBounds`, header field and overlay row each report `boundsInRoot`, panel top = max(pinned top + bar height, measured bar bottom) + gap); filter popup sharp button and arrow placed with `Modifier.placeAt` (absolute px from the filter button bounds) and panel bounded to `maxHeight - panelTop - navBottom - bottomBar(66) - 20 - 8`, groups scroll, Apply pinned.
- `3450c25` Persian translations for preloaded food/ingredient content: `RecipeLocalizer.kt` now delegates to `RecipeContentLocalizer(dictionary)` which localizes `userRecipe` of preloaded recipes (`UserRecipeData` steps, food/drink/bakery/dough/ingredient payloads, ingredient names, dough rows, storage) while user-created recipes stay untouched; `PersianRecipeContentTest` (5 tests: all 2,104 preloaded recipes show Persian ingredients and steps for every kind, dictionary checks for food / ingredient / dough, user recipe untouched).
- `2a41fe2` Tappable links in Learn articles: `LinkedText.kt` (`urlRanges` + `LinkedText` with `LinkAnnotation.Url` + `TextLinkStyles` underline in `ringProgress` / `onRed`), applied to article headings, text, bullets, tips, link rows and video descriptions in `LearnRedesign.kt` and `LessonScreen.kt`; `LinkedTextTest` (5 tests, 67 URLs across lessons.json).
- `1a1f138` Release 0.5.1: versionCode 22, versionName 0.5.1, CHANGELOG 0.5.1.

Verified on emulator-5554 (Pixel 9 Pro, API 37; 1080x2340 @ 420dpi — Lucifer's phone size — and default 1280x2856 @ 480dpi, debug build, then fresh install of the release APK; English + Persian, dark + light): Home has no Spicy circle in EN/FA and the other circles still filter (دسر، نوشیدنی، شیرینی، خمیر، پیتزا); FA swipe Home → left → Recipes → left → Learn (stops), right → Recipes → Home → Saved → Menu (stops); EN swipe Home → left → Recipes, Recipes → right → Home → right → Saved; Menu cards fully visible EN/FA light + FA dark and at font_scale 1.15 (EN + FA); Home search bar full 52dp FA light/dark + EN light, header collapses to the pinned bar, Home search popup opens below the bar (FA dark); Menu header avatar (FA light, EN light) and pinned avatar (EN) open the "Edit profile" menu and Edit profile sheet; sliders FA dough maker (count 3 → drag left → 4, tap right end → 1, size tap left end → 18in) and hydration sheet 62% with thumb on the fill edge, min right / max left, ticks on the unfilled side; EN sliders unchanged (drag 3 → 4, fill from left); timer sheet FA recipe step (no timer → Next step button), dough maker step 5 (10 min ring fully visible), step 6 (1–3 hours range + ring + stepper + Start + note + Next step + both permission notes all visible), running (۱:۵۹:۵۸, Pause + Next step), paused (۱:۵۸:۳۳, Resume + Stop timer + Next step), EN step 6 at 1080x2340 and FA at default 1280x2856; FA food (Chicken Tikka Masala: روغن مایع، کره، پیازها، فلفل قرمز + 9 Persian steps), made ingredient (Bang Bang Sauce: حبهی سیر، زنجبیل، فلفل تند قرمز، کرهی بادامزمینی ترد، steps + نگهداری) and dough (Neapolitan 62%) recipes show Persian ingredients and steps; search popup FA Recipes recent + typing results, FA section page ("bang"), FA Home dark; filter popup FA Recipes light/dark (sharp button + arrow on the left, groups scroll, Apply pinned → selects Food → Apply closes and filters, active filter button), FA Saved, FA default 1280x2856, EN light (sharp button + arrow on the right, Apply reachable); Learn tab filter button sits on the left in FA like Recipes; Learn article links underlined in accent colour, wrap in EN and FA, tapping opens Chrome (FA Basic New York-Style Pizza Dough, EN same article); release APK fresh install: onboarding → Home dark EN at default size. Tests + lint pass (294 tests, 0 failures, 0 lint errors). Release APK 43,620,682 bytes (LUX-v0.5.1.apk, sha256 d00ed87c0a458f24f8172bf4f04b9936117802e9742d64a633e4aade164ebcde), versionCode 22 / versionName 0.5.1, pre-release v0.5.1, PR #8 (base `feature/recipe-name-popup`).

### Status log — 0.5.2 (Lucifer's second bug list: recipe page polish, name popup, Home circles, Persian search in English, swipe in Persian, footer)

- `d95643e` Swipe direction in Persian: `TabSwipe.kt` `tabAfterSwipe(current, swipeLeft, rtl = false)` with `step = if (swipeLeft != rtl) 1 else -1` (English left → next, right → previous; Persian right → next Home → Recipes → Learn, left → previous Home → Saved → Menu, stops at the ends); `LuxNavHost` reads `LocalLuxLanguage.current.isRtl` for the swipe and mirrors `forwardDirection` / `popDirection` (now `internal`, take `rtl`) so tab switches and pushed pages slide with the finger in RTL; `TabSwipeTest` rewritten (7 tests incl. `rtlComesFromTheAppLanguage`).
- `b9cdd03` Home circles — All first, Dough last: `HomeCircle.ALL` ("All" / «همه», `R.string.redesign_all`) added first, `DOUGH` moved last (`RedesignFormat.kt` order All, Pizza, Bakery, Drinks, Desserts, Starters, Side dishes, Dough; `ALL.matches` true); `HomeScreen` default `selectedCircle = HomeCircle.ALL`; `HomeUiState.buildHomeFeed` for ALL uses `mixedPicks` (one recipe per kind in `ALL_PICKS_KIND_ORDER`: pizza, drink, dessert, …) with rows showing every recipe; `HomeRedesign.HomeCirclesRow` gives ALL a 2×2 photo collage (`ALL_CIRCLE_KINDS` = Pizza, Drinks, Desserts, Bakery) rendered by `RedesignCategoryCircle` (`imageModel is List<*>`) via new `RowScope.CollageCell`; tests in `HomeRedesignTest` (order, All matches/mixed picks, All search + filters) and `RedesignFormatTest`.
- `2d02e76` Recipe page fixes (Tasks 1–4): `RedesignStatTiles` tiles `heightIn(min = height)` + `.padding(horizontal = 6.dp, vertical = 10.dp)`; `RedesignRecipeHero` `.heightIn(min = 420.dp)`, bottom column padding top 20 dp as well, whole hero clickable (`onHeroClick`, `onClickLabel` = `recipe_name_open_cd`, `Role.Button`, no indication) and title-only click removed (`RecipeDetailScreen` passes `onHeroClick`); `RecipeNamePopup` `FlagBadge` measures the emoji unbounded (`wrapContentSize(Alignment.Center, unbounded = true)` + `onSizeChanged`) and scales it with `internal fun flagFitScale(glyphW, glyphH, boxW, boxH)` (min ratio, capped at 1) inside the 44×30 rounded box; new `RecipeNameFlagTest` (4 tests).
- `2bbf933` Persian queries in English mode: `RecipeSearch.isPersianQuery(query)` (Arabic-script letters, no Latin), `@Volatile var persianContent: ((Recipe) -> Recipe)?` registered in `RecipeRepositoryImpl.init` (`localizer.localize(recipe, LuxLanguage.PERSIAN)`), cached per recipe list (`PersianCopies`), English mode + Persian query searches those Persian copies with `Synonyms.persian` (tag "fa") and maps hits back to the English recipes; Latin-in-English and Persian-in-Persian unchanged. Font fallback: `RedesignTheme.kt` `String.hasArabicScript()` + `@Composable @ReadOnlyComposable fun luxInputFontFamily(text)` (Vazirmatn when Archivo is active and the text has Arabic-script letters), applied to `RedesignSearchField`, `HomeSearchField`, `SearchBar`, `RedesignCategoryNameField`, `FormTextField`, `OnboardingNameField`, `RedesignNoteDialog`, `RecipeNoteDialog`. New `PersianQueryInEnglishModeTest` (7 tests) + `RedesignFormatTest.arabicScriptDetectionPicksVazirmatnForPersianText`.
- `3d3e791` Footer stays English in Persian: `values-fa/strings.xml` `app_footer` and `settings_footer` set to "A LUX PROJECT . MADE BY LUCIFER" (kept as entries so lint MissingTranslation stays clean).
- `29e7a7b` Release 0.5.2: versionCode 23, versionName 0.5.2, CHANGELOG 0.5.2.

Verified on emulator-5554 (Pixel 9 Pro, API 37; 1080x2340 @ 420dpi — Lucifer's phone size — and default 1280x2856 @ 480dpi; release build installed over 0.5.1 and then fresh install of LUX-v0.5.2.apk: onboarding → Home dark EN; English + Persian, dark + light, font_scale 1.15): FA Home circles همه، پیتزا، شیرینی، نوشیدنی، دسر … پیش‌غذا، مخلفات، خمیر (All first and selected by default with a 2×2 collage; Today's picks pizza + drink + dessert mixed; Dough last, row scrolls both ways); FA swipes Home → right → Recipes → right → Learn (stops), Learn → left → Recipes → Home → Saved → Menu (stops), EN Home → left → Recipes, right → Saved; recipe pages FA (پیتزای پروشوتو و قارچ، پای خامه و شکر، فراپه‌ی کارامل) hero fits title + description with bottom padding, tiles padded (label/value/unit not touching the edges), popup opens from a tap on the photo, US flag whole; EN recipe (Prosciutto E Funghi Pizza) + 115 % EN and FA (light) hero + tiles fit, US/Italy flags whole; flag tour EN dark across Spain, USA, Mexico, UK, France, Turkey, Japan, Iran, Italy, India — all flags whole in the Origin card (`flags_montage_en.png`); pinned Back and Save work on the hero without opening the popup (Save toggles to filled, unsaved again); EN Home search with the Persian recent query «مارگاریتا» shows the Persian text in Vazirmatn and Recipes (32) with English results (Margarita, Christmas Margarita, Grand Margarita, Naan Bread Margherita Pizza with Prosciutto), See all → All / 32 recipes in English, opening Naan Bread Margherita Pizza with Prosciutto works; Recipes tab search «مارگاریتا» → English results with "In description" reasons; FA mode search unchanged (popular chip «مارگاریتا» → دستورها (۳۲)); Menu and Settings footers show "A LUX PROJECT . MADE BY LUCIFER" in FA (dark); light theme EN Home + recipe + popup and FA recipe + popup; default 1280x2856 FA light Home + recipe + popup, FA dark recipe, EN dark Home + recipe; fresh release install → onboarding → Home dark EN (All circle first). Emulator restored to 1280x2856 @ 480dpi, font_scale 1.0, dark. Tests + lint pass (310 tests, 0 failures, 0 errors; 0 lint errors, 248 warnings, 1 hint). Release APK 43,637,006 bytes (LUX-v0.5.2.apk, sha256 74a3ba33c4398573e50d4593e378c8f7272d40d09464050139cdfc2ef6bef378), versionCode 23 / versionName 0.5.2, pre-release v0.5.2, PR #9 (base `feature/bugfixes`).
