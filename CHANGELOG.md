# Changelog

## 0.0.8 — 2026-12-27

This release includes the 0.0.7 drinks and bakery work.

### Added

- Step timers shown on drink and bakery recipe pages when a step has a timer.
- Room migration tests covering schema versions 1 → 8, including 7 → 8 additive columns and 4 → 8 bookmark conversion.
- Unit tests for preloaded recipe configs and seed sync policy.

### Changed

- Preloaded recipes split into per-type config files under `app/src/main/assets/preloaded/` (`pizza`, `drink`, `bakery`, `food`, `dough`, `ingredient`).
- Preloaded seed sync now records the applied seed version and skips rewriting unchanged recipes on cold start.
- Failures in recipe row mapping and timer background components are logged instead of silently swallowed.
- Lint is now blocking (`abortOnError = true`); fixed API 27 theme attributes, locale reads and snackbar resource lookup.
- Repository no longer tracks `.gitignore` or `References/`.

### Fixed

- Lint errors in composables and themes.
- Unnecessary Room writes and invalidations on every cold start.

## 0.0.7 — 2026-12-27

### Added

- Drinks and Bakery recipe families with dedicated recipe pages.
- Six preloaded drinks: Classic Martini, Negroni, Mojito, Strawberry Daiquiri, Virgin Mojito and Berry Smoothie.
- Six preloaded bakery recipes: Chocolate Cake, Cinnamon Rolls, Focaccia, Croissant, Brioche and Banana Bread.
- Drink scaling by glasses (1–8, extended to the recipe's own count), ML/FL OZ switch, strength, serve details and related drinks.
- Bakery scaling by round pan size (18/20/23/26 cm plus the recipe's own size) or pieces (4–24 step 2 plus the recipe's own count), whole-number eggs, oven box following the C/F setting, storage and tips.
- DRINKS and BAKERY rows on the Recipes tab, full section pages with filter chips, and related "You might also like" cards.
- Age check for alcoholic drinks, saved in DataStore; answering NO hides alcoholic drinks everywhere without deleting them.
- Settings → DRINKS → SHOW ALCOHOLIC DRINKS switch; Reset all settings clears the saved age answer.
- New Recipe forms for drink and bakery recipes, including method, glass, garnish, strength, pan/pieces, rise/cool and shelf.
- Food meal option SOUP; existing DRINK food recipes remain compatible.
- Room migration 7 → 8 adding recipe kind and nullable drink/bakery JSON columns.
- Unit tests for drink and bakery calculators, alcohol visibility, section filters and section IDs.

### Changed

- Seed version bumped 2 → 3; existing preloaded recipes stay unchanged.
- Recipe header supports drink and bakery variants; existing pizza pages stay unchanged.

### Fixed

- Review findings for section links and age gate.

### Notes

- Drink and bakery step timers are stored in recipe data but are not connected to the Dough Maker timer engine yet.
- Bakery units stay in the recipe's own units; the global Imperial setting does not convert grams/ml on bakery pages yet.

## 0.0.6 — 2026-12-26

### Added

- **Learn tab** with video and article lessons loaded from `assets/lessons.json`.
- Lesson search, topic/type/level filters, featured lesson, continue watching and watch-progress tracking.
- YouTube lesson player with fullscreen support and timestamp chapters.
- Lesson bookmarks, including saving lessons to bookmark categories.
- "Open Dough Maker" shortcut on dough lessons and "Up next" lesson suggestions.
- Unit tests for lesson data and watch-progress rules.

### Changed

- Bottom-bar arch geometry and selected-tab label alignment refined.
- Bookmarks header alignment adjusted.
- Settings privacy copy now explains that YouTube videos and thumbnails load from YouTube.
- README updated for the current feature set and 0.0.6.

### Fixed

- Lesson bookmarks now open the lesson from Bookmarks and category pages.
- Lesson navigation and bookmark wiring completed so the app builds and runs.

### Notes

- Learn lesson content is still placeholder data: video IDs are empty and article bodies are placeholders.
- Recipe-step timers are stored in recipe data but are not yet connected to the Dough Maker timer engine.
- New Recipe still starts with blank ingredient rows and a blank step that must be filled in or removed before saving.
