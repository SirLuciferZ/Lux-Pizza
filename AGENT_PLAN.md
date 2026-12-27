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
| Phase 4 — strict review | Not started | |
| Phase 5 — final report | Not started | |
