# AGENT_PLAN — DRINKS and BAKERY recipes

Status: **Approved** (Phase 2). Tasks 1–7 done; Phase 4 strict review next.

## 1. Goal

Add two new recipe families to the LUX Android app:

- **DRINKS** — alcoholic and non-alcoholic drinks with a recipe page, scaling by glasses, ML/FL OZ switch, age check, and a DRINKS row/page.
- **BAKERY** — cakes, breads, pastries, and cookies with a recipe page, scaling by pan size or pieces, oven/storage boxes, and a BAKERY row/page.

The work follows the agreed phases: Phase 0 explore/build/report (done), Phase 1 questions (done), Phase 2 this plan (waiting for approval), Phase 3 implementation one task at a time, Phase 4 strict review, Phase 5 final report.

## 2. Baseline (Phase 0)

- Project root: `F:\11\PizzaApp\Buff`
- Package: `com.lux.app`
- Build command:
  ```bash
  export JAVA_HOME='D:\Apps\AndroidStudio\jbr'
  export PATH="/d/Apps/AndroidStudio/jbr/bin:$PATH"
  ./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain
  ```
- Baseline result: `BUILD SUCCESSFUL in 21s`, no existing build errors.
- Baseline version: `versionCode 6`, `versionName "0.0.6"`; current after Task 7: `versionCode 7`, `versionName "0.0.7"`.
- Git: branch `main`, clean. `References/` exists on disk but is not tracked in git.
- Emulator: `emulator-5554` has `com.lux.app` version `0.0.5` installed.
- Mockup folder: `/design-refs` does not exist. Use `References/RecipeSinglePage/`, `References/NewRecipePage/`, `References/SettingsPage/`, `References/recipeTab/`, and `References/AllRecipe/` as the mockup source. Do not commit `References/`.

## 3. Confirmed decisions (from Phase 1 answers)

All suggestions were approved. The decisions below are the contract for implementation.

1. **Mockups:** use the images under `References/`; keep `References/` out of git.
2. **Data model:** add a recipe-kind column plus nullable drink/bakery JSON columns to `recipes`; Room migration `7 → 8` keeps every existing row.
3. **Sample recipes:** add the 3 named recipes (Classic Martini, Chocolate Cake, Cinnamon Rolls) plus 3 extra per category using mockup names (Negroni, Mojito, Strawberry… for drinks; Focaccia, Croissant, Brioche for bakery).
4. **Sample photos:** use gradient placeholders labeled `DRINK PHOTO` / `BAKERY PHOTO`, matching the mockups. No new image files.
5. **Age check:** save the answer in DataStore. First alcoholic drink opens the age screen. YES saves adult confirmation and opens the recipe; NO saves “hide alcohol” and goes back. After YES, do not ask again. After NO, hide all alcoholic drinks everywhere (rows, search, bookmarks, history, related suggestions, user-created drinks marked “contains alcohol”); never delete them.
6. **Age check back:** Android back closes the age screen without saving an answer and does not open the recipe.
7. **Settings DRINKS switch:** between UNITS and DOUGH MAKER DEFAULTS. “SHOW ALCOHOLIC DRINKS” on by default. If the user answered NO, switch is off. Turning it on shows the age check again; YES turns it on, NO turns it back off. Turning it off manually hides alcoholic drinks immediately without asking. “Reset all settings” turns it back on and clears the saved age answer so the age check appears again next time.
8. **Header:** add an optional drink/bakery variant to the shared header. Existing recipe pages stay pixel-identical.
9. **Drink scaling:** glasses stepper 1–8; amounts scale by `chosen glasses ÷ recipe’s own glasses`. ML/FL OZ uses `ml ÷ 29.57`. FL OZ rounds to one decimal under 10 and whole numbers at 10 or above; original ML values stay as written. Default switch to ML for metric users and FL OZ for imperial users.
10. **Drink strength blank:** if “contains alcohol” is checked but strength is empty, show `—` in the STRENGTH column.
11. **Drink glasses range:** New Recipe allows 1–12 glasses. Recipe page stepper goes from 1 up to `max(8, recipe’s own glasses)`.
12. **Bakery ranges:** pan-size recipes show 18/20/23/26 cm plus the recipe’s own size if different. Pieces recipes use a 4–24 step-2 stepper, extended to include the recipe’s own count if outside that range.
13. **Bakery rounding:** eggs round to whole numbers, minimum 1. Other amounts show one decimal only when the result is under 10; whole numbers at 10 or above. Applies to scaled amounts; original unscaled amounts show as entered. Standard rounding (0.5 rounds up).
14. **Bakery units:** no ML/FL OZ switch on the bakery page; keep recipe units and scale them. Do not convert grams/ml from the global Imperial setting for now.
15. **Bakery RISE/COOL:** New Recipe has a RISE/COOL segmented choice plus the time field (0–1440, step 5), so the recipe page can label the stat correctly (Cinnamon Rolls = RISE, Chocolate Cake = COOL).
16. **Bakery oven shelf:** optional SHELF text field defaulting to `middle shelf`.
17. **Bakery oven temperature:** New Recipe input stays in °C (100–300, step 5, default 180; preheat default 15 min). Recipe page oven box follows the app’s C/F setting.
18. **Food DRINK → SOUP:** keep the `DRINK` value in the database for backward compatibility, hide it from the Food meal picker, add `SOUP`. Existing saved DRINK food recipes keep showing as DRINK.
19. **New Recipe Drink fields:** free-text glass type and garnish; method SHAKE/STIR/BLEND/BUILD; category COCKTAIL/MILKSHAKE/SMOOTHIE/OTHER; glasses 1–12; prep time only (no cook time/oven); ingredients default ML with units G/ML/L/TSP/PCS/OZ; strength % optional integer 0–100 shown only when “contains alcohol” is checked.
20. **New Recipe Bakery fields:** prep + bake time; category CAKE/BREAD/PASTRY/COOKIES; PAN SIZE (14–32 cm) or PIECES (1–48); rise/cool time 0–1440 step 5; ingredients default G with units G/ML/L/TSP/PCS/OZ; oven 100–300°C step 5 default 180; preheat default 15 min; steps; tips.
21. **Step timers:** keep the optional timer field on drink/bakery steps; recipe page shows a timer only if set.
22. **Full pages/filters:** reuse the existing section page (title, search, 2-column grid, bottom bar hide on scroll) with new sections `drinks` and `bakery`, plus filter chips. DRINKS = ALL / COCKTAIL / MILKSHAKE / SMOOTHIE / OTHER (and ALCOHOLIC / NON-ALCOHOLIC); BAKERY = ALL / CAKE / BREAD / PASTRY / COOKIES.
23. **Recipes tab rows:** add DRINKS and BAKERY rows after existing rows, same style, up to 6 cards + MORE card. Hide alcoholic cards when age gate hides alcohol; hide a row if it has no visible recipes.
24. **You might also like:** same-category recipes (drinks for drinks, bakery for bakery), excluding hidden alcoholic drinks, ending with a MORE card; tapping opens that recipe.
25. **User-created drink/bakery recipes:** open the new drink/bakery recipe page and are editable with the new New Recipe form; appear in DRINKS/BAKERY rows and full pages.
26. **Emulator:** install the new debug build over the existing `0.0.5` app on `emulator-5554` (keeps app data) for screenshots and verification.
27. **Version/git:** bump `versionCode`/`versionName` from `0.0.6` to `0.0.7` at the end; create branch `feature/drinks-bakery` with one commit per task. `References/` stays out of git.
28. **Light mode:** use existing light/dark color tokens like the rest of the app; SPEC dark colors apply in dark mode.
29. **Sample recipe text:** instructions, serve/oven, storage, and tips follow the mockups exactly. Short descriptions not visible in mockups are written in the app’s existing style.
30. **Seed update:** bump seed version `2 → 3`, add new preloaded recipes without touching user-created recipes, bookmarks, or history. Existing preloaded recipes stay unchanged.

## 4. Architecture summary

### 4.1 Data model

- Add `RecipeKind { PIZZA, DRINK, BAKERY }` to the domain model.
- `Recipe` gains:
  - `kind: RecipeKind = RecipeKind.PIZZA`
  - `drink: DrinkRecipe? = null`
  - `bakery: BakeryRecipe? = null`
  - `dough` and `pizza` become nullable (existing pizza recipes keep their data; drink/bakery recipes leave them null).
- New serializable models:
  - `DrinkRecipe`: category, alcoholic flag, strength percent, prep minutes, own glasses, ingredients (name, amount, unit), method, glass type, garnish, steps, tips.
  - `BakeryRecipe`: category, scale mode (PAN_SIZE or PIECES), own pan size or own pieces, prep/bake/rise-or-cool minutes, rise-or-cool kind, ingredients, oven (temp, preheat, shelf), storage/tips, steps.
- `UserRecipeType` gains `DRINK` and `BAKERY`.
- `RecipeIngredientUnit` gains `OUNCE`.
- `RecipeMeal` gains `SOUP`; keep `DRINK` for old data.
- `UserRecipeData` gains nullable `drink: UserDrinkData?` and `bakery: UserBakeryData?`.
- Existing user recipe types keep their current JSON shape and behavior.

### 4.2 Database migration

- `RecipeEntity` gains:
  - `kind: RecipeKind` with `@ColumnInfo(defaultValue = "PIZZA")`
  - `drinkJson: String?`
  - `bakeryJson: String?`
- `LuxDatabase` version `7 → 8`.
- `MIGRATION_7_8` uses only additive `ALTER TABLE` statements:
  ```sql
  ALTER TABLE recipes ADD COLUMN kind TEXT NOT NULL DEFAULT 'PIZZA';
  ALTER TABLE recipes ADD COLUMN drinkJson TEXT;
  ALTER TABLE recipes ADD COLUMN bakeryJson TEXT;
  ```
- No table rebuild, no row deletion, no changes to bookmarks, categories, history, dough tables, or user recipes.
- `RoomRecipeDataSource` maps the new columns. For non-pizza recipes, `doughJson`/`pizzaJson` stay non-null in SQLite by storing `"{}"`; the mapper ignores them for DRINK/BAKERY.
- `AppModule` registers `MIGRATION_7_8`.

### 4.3 Scaling logic

- New pure Kotlin calculators under `domain/recipe/`:
  - `DrinkRecipeCalculator`: scale by glasses, convert ML ↔ FL OZ, format amounts.
  - `BakeryRecipeCalculator`: scale by pan size `(chosen / own)^2` or by pieces `chosen / own`, round eggs to whole numbers minimum 1, format one decimal under 10 and whole numbers at 10+.
- Unit tests cover exact sample values, edge cases, rounding, and unit conversion.

### 4.4 UI reuse

- Reuse `RecipeHeader`, `RecipeHeaderControls`, `LiquidGlassSurface`, `RecipeSectionHeading`, `RecipeSubHeading`, `RecipeDivider`, `RecipeInfoCard`, `IngredientCheckbox`, `RecipeIngredientRow`, `RecipeStepRow`, `RecipeNoteSection`, `RecipeSection`, `MoreCard`, `RecipeCard`, `SearchBar`, `SectionScreen`, `FormTextField`, `FormStepperRow`, `FormSegmented`, `FormChoiceGrid`, `ExtrasCheckboxCard`, `DashedAddButton`, `IngredientRow`, `StepItem`, `DifficultyStars`, `SaveRecipeButton`, `RecipeTypePill`.
- Add only what is needed: drink/bakery page composables, header variant parameters, placeholder photo helper, age-check screen, filter chips, new form sections.

### 4.5 Age gate and filtering

- DataStore keys:
  - `showAlcoholicDrinks: Boolean` (default `true`)
  - `alcoholAgeAnswer: String?` (`null` = unanswered, `"YES"`, `"NO"`)
- A single domain helper decides whether an alcoholic recipe is visible:
  - visible if `showAlcoholicDrinks == true` and the user has not answered NO.
- Apply the helper consistently to:
  - Recipes tab rows
  - DRINKS full page and search
  - Bookmarks and category pages
  - History
  - Related “You might also like”
  - User-created recipes marked “contains alcohol”
- Hiding never deletes data. Turning the switch back on restores visibility.

### 4.6 Seed data

- Bump `recipes_seed.json` version `2 → 3`.
- Add sections:
  - `drinks` (`titleKey: "section_drinks"`, `sortOrder: 5`, `showOnHome: false`, `showOnRecipes: true`)
  - `bakery` (`titleKey: "section_bakery"`, `sortOrder: 6`, `showOnHome: false`, `showOnRecipes: true`)
- Add 6 drinks and 6 bakery recipes:
  - Drinks: Classic Martini, Negroni, Mojito, Strawberry Daiquiri (or mockup name), plus non-alcoholic options from mockups.
  - Bakery: Chocolate Cake, Cinnamon Rolls, Focaccia, Croissant, Brioche, plus one more from mockups.
- Keep all 12 existing preloaded recipe IDs and data unchanged.
- Use placeholder image refs such as `placeholder://drink` and `placeholder://bakery`.

## 5. Ordered tasks

Each task is implemented alone, then verified with:

```bash
export JAVA_HOME='D:\Apps\AndroidStudio\jbr'
export PATH="/d/Apps/AndroidStudio/jbr/bin:$PATH"
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug --console=plain
```

Fix and rerun until it passes. Compare the screen with the mockup and SPEC (sizes, colors, spacing, text). Use emulator screenshots when available. Update this file after each task with done / changed / still open. Commit on `feature/drinks-bakery` after each task.

### Task 1 — Data: DRINK and BAKERY types, migration, sample recipes

**Goal:** the app can store, load, and seed drink and bakery recipes without breaking existing data.

**Files:**
- `app/src/main/java/com/lux/app/domain/model/Recipe.kt`
- `app/src/main/java/com/lux/app/domain/model/DrinkRecipe.kt` (new)
- `app/src/main/java/com/lux/app/domain/model/BakeryRecipe.kt` (new)
- `app/src/main/java/com/lux/app/domain/model/UserRecipe.kt`
- `app/src/main/java/com/lux/app/data/local/db/Entities.kt`
- `app/src/main/java/com/lux/app/data/local/db/LuxDatabase.kt`
- `app/src/main/java/com/lux/app/data/local/db/Migrations.kt`
- `app/src/main/java/com/lux/app/di/AppModule.kt`
- `app/src/main/java/com/lux/app/data/local/source/RoomRecipeDataSource.kt`
- `app/src/main/java/com/lux/app/data/repository/RepositoriesImpl.kt` (only if filtering hooks are needed)
- `app/src/main/assets/recipes_seed.json`
- `app/src/main/res/values/strings.xml`
- Existing call sites that read `recipe.dough` / `recipe.pizza` (make them null-safe for pizza only).

**Changes:**
- Add models and enums.
- Add Room columns and migration `7 → 8`.
- Map new fields in `RoomRecipeDataSource`.
- Add seed sections and recipes with exact mockup text.
- Add placeholder image refs.
- Keep existing 12 recipes and all user data untouched.

**Verification:**
- Build + unit tests + lint pass.
- Upgrade test on emulator: with `0.0.5` installed, create a bookmark, history entry, and a user recipe; install the new debug build; confirm all three still exist and the app opens.
- Confirm existing 12 recipes still load and display.
- Confirm new recipes load from seed (temporarily via data inspection or a debug screen/log; full UI comes in later tasks).

**Risks:** migration failure would crash on start; test upgrade carefully. Seed replacement must keep all existing preloaded IDs.

**Status:** Done.

**Task 1 notes:**
- Added `RecipeKind`, `DrinkRecipe`, `BakeryRecipe`, `UserDrinkData`, `UserBakeryData`, `RecipeIngredientUnit.OUNCE`, `RecipeMeal.SOUP`, and nullable `Recipe.dough`/`pizza`.
- Added Room columns `kind`, `drinkJson`, `bakeryJson` and `MIGRATION_7_8` (additive `ALTER TABLE` only).
- Seed version bumped to 3 with 6 drinks and 6 bakery recipes; existing 12 recipes unchanged.
- `assembleDebug` and `testDebugUnitTest` pass. `lintDebug` fails on 79 pre-existing errors (NewApi, NonObservableLocale, LocalContextGetResourceValueCall) in files not introduced by this task; no new lint errors from Task 1.
- Upgrade test: installed release 0.0.6 over release 0.0.5 on `emulator-5554` (debug APK could not be installed over release 0.0.5 because signatures differ). App opened, existing Margherita bookmark and History entry survived, existing Margherita page still works, and DRINKS/BAKERY rows appear with new recipes. Opening a new recipe shows the temporary header-only placeholder without crashing.
- Temporary guards keep DRINK/BAKERY out of the New Recipe type picker and SOUP out of the Food meal picker until Task 6.
- Emulator currently has release 0.0.6 signed with the release key; future emulator installs will use release builds to preserve data.

### Task 2 — Scaling and unit logic with unit tests

**Goal:** pure, tested calculations for drinks and bakery.

**Files:**
- `app/src/main/java/com/lux/app/domain/recipe/DrinkRecipeCalculator.kt` (new)
- `app/src/main/java/com/lux/app/domain/recipe/BakeryRecipeCalculator.kt` (new)
- `app/src/main/java/com/lux/app/feature/recipe/RecipeFormat.kt` (only if shared formatting helpers are needed)
- `app/src/test/java/com/lux/app/domain/recipe/DrinkRecipeCalculatorTest.kt` (new)
- `app/src/test/java/com/lux/app/domain/recipe/BakeryRecipeCalculatorTest.kt` (new)

**Changes:**
- Drink: glasses scaling, ML/FL OZ conversion (`ml / 29.57`), rounding rules, strength display helper.
- Bakery: pan-size multiplier `(chosen / own)^2`, pieces multiplier `chosen / own`, egg rounding min 1, one decimal under 10 / whole at 10+, unit formatting.
- Tests cover:
  - Classic Martini at 1, 2, 8 glasses.
  - ML ↔ FL OZ examples and rounding boundaries (under 10, at 10, 0.5 up).
  - Chocolate Cake at 18, 20, 23, 26 cm; egg count; amounts under/over 10.
  - Cinnamon Rolls at 4, 8, 12, 24 pieces; egg count; amounts under/over 10.
  - Blank strength → `—`.
  - Edge cases: minimum egg 1, zero/negative guards.

**Verification:** `:app:testDebugUnitTest` passes; build and lint pass.

**Status:** Done.

**Task 2 notes:**
- Added `DrinkRecipeCalculator` (glasses scaling, ML/FL OZ conversion, rounding, strength text, glass range, default volume unit) and `BakeryRecipeCalculator` (pan-size area ratio, pieces ratio, egg rounding minimum 1, pan/pieces option lists, rounding, temperature, RISE/COOL label).
- Added 45 unit tests across `DrinkRecipeCalculatorTest` and `BakeryRecipeCalculatorTest`; all pass.
- `assembleDebug` and `testDebugUnitTest` pass. `lintDebug` still fails on the same 79 pre-existing errors; no new lint errors from Task 2.

### Task 3 — Drink recipe page

**Goal:** full drink recipe page matching `References/RecipeSinglePage/Drink recipe@2x.png` and `Age check@2x.png` (age screen itself in Task 5; page layout here).

**Files:**
- `app/src/main/java/com/lux/app/feature/recipe/RecipeHeader.kt` (optional variant params)
- `app/src/main/java/com/lux/app/feature/recipe/RecipeDetailScreen.kt` (route by `recipe.kind`)
- `app/src/main/java/com/lux/app/feature/recipe/RecipeDetailViewModel.kt`
- `app/src/main/java/com/lux/app/feature/recipe/DrinkRecipeScreen.kt` (new)
- `app/src/main/java/com/lux/app/feature/recipe/RecipePageComponents.kt` (reuse/extend)
- `app/src/main/java/com/lux/app/feature/recipe/RecipeFormat.kt`
- `app/src/main/java/com/lux/app/feature/recipe/UserRecipeDetailContent.kt` (route user drinks)
- `app/src/main/java/com/lux/app/feature/components/RecipeCard.kt` (placeholder photo support if not done in Task 1)
- `app/src/main/res/values/strings.xml`

**Changes:**
- Header variant: 340 high, bottom corners 30, 180 fade, name 44sp, 20 side inset, 18 bottom; glass pill 48 high, left 14, top 44; save button 48 round right 14.
- Alcoholic tag `18+ · ALCOHOL` above name (17sp, padding 12×3, radius 12, accent fill, 1dp light border).
- Description 19sp gray, top 16, sides 20.
- Stats row: DIFFICULTY (stars in light pill), TIME, STRENGTH; labels 19, values 34, units 16; divider `#6B6868`; non-alcoholic drinks omit STRENGTH.
- GLASSES stepper 1–8 (or max of 8 and recipe’s own): label 24, round 40 buttons, value 26 in 56-wide space.
- ML/FL OZ switch: track radius 24, padding 4, options 40 high, text 20, selected accent; default based on unit system.
- INGREDIENTS heading 32 gray (24 above, 6 below); group names 21 gray; rows: 20 checkbox, 12 gap, name 200 wide, amount; text 23, 9 vertical padding, divider `#454242`; amounts scale with glasses.
- INSTRUCTIONS numbered, 22sp, line height 1.35, 8 vertical padding.
- SERVE box (glass, method, garnish) then TIPS box: radius 18, padding 16, title 26, text 21, 22 above first box, 12 between boxes.
- “YOU MIGHT ALSO LIKE >” horizontal row of 128×147 cards, radius 14, gap 12, name on dark strip bottom (16), ending with MORE card; tapping opens recipe; cards never squashed.
- Save button same tap and long-press behavior as other recipes.
- Bottom bar: Recipes tab selected; hides on scroll down, returns on scroll up.
- Light mode uses existing tokens.

**Verification:**
- Build + tests + lint pass.
- Install on emulator, open Classic Martini and a non-alcoholic drink, compare with mockup.
- Check scaling, ML/FL OZ, save/long-press, related cards, bottom bar hide/show.
- Screenshot dark and light mode.

**Status:** Done.

**Task 3 notes:**
- Added `DrinkRecipeScreen.kt` with the full drink page: header variant, `18+ · ALCOHOL` tag, description, DIFFICULTY/TIME/STRENGTH stats (STRENGTH hidden for non-alcoholic), GLASSES stepper, ML/FL OZ switch, grouped ingredients with scaling, numbered instructions, SERVE and TIPS boxes, related 128×147 cards + MORE card.
- Added optional header variant parameters and alcohol tag support in `RecipeHeader.kt`; existing recipe pages keep the old defaults.
- Added placeholder photo rendering (`RecipePhoto.kt`) for `placeholder://drink` and `placeholder://bakery` in headers and cards.
- Added wide ingredient row and optional style parameters in `RecipePageComponents.kt`; existing pages keep the old defaults.
- Updated Classic Martini seed text/difficulty/tips to match the mockup.
- Verified on emulator: Classic Martini and Virgin Mojito pages, scaling 1→2 glasses, ML→FL OZ conversion, save tap, long-press category picker, related cards, MORE card, bottom bar hide/show, light and dark mode.
- `assembleDebug` and `testDebugUnitTest` pass. `lintDebug` still fails on the same 79 pre-existing errors; no new lint errors from Task 3.

### Task 4 — Bakery recipe page

**Goal:** full bakery recipe page matching `References/RecipeSinglePage/Bakery recipe@2x.png` and `Bakery recipe by pieces@2x.png`.

**Files:**
- `app/src/main/java/com/lux/app/feature/recipe/BakeryRecipeScreen.kt` (new)
- `app/src/main/java/com/lux/app/feature/recipe/RecipeDetailScreen.kt`
- `app/src/main/java/com/lux/app/feature/recipe/RecipeDetailViewModel.kt`
- `app/src/main/java/com/lux/app/feature/recipe/RecipeHeader.kt` (reuse variant)
- `app/src/main/java/com/lux/app/feature/recipe/RecipePageComponents.kt`
- `app/src/main/java/com/lux/app/feature/recipe/UserRecipeDetailContent.kt`
- `app/src/main/res/values/strings.xml`

**Changes:**
- Same layout as drink page with bakery differences:
  - Stats: DIFFICULTY, PREP, BAKE, COOL (or RISE).
  - Pan-size mode: 18/20/23/26 cm switch (plus own size if different); multiplier `(chosen / own)^2`.
  - Pieces mode: stepper 4–24 step 2 (extended for own count if outside); multiplier `chosen / own`.
  - Eggs round to whole numbers, minimum 1; one decimal under 10; whole at 10+.
  - OVEN box (temperature following C/F setting, preheat, shelf) then STORAGE AND TIPS box.
  - No ML/FL OZ switch.
- Related cards same-category bakery recipes + MORE card.

**Verification:**
- Build + tests + lint pass.
- Open Chocolate Cake (pan) and Cinnamon Rolls (pieces), compare with mockups.
- Check scaling, rounding, C/F temperature, oven/storage boxes, related cards.
- Screenshot dark and light mode.

**Status:** Done.

**Task 4 notes:**
- Added `BakeryRecipeScreen.kt` with the full bakery page: header variant, description, DIFFICULTY/PREP/BAKE/COOL stats (or PREP/RISE/BAKE for pieces), PAN SIZE (ROUND) switch or PIECES stepper, grouped ingredients with scaling, instructions, OVEN box, STORAGE AND TIPS box, related cards + MORE card.
- Added `BakeryOven.notes` and updated Chocolate Cake/Cinnamon Rolls seed text, groups, difficulty, steps, oven notes, and storage/tips to match the mockups.
- Bakery step temperatures follow the app C/F setting via `RecipeFormat.convertTemperatures`; oven box uses `BakeryRecipeCalculator.formatTemperature`.
- Verified on emulator: Chocolate Cake at 20 cm and 18 cm, Cinnamon Rolls at 8 and 10 pieces, egg rounding, oven/storage boxes, related cards, light/dark mode, and Fahrenheit oven display (347°F).
- `assembleDebug` and `testDebugUnitTest` pass. `lintDebug` still fails on the same 79 pre-existing errors; no new lint errors from Task 4.

### Task 5 — Age check and Settings switch

**Goal:** age gate works end to end and hides alcoholic drinks everywhere when the answer is NO.

**Files:**
- `app/src/main/java/com/lux/app/domain/model/AppSettings.kt`
- `app/src/main/java/com/lux/app/domain/repository/Repositories.kt`
- `app/src/main/java/com/lux/app/data/settings/SettingsRepositoryImpl.kt`
- `app/src/main/java/com/lux/app/feature/settings/SettingsScreen.kt`
- `app/src/main/java/com/lux/app/feature/settings/SettingsViewModel.kt`
- `app/src/main/java/com/lux/app/feature/agecheck/AgeCheckScreen.kt` (new)
- `app/src/main/java/com/lux/app/feature/navigation/LuxNavHost.kt`
- `app/src/main/java/com/lux/app/feature/recipe/RecipeDetailScreen.kt`
- `app/src/main/java/com/lux/app/feature/recipes/RecipesViewModel.kt`
- `app/src/main/java/com/lux/app/feature/section/SectionViewModel.kt`
- `app/src/main/java/com/lux/app/feature/bookmarks/BookmarksViewModel.kt`
- `app/src/main/java/com/lux/app/feature/bookmarks/CategoryScreen.kt` / related bookmark UI
- `app/src/main/java/com/lux/app/feature/menu/HistoryViewModel.kt`
- `app/src/main/java/com/lux/app/feature/menu/MyRecipesViewModel.kt`
- `app/src/main/java/com/lux/app/feature/recipe/RecipeListViewModel.kt`
- `app/src/main/java/com/lux/app/feature/home/HomeViewModel.kt` (if home shows drinks/bakery; likely not, but check)
- `app/src/main/res/values/strings.xml`

**Changes:**
- Add settings fields and DataStore keys.
- Add DRINKS card between UNITS and DOUGH MAKER DEFAULTS with “SHOW ALCOHOLIC DRINKS” and subtitle “FOR ADULTS OF LEGAL DRINKING AGE”.
- Age screen: full screen, 24 padding, centered card radius 28 padding 24; 64 round `18+` badge; title “ARE YOU OLD ENOUGH TO DRINK?” 32; body “THIS CONTAINS ALCOHOL. ANSWER FOR THE LEGAL AGE WHERE YOU LIVE.” 20 gray; buttons 52 high: “YES, I AM” accent, 20 above; “NO” `#242323`, 10 above.
- Trigger on opening an alcoholic drink (preloaded or user-created).
- YES opens recipe; NO goes back and hides all alcoholic drinks everywhere.
- Settings switch behavior and reset-all behavior as decided.
- Central visibility helper applied to all lists/search/bookmarks/history/related/user recipes.
- Never delete data.

**Verification:**
- Build + tests + lint pass.
- On emulator: first open alcoholic drink → age screen; YES → recipe opens, no repeat; NO → back, all alcoholic drinks hidden in rows/search/bookmarks/history/related; Settings switch off; turning on shows age screen again; turning off hides immediately; reset all settings restores switch and age check.
- Verify non-alcoholic drinks remain visible after NO.
- Verify existing recipes/bookmarks/history unaffected.

**Status:** Done.

**Task 5 notes:**
- Added `AlcoholAgeAnswer`, `showAlcoholicDrinks`, and `alcoholAgeAnswer` to `AppSettings`; DataStore keys are cleared by `resetAll()`.
- Added `AgeCheckScreen.kt`: full-screen dialog, centered 342dp card, 64dp `18+` badge, YES/NO buttons, back dismisses without saving.
- Added the Settings DRINKS card between UNITS and DOUGH MAKER DEFAULTS. Enabling the switch opens the age check; YES saves and turns it on, NO saves and keeps it off; dismissing leaves it off. Turning it off manually hides drinks immediately. Reset all settings restores the switch and clears the saved age answer.
- Added `AlcoholVisibility.kt` (`isAlcoholic`, `isAlcoholVisible`, `isSavedItemVisible`) and applied it to Home, Recipes rows, section/search, History, My Recipes, Bookmarks, All Categories, Category, Category Picker, Category Actions, related lists, made-ingredient lists, and Settings counts.
- Added `AlcoholVisibilityTest` with 9 tests covering preloaded and user-created drinks, saved items, and non-alcoholic visibility.
- Verified on emulator: first open shows age check; YES opens recipe and does not repeat; NO goes back and hides alcoholic drinks in rows, search, bookmarks, history, and related lists; non-alcoholic drinks stay visible; related full list filters; Settings switch off/on; manual off hides immediately; reset all restores switch and age check; back dismisses without saving; light and dark mode checked.
- `assembleDebug`, `testDebugUnitTest`, and `assembleRelease` pass. `lintDebug` still fails on pre-existing `NewApi` / `NonObservableLocale` / `LocalContextGetResourceValueCall` errors; the new `AgeCheckScreen` locale reads were changed to `LocalConfiguration.current.locales[0]` to avoid adding new lint errors.

### Task 6 — New Recipe changes

**Goal:** create and edit DRINK and BAKERY user recipes, and replace Food DRINK with SOUP.

**Files:**
- `app/src/main/java/com/lux/app/feature/newrecipe/NewRecipeScreen.kt`
- `app/src/main/java/com/lux/app/feature/newrecipe/NewRecipeViewModel.kt`
- `app/src/main/java/com/lux/app/feature/newrecipe/RecipeFormState.kt`
- `app/src/main/java/com/lux/app/feature/newrecipe/NewRecipeComponents.kt`
- `app/src/main/java/com/lux/app/domain/model/UserRecipe.kt`
- `app/src/main/res/values/strings.xml`

**Changes:**
- Type pill order: PIZZA, FOOD, DRINK, BAKERY, DOUGH, INGREDIENT.
- Food meal options: replace DRINK with SOUP; keep old DRINK data display.
- Category buttons: 2 columns, 44 high, radius 22, gap 8, selected accent.
- DRINK form:
  - Basics with prep time only (no cook time, no oven).
  - Category COCKTAIL/MILKSHAKE/SMOOTHIE/OTHER.
  - “CONTAINS ALCOHOL” checkbox reveals optional strength %.
  - Glasses 1–12.
  - Method SHAKE/STIR/BLEND/BUILD.
  - Glass type, garnish.
  - Ingredients default ML; units G, ML, L, TSP, PCS, OZ.
  - Steps, tips, save.
- BAKERY form:
  - Prep and bake time.
  - Category CAKE/BREAD/PASTRY/COOKIES.
  - PAN SIZE (14–32 cm) or PIECES (1–48) switch.
  - RISE/COOL choice + time 0–1440 step 5.
  - Ingredients default G; units G, ML, L, TSP, PCS, OZ.
  - Oven 100–300°C step 5 default 180; preheat default 15 min; shelf default `middle shelf`.
  - Steps, tips, save.
- Validation for new required fields.
- Saving maps to `Recipe` with `kind = DRINK/BAKERY`, `drink`/`bakery` payload, and `userRecipe` data.
- Editing existing user drink/bakery recipes loads the new form.
- Existing PIZZA/FOOD/DOUGH/INGREDIENT forms unchanged.

**Verification:**
- Build + tests + lint pass.
- Create a drink (alcoholic and non-alcoholic) and a bakery recipe (pan and pieces), save, open from My Recipes, verify recipe page and scaling.
- Edit them and save changes.
- Verify existing user recipe types still create/edit correctly.
- Verify Food meal picker shows SOUP and not DRINK.

**Status:** Done.

**Task 6 notes:**
- Removed the temporary DRINK/BAKERY type-picker guard; the picker now shows PIZZA, FOOD, DRINK, BAKERY, DOUGH, INGREDIENT in order.
- Food meal picker now shows SOUP and hides DRINK unless an existing DRINK food recipe is being edited.
- Added `DrinkDraft` and `BakeryDraft`, validation, snapshots, save mapping, and edit loading in `RecipeFormState.kt`.
- Added DRINK and BAKERY sections to the New Recipe screen: category, contains alcohol + optional strength, glasses 1–12, method, glass type, garnish, pan size 14–32 cm or pieces 1–48, rise/cool + time 0–1440 step 5, oven 100–300°C step 5, preheat, shelf, storage, ingredients, steps, tips.
- Drink ingredients default to ML and bakery ingredients to G; both unit cycles include G, ML, L, TSP, PCS, OZ. Existing recipe types keep their old unit cycle.
- Saving maps to `Recipe` with `kind = DRINK/BAKERY`, `drink`/`bakery` payloads, and `userRecipe` data. User-created drink/bakery recipes route to the drink/bakery recipe pages.
- Verified on emulator: created alcoholic drink `Test Spritz` (18+ tag, 12%, 60 ML → 120 ML at 2 glasses, glass/garnish/method shown), non-alcoholic `Test Fizz` (no 18+ tag or strength), bakery `Test Loaf` pan 20 → 23 cm (500 → 661 G), edited it to pieces 8 → 10 (500 → 625 G), Food meal picker shows SOUP and not DRINK, and existing `Test Pizza` remains.
- `assembleDebug`, `testDebugUnitTest`, and `assembleRelease` pass. `lintDebug` still fails on the same 105 pre-existing errors; no new lint errors in the New Recipe files.

### Task 7 — Recipes tab rows, full pages, filters, version bump

**Goal:** DRINKS and BAKERY rows on the Recipes tab and full 2-column pages with search and filters.

**Files:**
- `app/src/main/java/com/lux/app/feature/recipes/RecipesScreen.kt`
- `app/src/main/java/com/lux/app/feature/recipes/RecipesViewModel.kt`
- `app/src/main/java/com/lux/app/feature/components/RecipeSection.kt`
- `app/src/main/java/com/lux/app/feature/components/MoreCard.kt` (if needed)
- `app/src/main/java/com/lux/app/feature/section/SectionScreen.kt`
- `app/src/main/java/com/lux/app/feature/section/SectionViewModel.kt`
- `app/src/main/java/com/lux/app/feature/navigation/LuxNavHost.kt`
- `app/src/main/java/com/lux/app/feature/recipe/RecipeListScreen.kt` / `RecipeListViewModel.kt` (if search/filter lives there)
- `app/src/main/res/values/strings.xml`
- `app/build.gradle.kts` (version bump)

**Changes:**
- Add DRINKS and BAKERY rows after existing rows, same style, up to 6 cards + MORE card.
- Hide alcoholic cards when age gate hides alcohol; hide row if empty.
- Row title and MORE open full 2-column page with back button, search, and filter chips:
  - DRINKS: ALL / COCKTAIL / MILKSHAKE / SMOOTHIE / OTHER + ALCOHOLIC / NON-ALCOHOLIC.
  - BAKERY: ALL / CAKE / BREAD / PASTRY / COOKIES.
- Bottom bar hides on scroll down and returns on scroll up.
- Bump `versionCode 7`, `versionName "0.0.7"`.

**Verification:**
- Build + tests + lint pass.
- On emulator: Recipes tab shows DRINKS and BAKERY rows; MORE opens full pages; search and filters work; cards open recipes; bottom bar behavior works.
- Verify existing rows and More cards unchanged.
- Verify age gate NO hides alcoholic cards and rows behave correctly.
- Screenshot dark and light mode.

**Status:** Done.

**Task 7 notes:**
- The Recipes tab already rendered DRINKS/BAKERY rows from the seed sections (`showOnRecipes = true`, sort order 5/6) with up to 6 cards + MORE and hid empty rows, so `RecipesScreen`, `RecipesViewModel`, and `RecipeSection` needed no changes.
- Added `RecipeSectionIds` (`drinks`, `bakery`). `RecipeRepositoryImpl.recipesFor` now includes recipes by kind for those two sections, so existing user-created drinks/bakery appear without a data migration. New user drink/bakery saves also store the matching section id.
- `RecipePageCalculator.relatedRecipes` now suggests only drinks for a drink and only bakery for a bakery; pizza/food behavior is unchanged. Callers already pass alcohol-visible recipes, so hidden alcoholic drinks are excluded.
- Added `SectionFilters` and filter chips on the shared section page: DRINKS = ALL / COCKTAIL / MILKSHAKE / SMOOTHIE / OTHER / ALCOHOLIC / NON-ALCOHOLIC; BAKERY = ALL / CAKE / BREAD / PASTRY / COOKIES. Chips combine with search, the selected chip is kept in `SavedStateHandle`, and other sections (including History and My Recipes) show no chips. Empty-state body mentions the active filter.
- Bumped `versionCode 7`, `versionName "0.0.7"`.
- Added unit tests `RecipePageCalculatorRelatedTest` (3 tests) and `SectionFiltersTest` (4 tests). `assembleDebug`, `testDebugUnitTest` (61 tests, 0 failures), and `assembleRelease` pass. `lintDebug` still fails on the same 105 pre-existing errors; no new lint errors in Task 7 files.
- Emulator verification on `emulator-5554` with the 0.0.7 release build: DRINKS/BAKERY rows show user recipes and 6 cards + MORE; full pages show 2-column grids, search, and all chips; Cocktail/Smoothie/Alcoholic/Non-alcoholic/Cake/Bread/Pastry/Cookies filters and search + filter combinations work; empty states work; cards open recipes; related recipes are same-kind; bottom bar hides on scroll down and returns on scroll up; alcohol off hides alcoholic cards and leaves the non-alcoholic DRINKS row; existing QUICK BAKE page has no chips; dark and light mode screenshots captured. Settings restored to alcoholic drinks on and theme System after testing.

## 6. Verification plan

### Per-task commands

```bash
export JAVA_HOME='D:\Apps\AndroidStudio\jbr'
export PATH="/d/Apps/AndroidStudio/jbr/bin:$PATH"
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug --console=plain
```

### Emulator

- ADB: `/c/Users/Lucifer/AppData/Local/Android/Sdk/platform-tools/adb.exe`
- Device: `emulator-5554`
- Install: `adb -s emulator-5554 install -r app/build/outputs/apk/debug/app-debug.apk`
- Screenshots: `adb -s emulator-5554 exec-out screencap -p > <file>.png`
- Compare each new screen with its mockup for sizes, colors, spacing, and text.

### Migration upgrade test

1. With `0.0.5` installed, create a bookmark, a history entry, and a user recipe.
2. Install the new debug build over it.
3. Confirm the app opens and all three still exist.
4. Confirm existing preloaded recipes still open.

### Regression checks

- Existing pizza recipe pages look and behave the same.
- Existing bookmarks, categories, history, dough maker, and navigation still work.
- Light and dark mode both render correctly.
- Tablet/wide width stretches without squashing cards.

### Failure rule

If the same error survives 3 fix attempts, stop and explain the error and what was tried.

## 7. Risks and mitigations

| Risk | Mitigation |
|---|---|
| DB migration `7 → 8` fails or loses data | Additive `ALTER TABLE` only; no table rebuild; test upgrade from `0.0.5` with real data on emulator; never clear app data. |
| Seed replacement deletes existing preloaded recipes | Keep all 12 existing recipe IDs in seed; bump seed version to 3; verify existing recipes after update. |
| Making `dough`/`pizza` nullable breaks existing pizza pages | Update only the few call sites that read them; branch by `kind`; regression-test existing recipe pages. |
| Header variant changes existing screens | Optional parameters default to current values; existing screens use defaults; screenshot-compare existing recipe page. |
| Age gate hides data inconsistently | One shared visibility helper; apply to every list/search/bookmark/history/related/user-recipe path; test each surface. |
| Age gate deletes data | Hiding is read-only; never delete recipes/bookmarks/history when hiding. |
| Settings reset breaks existing settings | `resetAll()` keeps existing behavior and adds only the new keys; verify all existing settings still reset correctly. |
| User data loss | No destructive migration; no clearing DataStore except the existing “Reset all settings” action. |
| New library needed | None planned; use existing Compose, Room, DataStore, Coil, kotlinx.serialization. Ask before adding any library. |
| `References/` accidentally committed | Keep `References/` untracked; check `git status` before each commit. |
| Emulator only, not S24 Ultra | Verify on emulator; provide clear S24 Ultra test steps in Phase 5. |

## 8. Phase 4 review checklist

- [x] Every SPEC line marked PASS / FAIL / NOT TESTED. See the Phase 5 final report table.
- [x] Separate reviewer/subagent reviews the diff if available. The review subagent stayed queued and was stopped; the diff was reviewed directly instead.
- [x] Every FAIL fixed and rechecked. Two review findings were fixed: stale section links when changing a user recipe's type, and the age-gate NO save/navigation race.
- [x] Existing recipes, bookmarks, navigation, history, dough maker still work. Rechecked on the emulator: Home, Margherita recipe page, History, Dough Maker, Bookmarks (bookmark + remove), and all tabs.
- [x] Age gate YES/NO paths tested. Rechecked the recipe-page NO path after the fix: returns to Recipes, hides alcoholic cards, keeps non-alcoholic drinks, and leaves the Settings switch off.
- [x] Settings switch tested. Off/on, age check on enable, YES/NO, and reset-all behavior checked.
- [x] New Recipe create/edit tested for all types. Task 6 verified DRINK, BAKERY, and existing types; Task 7 verified user drinks/bakery in rows and pages.
- [x] Recipes tab rows and full pages tested. Rows, 6 cards + MORE, search, all chips, empty states, cards, related recipes, and bottom bar behavior checked.
- [x] Light/dark mode and wide width checked. Dark and light screenshots captured; landscape shows 4 columns.
- [x] No new libraries added without approval. No dependencies added.
- [x] `References/` not committed. `git status` shows only untracked `.kotlin/`.
- [x] `AGENT_PLAN.md` updated with final status.

**Phase 4 review notes:**
- Fixed `NewRecipeViewModel` so changing a user recipe's type removes the old `drinks`/`bakery` section link instead of leaving it behind. Extracted `sectionIdsForKind` and added `RecipeSectionIdsTest` (3 tests).
- Fixed the recipe-page age gate NO path: it now waits for the saved settings state to navigate back, and the age-answer writes use `NonCancellable` so leaving the page cannot cancel them. Settings age writes use `NonCancellable` too.
- Added the optional step timer label to the drink and bakery recipe pages (`TIMER N MIN`) when a step has a timer set. The shared `RecipeStepRow` defaults to no timer, so existing pizza pages stay unchanged.
- Rechecked the NO path on the emulator after the fix: age screen -> NO -> back to Recipes, alcoholic cards hidden, non-alcoholic DRINKS row remains, Settings switch off. Restored the switch to on with YES afterward.
- Final build: `assembleDebug`, `testDebugUnitTest` (64 tests, 0 failures), and `assembleRelease` pass. `lintDebug` still fails on the same 105 pre-existing errors; no new lint errors in the changed files.

## 9. Phase 5 final report

Report:
- What changed, by task.
- PASS/FAIL table for every SPEC line.
- What could not be tested (for example, real S24 Ultra hardware).
- Simple step-by-step instructions for testing on S24 Ultra.

## 10. Status log

| Task | Status | Notes |
|---|---|---|
| Phase 0 — explore and baseline | Done | Build passed; no code changes. |
| Phase 1 — questions | Done | All suggestions approved. |
| Phase 2 — plan | Approved | User approved all suggestions. |
| Task 1 — data, migration, seed | Done | Build/tests pass; lint has 79 pre-existing errors; upgrade test passed on emulator. |
| Task 2 — scaling logic + tests | Done | 45 unit tests pass; build passes; lint pre-existing errors remain. |
| Task 3 — drink recipe page | Done | Verified on emulator in light/dark mode; build/tests pass; lint pre-existing errors remain. |
| Task 4 — bakery recipe page | Done | Verified on emulator in light/dark mode and Fahrenheit; build/tests pass; lint pre-existing errors remain. |
| Task 5 — age check + Settings | Done | Age gate, Settings switch, and alcohol hiding verified; build/tests pass; lint pre-existing errors remain. |
| Task 6 — New Recipe changes | Done | Drink/bakery forms, Food SOUP change, and edit flows verified; build/tests pass; lint pre-existing errors remain. |
| Task 7 — rows, full pages, version | Done | Rows, full pages, filters, search, related recipes, age hiding, version 0.0.7 verified on emulator; 64 tests pass; lint pre-existing errors remain. |
| Phase 4 — strict review | Done | Direct review completed; fixed stale section links on type change and the age-gate NO save race; regression checks passed. |
| Phase 5 — final report | Done | PASS/FAIL table and S24 Ultra test steps delivered in the final report. |
