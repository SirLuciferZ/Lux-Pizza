# LUX Pizza

**A pizza app for people who want better crust.**

LUX is an Android app built with Kotlin and Jetpack Compose. It helps you plan a pizza: browse recipes, calculate exact dough weights for your oven and pan, run dough steps with timers that ring even when the app is closed, save what you like, write your own recipes, and learn more about pizza making.

**Current version:** 0.0.8

> A LUX PROJECT · MADE BY LUCIFER

<p align="center">
  <img src="HomeScreen.png" alt="LUX home screen" width="320" />
</p>

---

## What LUX does

| Feature | What it gives you |
| --- | --- |
| **Home** | A hero carousel of top pizzas, plus recipe sections like Quick Bake and Weekend Picks. |
| **Recipes** | All recipes grouped by section — pizzas, drinks, bakery, food, dough and ingredients — with searchable section pages, filters and full recipe pages. |
| **Recipe detail** | Scaled dough and pizza quantities, sauce, toppings, assembly, baking, tips, notes and related recipes. Drinks and bakery have dedicated pages with glass, pan-size and piece scaling. |
| **Dough Maker** | Pick the number of pizzas, the size, the style and the hydration. LUX gives you flour, water, yeast, salt, sugar and olive oil in grams. |
| **Step timers** | Each dough step has its own timer. Timers run in the background and send a notification when time is up. Drink and bakery steps show their timer when set. |
| **Dough history** | Every calculation is saved. Open an old result, or bookmark it. |
| **Bookmarks & categories** | Save recipes, doughs, made ingredients and lessons. Organize them into categories you can create, rename, merge and delete. |
| **New Recipe / My Recipes** | Create your own pizza, food, dough, ingredient, drink or bakery recipes with photos, ingredients, steps, oven settings and storage notes. |
| **Made ingredients** | Ingredient pages such as mozzarella, with scaling and the recipes that use them. |
| **Learn** | Video and article lessons with search, filters, progress tracking and lesson bookmarks. Included in 0.0.6 with placeholder lesson content. |
| **Settings** | Theme, motion, screen-on behavior, units, dough defaults, alcoholic drink visibility, timer permissions, alarm testing and data management. |
| **Menu** | The hub for Dough Maker, History, New Recipe, My Recipes and Settings. |

The app has five bottom-bar tabs: **Menu, Bookmarks, Home, Recipes and Learn**. Home is the start destination.

## How the Dough Maker math works

The calculator is a pure Kotlin object. No Android code, no UI code, and a test for every rule.

- **Scaling by area.** Dough scales with pizza count and with the square of the size. One 18" pizza needs more dough than one 16" pizza, not just a little more.
- **Baker's percentages.** Water, yeast, salt, sugar and oil are all a share of the flour weight.
- **Hydration changes keep the total weight.** If you raise the water from 62% to 70%, LUX lowers the flour so the total dough weight stays the same. The ball weight does not change.
- **Round only at the end.** All math runs on raw numbers. Rounding happens once, half up. Only yeast keeps one decimal.

Reference points are 3 pizzas, 16 inches, 62% hydration. The tests pin exact values for Thin, Regular and Thick dough.

## The recipes

The app ships with a seed of Italian classics and a few test entries: Margherita, Spicy Margherita, Marinara, Diavola, Quattro Formaggi, Prosciutto e Rucola, Funghi, Capricciosa, Calabrese, Siciliana, Bianca and Ortolana. It also includes six drinks — Classic Martini, Negroni, Mojito, Strawberry Daiquiri, Virgin Mojito and Berry Smoothie — and six bakery recipes — Chocolate Cake, Cinnamon Rolls, Focaccia, Croissant, Brioche and Banana Bread.

Each preloaded pizza carries a full plan:

- A **dough formula** in baker's percentages, with a gluten-free version
- **Dough steps**, some with built-in timers
- A **sauce**, **toppings** with grams per pizza, and **assembly steps**
- **Baking** details: surface, preheat and bake temperature, bake time, and notes from the kitchen

Drinks scale by the glass and switch between ML and FL OZ. Bakery recipes scale by round pan size or by pieces, with whole-number eggs and an oven box that follows the app's temperature setting.

Recipes are seeded into a local Room database from `app/src/main/assets/recipes_seed.json` (shared sections) and the six per-type config files in `app/src/main/assets/preloaded/` (`pizza_recipes.json`, `drink_recipes.json`, `bakery_recipes.json`, `food_recipes.json`, `dough_recipes.json`, `ingredient_recipes.json`). See `app/src/main/assets/preloaded/README.md` for the config format. The app works offline except for YouTube videos and thumbnails in the Learn tab.

Users can also create their own recipes from **Menu → New Recipe**. A user recipe can be a pizza, food, dough, ingredient, drink or bakery recipe, and is stored locally in Room. User recipes can be edited from their detail page and appear under **Menu → My Recipes**.

Alcoholic drinks are behind an age check. The first time an alcoholic drink is opened, LUX asks for confirmation; answering NO hides alcoholic drinks everywhere without deleting them. **Settings → DRINKS → SHOW ALCOHOLIC DRINKS** controls visibility, and **Reset all settings** clears the saved answer.

## The Learn tab

The Learn tab is included in 0.0.6. It reads lessons from `app/src/main/assets/lessons.json` and supports video and article lessons, search and filters, continue watching, watch progress, YouTube playback with chapters, lesson bookmarks and an "Open Dough Maker" shortcut for dough lessons.

The current lesson file is placeholder content: video IDs are empty and article bodies are placeholders. The tab structure is in place, and the lesson content is still being written.

## Build and run

**You need:** Android Studio with the Android SDK, JDK 17 or newer, and an emulator or a device with Android 8.0 (API 26) or newer.

```bash
# 1. Point Gradle at your Android SDK
#    Create local.properties with:
#    sdk.dir=C\:\\Users\\you\\AppData\\Local\\Android\\Sdk

# 2. Build the debug app
./gradlew assembleDebug

# 3. Run the unit tests
./gradlew testDebugUnitTest
```

The APK lands in `app/build/outputs/apk/debug/`.

Release builds use the signing configuration in `app/build.gradle.kts`, which reads `storeFile`, `storePassword`, `keyAlias` and `keyPassword` from `local.properties`.

> The project uses a Huawei Cloud mirror for Google Maven in `settings.gradle.kts`, because `dl.google.com` returns 404 on the author's network. You can remove that mirror if the default Google Maven works for you.

## Tech stack

- **Kotlin 2.4** and **Jetpack Compose** with Material 3
- **Hilt** for dependency injection
- **Room** for the recipe, bookmark, category, dough history and timer database, seeded from JSON
- **DataStore** for settings, saved dough values, notes and lesson watch progress
- **Coil** for images, **Kotlinx Serialization** for JSON
- **Navigation Compose** with five tabs and shared section pages
- **YouTube player** for Learn videos
- **Exact alarms, foreground service and broadcast receivers** for timers
- **JUnit and Robolectric** for dough, drink and bakery calculators, unit conversion, lesson data, seed configs and Room migration tests

## Project layout

```
app/src/main/java/com/lux/app/
  core/designsystem/   Colors, type, sizes and shared components
  data/                Room database, seed loader, repositories, settings
  domain/              Pure models, dough calculator, recipe calculator and catalogs
  feature/             Screens and view models for Home, Recipes, Bookmarks, Menu,
                       Dough Maker, New Recipe, Learn and Settings
  timer/               Timers, alarms, notifications and boot restore
  di/                  Hilt modules
app/src/main/assets/   Seed recipes, preloaded configs, lesson data and images
app/src/test/          Unit tests for calculators, units, seed configs and migrations
```

## Checklist

**Done**

- [x] App shell: five tabs, bottom bar, footer and page transitions
- [x] Home screen with hero carousel
- [x] Recipe sections and "More recipes" page
- [x] Searchable section pages and recipe grids
- [x] Drinks and bakery rows, section pages and filter chips
- [x] Seed recipes in Room, offline, with per-type preloaded config files and seed-version gating
- [x] Recipe detail screen with scaled dough, sauce, toppings, assembly and baking
- [x] Drink recipe page with glass scaling, ML/FL OZ switch and related drinks
- [x] Bakery recipe page with pan-size and piece scaling, oven box and storage tips
- [x] Age check and hide-alcoholic-drinks setting
- [x] Recipe notes
- [x] Made-ingredient pages and "used in" recipes
- [x] Dough Maker calculator with count, size, style and hydration
- [x] Metric and imperial units
- [x] Dough step timers that run in the background
- [x] Timer notifications, exact alarms and restart after reboot
- [x] Dough history with delete and clear all
- [x] Bookmarks for recipes, doughs, made ingredients and lessons
- [x] Bookmark categories with create, rename, delete, merge and undo
- [x] Learn tab with lessons, search, filters, progress, YouTube playback and lesson bookmarks
- [x] New Recipe and My Recipes for user-created pizza, food, dough, ingredient, drink and bakery recipes
- [x] Settings page with appearance, units, dough defaults, alcoholic drink visibility, timers and data management
- [x] Custom theme, type and components
- [x] Unit tests for calculators, units, lesson data, seed configs and Room migrations

**In progress / next**

- [ ] Replace the placeholder Learn lesson content and finish the video IDs
- [ ] Wire recipe-step timers into the timer engine
- [ ] Tablet and landscape layouts
- [ ] Optional online sync for user recipes

## Known limitations

- The Learn tab is functional, but its lesson content is still placeholder data: video IDs are empty and article bodies are placeholders.
- Recipe steps can store timer minutes, and drink and bakery pages show them, but those timers are not connected to the Dough Maker timer engine yet.
- New Recipe starts with blank ingredient rows and a blank step. The form requires every blank row and step to be filled in or removed before the recipe can be saved.
- Landscape and tablet layouts are usable but not specifically designed yet.
- There is no account system or online sync; all user data stays on the device.

---

Made with care, flour and a lot of patience.
