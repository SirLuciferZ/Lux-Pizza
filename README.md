# LUX Pizza

**A pizza app for people who want better crust.**

LUX is an Android app built with Kotlin and Jetpack Compose. It helps you plan a pizza: browse recipes, calculate exact dough weights for your oven and pan, and run the dough steps with timers that ring even when the app is closed.

> A LUX PROJECT · MADE BY LUCIFER

<p align="center">
  <img src="HomeScreen.png" alt="LUX home screen" width="320" />
</p>

---

## What LUX does

| Feature | What it gives you |
| --- | --- |
| **Home** | A hero carousel of top pizzas, plus recipe sections like Quick Bake and Weekend Favorites. |
| **Recipes** | All recipes in one list, grouped by section, with search. |
| **Dough Maker** | Pick the number of pizzas, the size, the style and the hydration. LUX gives you flour, water, yeast, salt, sugar and olive oil in grams. |
| **Step timers** | Each dough step has its own timer. Timers run in the background and send a notification when time is up. |
| **Dough history** | Every calculation is saved. Open an old result, or bookmark it. |
| **Menu** | The hub for Dough Maker, History and the pages still on the way. |

## How the Dough Maker math works

The calculator is a pure Kotlin object. No Android code, no UI code, and a test for every rule.

- **Scaling by area.** Dough scales with pizza count and with the square of the size. One 18" pizza needs more dough than one 16" pizza, not just a little more.
- **Baker's percentages.** Water, yeast, salt, sugar and oil are all a share of the flour weight.
- **Hydration changes keep the total weight.** If you raise the water from 62% to 70%, LUX lowers the flour so the total dough weight stays the same. The ball weight does not change.
- **Round only at the end.** All math runs on raw numbers. Rounding happens once, half up. Only yeast keeps one decimal.

Reference points are 3 pizzas, 16 inches, 62% hydration. The tests pin exact values for Thin, Regular and Thick dough.

## The recipes

The app ships with a seed of Italian classics and a few test entries: Margherita, Spicy Margherita, Marinara, Diavola, Quattro Formaggi, Prosciutto e Rucola, Funghi, Capricciosa, Calabrese, Siciliana and more.

Each recipe carries a full plan:

- A **dough formula** in baker's percentages, with a gluten-free version
- **Dough steps**, some with built-in timers
- A **sauce**, **toppings** with grams per pizza, and **assembly steps**
- **Baking** details: surface, preheat and bake temperature, bake time, and notes from the kitchen

Recipes are seeded into a local Room database from `app/src/main/assets/recipes_seed.json`. The app works offline.

## Build and run

**You need:** Android Studio with the Android SDK, JDK 17, and an emulator or a device with Android 8.0 (API 26) or newer.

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

> The project uses a Huawei Cloud mirror for Google Maven in `settings.gradle.kts`, because `dl.google.com` returns 404 on the author's network. You can remove that mirror if the default Google Maven works for you.

## Tech stack

- **Kotlin 2.4** and **Jetpack Compose** with Material 3
- **Hilt** for dependency injection
- **Room** for the recipe and dough history database, seeded from JSON
- **DataStore** for settings and saved dough values
- **Coil** for images, **Kotlinx Serialization** for JSON
- **Navigation Compose** with five tabs and shared section pages
- **Exact alarms, foreground service and broadcast receivers** for timers
- **JUnit** for the dough calculator tests

## Project layout

```
app/src/main/java/com/lux/app/
  core/designsystem/   Colors, type, sizes and shared components
  data/                Room database, seed loader, repositories, settings
  domain/              Pure models, dough calculator and recipe catalog
  feature/             Screens and view models for Home, Recipes, Menu, Dough Maker
  timer/               Timers, alarms, notifications and boot restore
  di/                  Hilt modules
app/src/main/assets/   Seed recipes and images
app/src/test/          Unit tests for the dough calculator
References/            Design exports and screen references
```

## Checklist

**Done**

- [x] App shell: five tabs, bottom bar, footer and page transitions
- [x] Home screen with hero carousel
- [x] Recipe sections and "More recipes" page
- [x] All Recipes list with search
- [x] Seed recipes in Room, offline
- [x] Dough Maker calculator with count, size, style and hydration
- [x] Metric and imperial units
- [x] Dough step timers that run in the background
- [x] Timer notifications, exact alarms and restart after reboot
- [x] Dough history with delete and clear all
- [x] Bookmarks for dough results
- [x] Unit tests for the calculator
- [x] Custom theme, type and components

**Next**

- [ ] Recipe detail screen with dough, sauce, assembly and baking steps
- [ ] Recipe timers inside the detail screen
- [ ] Recipe bookmarks tab
- [ ] Education tab
- [ ] New Recipe page
- [ ] My Recipes page
- [ ] Settings page
- [ ] User-created recipes saved to the database
- [ ] Tablet and landscape layouts

---

Made with care, flour and a lot of patience.
