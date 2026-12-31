# LUX

**Recipes, dough math, timers and Learn — in English and فارسی.**

LUX is an Android app built with Kotlin and Jetpack Compose for people who want better pizza and bread at home. Browse 2,104 recipes with real photos, work out exact dough weights for your pan and oven, cook step by step with timers, keep your favourites and your own recipes, and learn from 138 videos and articles. The whole app works in English and in Persian (فارسی, right to left).

> A LUX PROJECT · MADE BY LUCIFER

![LUX — recipes, dough math, timers and Learn](docs/readme-hero.png)

| Home (dark) | Recipe page (light) | فارسی (RTL) |
| --- | --- | --- |
| ![LUX Home in dark theme](docs/screenshot-home.png) | ![LUX recipe page in light theme](docs/screenshot-recipe.png) | ![LUX recipe page in Persian](docs/screenshot-persian.png) |

## Download and install

- Download the latest APK from [Releases](https://github.com/SirLuciferZ/Lux-Pizza/releases/latest) — **LUX-v0.5.2.apk**.
- Requires Android 8.0 (API 26) or newer.
- Android may warn that the app comes from an "unknown developer" (Play Protect). Tap **Install anyway**; the APK is signed with the project's own release key.
- Version 0.5.2 — see [CHANGELOG.md](CHANGELOG.md) for what changed in every release.

## What LUX does

- **Home** — Today's picks with big photo cards, category circles that filter the feed (Pizza, Spicy, Dough, Bakery, Drinks), rows such as Quick bake, Easy options and Weekend picks, and a greeting with your name and profile picture.
- **Recipes** — rows in a fixed order: Recommended, Quick bake, Easy options, All recipes, Drinks, Bakery, Desserts, Starters, Side dishes, Food, Dough and Ingredients. **All recipes** holds all 2,104 recipes with filter chips and a filter popup (type, level, time and sort).
- **Recipe pages for all 9 kinds** — pizza (dough formula, sauce, toppings, assembly, baking), drink (glass, ml / fl oz, 18+ age check), bakery (pan size or pieces), dough, food, ingredient, dessert, starter and side dish. One recipe page layout for everything: servings stepper, step timers, tips and notes, and "You might also like".
- **Dough Maker** — pick the number of pizzas, the size, the style and the hydration; LUX gives you flour, water, yeast, salt, sugar and oil in grams. Every calculation is kept in **Dough history**.
- **Saved** — bookmark recipes, doughs and lessons, and organize them into categories you can create, rename, change the picture of, merge and delete. Recent categories sit at the top.
- **New Recipe / My Recipes** — write and edit your own recipes with photos, ingredients, steps, oven settings and storage notes.
- **Learn** — 138 lessons (71 videos and 67 articles) across 9 topics: Dough, Sauce, Cheese, Baking, Cleaning, Tools, Cooking, Drinks and Ingredients. Video chapters, reading progress, offline images, search and filters.
- **Search** — typo-tolerant search on every screen. Tapping a search bar opens the search popup: Recent searches, Cook with what I have, Popular chips, Did you mean, top results and See all. Synonyms ("veggie", "dessert", "spicy"), "why it matched", search in steps and notes, and ingredient search.
- **Welcome flow and profile** — first launch asks for your name and picture; edit them any time from Edit profile.
- **Settings** — Appearance (System / Light / Dark theme, reduce motion, keep screen on), Language, Units (metric / imperial, inch / cm, °C / °F), Drinks (show alcoholic drinks, with an 18+ check), Dough maker defaults, Timers and alarms, and data management.
- **Menu** — the hub for Dough maker, History, New recipe, My recipes and Settings.
- **Light and dark themes** throughout.

The app has five bottom-bar tabs: **Menu, Saved, Home, Recipes and Learn**. Home is the start destination.

## Languages

LUX ships in **English** and **Persian (فارسی)**:

- **Settings → Language → App language**: Match phone, English or فارسی. The switch is instant — no restart — and persists.
- Match phone follows the phone's language: a Farsi phone starts the app in Persian, any other phone starts in English.
- Persian is a full right-to-left layout with the **Vazirmatn** font, mirrored back buttons, chevrons and sliders, and Persian digits (۰۱۲۳۴۵۶۷۸۹) in amounts, timers, temperatures, dates and timestamps.
- Everything is translated: the interface (939 strings, 22 plurals), all 2,104 recipes (34,424 strings), all 138 lessons (937 strings) and the search experience. Latin queries typed in Persian mode still find the Persian results, and the Persian alphabet order is used for A–Z sorting.
- Adding another language uses the same path: a `values-xx` string file, an entry in the language list and a translation dictionary.

## Content

- **2,104 recipes** in 9 types, each with a real photo: 9 preloaded JSON files in `app/src/main/assets/preloaded/` (`pizza`, `dough`, `drink`, `bakery`, `food`, `ingredient`, `dessert`, `starter`, `side_dish`) and the photos in `app/src/main/assets/images/recipes/`.
- **138 Learn lessons** in `app/src/main/assets/lessons.json`, with 99 offline images in `app/src/main/assets/images/lessons/`. Videos play from YouTube.
- **Persian translations** live in `app/src/main/assets/translations/` (`recipes_fa.json` and `lessons_fa.json`), keyed by the exact English text; the English content files stay untouched and any missing entry falls back to English. Persian UI strings are in `app/src/main/res/values-fa/strings.xml`.
- Recipes are seeded into a local Room database on first launch and the app works offline, except for YouTube videos in Learn.

## Tech

- **Kotlin 2.4** and **Jetpack Compose** with **Material 3**
- **Hilt** for dependency injection
- **Room** for recipes, bookmarks, categories, dough history and timers (database version 10)
- **DataStore** for settings, saved dough values, notes and lesson watch progress
- **Coil** for images, **kotlinx.serialization** for JSON, **Navigation Compose** for navigation
- **Haze** for the frosted glass blur behind the header controls
- **YouTube player** for Learn videos
- **Exact alarms, a foreground service and broadcast receivers** for step timers
- **R8 code shrinking, resource shrinking and a baseline profile** in release builds
- **271 unit tests** (JUnit + Robolectric) and Android lint; minSdk 26, targetSdk 37

## Build and run

**You need:** Android Studio with the Android SDK (or the command-line SDK), JDK 17 or newer, and an emulator or a phone with Android 8.0 (API 26) or newer.

```bash
# 1. Point Gradle at your Android SDK: create local.properties (not committed) with
#    sdk.dir=C\:\\Users\\you\\AppData\\Local\\Android\\Sdk

# 2. Build the debug app
./gradlew assembleDebug

# 3. Run the unit tests
./gradlew testDebugUnitTest

# 4. Build the release APK (needs the signing values below)
./gradlew assembleRelease
```

The debug APK lands in `app/build/outputs/apk/debug/`, the release APK in `app/build/outputs/apk/release/`.

Release builds are signed with the configuration in `app/build.gradle.kts`, which reads `storeFile`, `storePassword`, `keyAlias` and `keyPassword` from `local.properties`. Never commit `local.properties` or the keystore.

> `settings.gradle.kts` keeps a Huawei Cloud mirror for Google Maven next to the default repositories, because `dl.google.com` returns 404 on the author's network. You can remove the mirror if Google Maven works for you.

## Project structure

```
app/src/main/java/com/lux/app/
  core/       design system (colors, Archivo / Vazirmatn typography, shared parts)
              and locale (language state, Persian digits, RTL mirror)
  data/       Room database + migrations, seed loader, DataStore settings,
              repositories, localization (recipes_fa / lessons_fa dictionaries)
  domain/     pure models, dough and recipe calculators, search (text folding,
              Persian collation, fuzzy search, synonyms, ingredient search)
  feature/    screens and view models: home, recipes, section, recipe, redesign,
              doughmaker, bookmarks, newrecipe, education (Learn), onboarding,
              profile, settings, menu, agecheck, components
  timer/      step timers, alarms, notifications and boot restore
  di/         Hilt modules
app/src/main/assets/
  preloaded/            9 recipe JSON files
  images/recipes/       2,104 recipe photos (WebP)
  lessons.json          Learn lessons
  images/lessons/       99 lesson images
  translations/         recipes_fa.json, lessons_fa.json
  fonts/                font licence files
app/src/main/res/
  font/                 Archivo, New Amsterdam, Vazirmatn
  values/strings.xml    English UI strings
  values-fa/strings.xml Persian UI strings
app/src/test/           unit tests (271)
docs/                   README banner and screenshots
```

## Credits and licences

- **Fonts:** Archivo, New Amsterdam and Vazirmatn, all under the SIL Open Font License (licence files in `app/src/main/assets/fonts/`).
- **Open source:** Haze, Coil, Room, Hilt, DataStore, kotlinx.serialization, Navigation Compose and the YouTube player library.
- **Photos and recipes:** recipe photos and text come from the recipe source pages credited on each recipe, Wikipedia / Wikimedia Commons, TheMealDB and Openverse.
- **Videos:** Learn videos are linked from YouTube and belong to their creators.
- LUX is a personal project by Lucifer.

---

Made with care, flour and a lot of patience.
