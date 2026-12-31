# Changelog

## 0.5.2 — 2027-01-01

Second bug-fix round from the phone list: recipe page polish, Home circles, Persian search in English, swipe in Persian and the footer.

### Fixed

- **Stat tiles on recipe pages**: the three tiles under the hero (count / time / difficulty) have vertical padding and grow when their text needs it, so the label, value and unit never touch the card edges — on every recipe kind's page, in English and Persian, dark and light, also at 115 % font scale.
- **Recipe hero**: the hero is at least 420 dp tall and grows with its content, so the title and the description (up to three lines) always fit with the 20 dp bottom padding intact and nothing is clipped by the rounded bottom corners — in English and Persian, on every recipe kind's page and at 115 % font scale.
- **Recipe name popup flags**: the flag emoji is measured and scaled to fit its 44×30 rounded badge, so the whole flag is visible for every country in English and Persian, dark and light.
- **Recipe name popup opens from the whole hero**: a tap anywhere on the hero (photo, title or description) opens the recipe name card, on every recipe kind's page and for user recipes; the pinned back / save / edit buttons keep working, scrolling does not open it, and the accessibility label "Open recipe name" is kept.
- **Swipe direction in Persian**: in Persian the swipe follows the mirrored bottom bar — a right swipe goes to the next tab (Home → Recipes → Learn), a left swipe to the previous one (Home → Saved → Menu), stopping at the ends; English keeps left → next, right → previous. The tab-switch slide follows the same direction in Persian, and pushed pages still slide in from the left and back out to the right.
- **Home circles — All first, Dough last**: a new "All" / «همه» circle sits first in the Home row and is selected by default; it matches every recipe, shows a 2×2 collage of photos from different kinds, and its Today's picks mix types (one recipe from each kind, e.g. a pizza, a drink and a dessert) with the rows showing every recipe. Dough moved to the end: All, Pizza, Bakery, Drinks, Desserts, Starters, Side dishes, Dough.
- **Persian search in English mode**: a Persian query typed while the app is in English now searches the Persian content of the recipes (names, descriptions, ingredients, steps and tips from `recipes_fa.json`) with the Persian synonyms and returns the matching recipes in English — in the Home search popup, Recipes search, "See all N results" and "Did you mean". Persian text typed in English mode renders in Vazirmatn in search fields and other inputs (Archivo has no Persian glyphs). Latin queries in English and Persian queries in Persian are unchanged.
- **Footer**: the footer text stays English ("A LUX PROJECT . MADE BY LUCIFER") in Persian on the Menu tab and in Settings.

### Notes

- Version 0.5.2 (versionCode 23). No database or content change: the preloaded JSONs, `recipes_fa.json` and `lessons.json` are untouched.

## 0.5.1 — 2026-12-31

Bug-fix round for the issues reported on the phone: Persian layout, swipe direction, recipe translations and article links.

### Fixed

- **Swipe direction in Persian**: the physical gesture is the same in both languages now — a left swipe goes to the next tab in the bottom-bar order (Menu → Saved → Home → Recipes → Learn, so Home → Recipes), a right swipe to the previous one (Home → Saved), stopping at the first and last tab. In Persian the bar is mirrored, so the next tab is the one to the left of the current tab; the gesture no longer flips for RTL.
- **Home**: the Spicy circle is gone from the Home categories row (Pizza, Dough, Bakery, Drinks, Desserts, Starters, Side dishes stay; the spicy search tag and synonyms are unchanged).
- **Menu tab cards**: the Dough maker hero, History, My recipes, New recipe and Settings cards grow with their text instead of clipping it at the card border — in English and Persian, dark and light, also at larger font scales.
- **Home search bar in Persian**: the Home header fits its content, so the search pill keeps its full 52 dp height and full-size button in Persian (and at larger font scales); the header still collapses into the pinned glass bar on scroll and the search popup opens from it.
- **Profile picture on the Menu tab**: the header avatar and the pinned avatar are tappable and open the same "Edit profile" menu (and Edit profile sheet) as on Home, in LTR and RTL.
- **Sliders in Persian**: minimum at the right end, maximum at the left, the fill runs from the right end to the thumb, the thumb sits exactly on the fill boundary, ticks on the unfilled side, and drag/tap follow the finger (dragging left increases the value). Applies to the dough count, dough size and hydration sliders; English unchanged.
- **Step timer sheet**: the step text and the ring scroll inside the sheet and the ring shrinks to the space available, so the Start/Stop/Resume button, the Pause / Next step (Done on the last step) links and the permission notes are always fully visible and tappable — on 1080×2340 phones and on the Pixel 9 Pro, in English and Persian, dark and light, idle / running / paused / ringing, with and without a duration range.
- **Persian recipe content**: ingredients, steps, dough rows and storage of the food (267) and made-ingredient (214) preloaded recipes are now translated too (their content lives in `userRecipe`, which the localizer skipped before). User-created recipes stay untouched.
- **Search popup**: the recent-searches and results popup opens below the real measured search bar on every screen that uses the header (Recipes, Saved, All recipes, section pages, Home) in English and Persian.
- **Filter popup**: the sharp filter button and the arrow sit on the same side as the filter button of the search row (left in Persian, right in English) at its real bounds; the panel height is bounded to the screen, the filter groups scroll inside it and the Apply button stays pinned and tappable on 1080×2340 and on the Pixel 9 Pro, in English and Persian, dark and light (Recipes, Saved, section pages). The Learn tab's own filter follows the same row and anchors correctly.
- **Links in Learn articles**: URLs in article text (paragraphs, bullets, tips, link rows and video descriptions) are underlined in the accent colour and open the browser when tapped, wrapping correctly in English and Persian. No other article text changed.

### Notes

- Version 0.5.1 (versionCode 22). No database or content change: the preloaded JSONs, `recipes_fa.json` and `lessons.json` are untouched.
- Known content defect found while testing (not changed in this round): the seed recipe `cand_persian_ingredient_torshi-seer` lists an ingredient literally named `)` (in the English seed too).

## 0.5.0 — 2026-12-30

Recipe name popup with origin and translations, and swiping between the main tabs.

### Added

- **Recipe name popup**: tap the title on a recipe page to open a bottom sheet with the full recipe name (the hero title is cut at two lines, the popup shows it all), the recipe's description, an Origin card (flag and country) and a collapsible Translation card listing the Italian, Persian, Arabic, Spanish and French names — labels at the start, names end-aligned, each in its own script. The Translation card is collapsed on every open and its header toggles it. Close with the X, a tap on the dimmed background or system back; the sheet scrolls when taller than the screen. In Persian the title, description and Origin country are the localized Persian ones while the Translation list shows all five names in both languages. User recipes open the same sheet with their name and description only.
- **Origin and names data**: `assets/translations/recipe_names.json` — an origin country for all 2,104 preloaded recipes (the existing country where the source had one, the 387 Persian recipes → Iran, the rest assigned by dish origin, e.g. Chicken Tikka Masala → India, Chilli Con Carne → Mexico, New York / Detroit / Grandma / Tavern doughs → USA) and the Italian, Arabic, Spanish and French names (Persian names come from `recipes_fa.json`), plus Persian names and ISO codes for 158 countries. The 9 preloaded JSON files and `recipes_fa.json` are untouched. Flags render from the ISO code as emoji in a rounded box.
- **Swipe between the main tabs**: a horizontal swipe left or right on the root screen of the five bottom-bar tabs (Menu, Saved, Home, Recipes, Learn) switches to the adjacent tab, the same as tapping the bottom bar (existing transition and saved tab state). Direction follows the visual order of the bar: in English a left swipe goes to the next tab (Home → Recipes), in Persian the bar is mirrored so the same physical swipe follows the visual order; the first and last tab stop there. Swipes on horizontally scrolling content (Home circles row, recipe rows, chip rows, carousels) scroll that content instead, vertical scrolling is untouched, pushed pages never switch tabs, and the gesture is off while a dialog, sheet, popup, search overlay or the keyboard is open.
- Unit tests: all 2,104 recipes have an origin in the country map and five non-empty names in their own scripts, Persian names match `recipes_fa.json`, Scotland → GB, flag emoji helper, Persian and impasto origins; tab swipe direction and next-tab logic in English and RTL and the distance/velocity thresholds.

### Notes

- Version 0.5.0 (versionCode 21). No database change; one new asset (`recipe_names.json`, ~464 KB).

## 0.4.0 — 2026-12-30

Persian language and Persian recipes: the whole app in Persian with RTL, the Vazirmatn font and Persian digits, and every preloaded recipe and lesson translated.

### Added

- **Language setting** (Settings → Language → App language): Match phone, English, فارسی. The switch is instant — no restart — and persists; Match phone follows the phone language (Persian when the phone is Persian, English otherwise).
- **Persian UI**: all 939 strings, 22 plurals and both arrays (recipe quotes and the search Popular chips) translated in `values-fa`; Vazirmatn font (6 weights: Regular, Medium, SemiBold, Bold, ExtraBold, Black) for Persian; RTL layout with mirrored chevrons, sliders and back buttons; dialogs, bottom sheets, popups and dropdown menus follow the app language; Persian digits ۰۱۲۳۴۵۶۷۸۹ everywhere in Persian (amounts, timers, percentages, temperatures, dates, timestamps, version), Western digits in English; notifications and timers follow the app language.
- **Persian recipes**: all 2,104 preloaded recipes translated — names, descriptions, tips, ingredients, steps, sauces, toppings, dough formulas, oven notes, storage, glass, garnish and ingredient groups (34,424 strings in `assets/translations/recipes_fa.json`). The built-in "Pizza Dough" category shows «خمیر پیتزا». User recipes are never translated, and any missing entry falls back to English.
- **Persian lessons**: all 138 lessons (71 videos + 67 articles) translated — titles, descriptions, chapter labels, article headings, paragraphs, bullets and tips (937 strings in `assets/translations/lessons_fa.json`); Learn topics and levels show in Persian (خمیر، سس، پنیر، پخت، نظافت، ابزار، آشپزی، نوشیدنی، مواد اولیه; آسون، متوسط، سخت); source lines keep their URL.
- **Persian search**: Arabic/Persian letter folding (ي→ی، ك→ک، آ→ا), ZWNJ, Persian digits and tatweel handled in queries; Persian synonyms (تند، دسر، شیرینی، گیاهی، نوشیدنی، پنیر، شکلات…); a Latin query in Persian mode still searches the English originals and returns the Persian recipes and lessons; Persian alphabetical order (ا ب پ ت ث ج چ …) for A–Z sorting, section and category orders.
- Unit tests for Persian text folding, collation, Persian recipe and lesson search, Latin-query fallback and Persian A–Z sorting.

### Changed

- Recipe and lesson search results, suggestions and "did you mean" are in the app language.
- Temperature conversion in imperial mode also converts Persian «درجه» values to °F.

### Notes

- Version 0.4.0 (versionCode 20). No database or content change: the English content assets are untouched and the translations ship as two extra JSON assets with English fallback for any missing entry.

## 0.3.2 — 2026-12-30

Search popup on every search bar, voice search removed, "Edit profile".

### Added

- **Search popup**: tapping a search bar opens a panel under the bar that grows from the bar's bottom edge (dark panel #3D3837, light panel #E7E3DC, radius 24, soft shadow, 10% scrim over the page below the header). Available on Home, Recipes, All recipes, section pages, History, My recipes, Related, Learn, All videos, Articles, Saved, All categories and the category page.
  - **Empty query**: Recent searches (the last 3, shared by every search bar, with Clear and a per-row X), "Cook with what I have" on Home only (chip above Popular; active while ingredient mode is on; tapping it again turns ingredient mode off) and Popular chips: Margherita, Cinnamon rolls, Focaccia, Chocolate cake, Quick bake.
  - **Typing**: a "Did you mean" pill when the search has a correction (tapping it applies the correction), up to four rows of that screen's own results — photo, name, subtitle ("Pizza · 25 min", "Drink · 5 min · 18+", "Video · 5 min", "Article · 4 min read", saved count for categories) and a grey arrow — and "See all N results".
  - Recipes, All recipes, section pages, History, My recipes, Related and Home show recipe results ("See all N results" opens All recipes with the query; Home's N is the recipe count of the global search). Learn, All videos and Articles show lessons; Saved and the category page show saved items; All categories shows category results.
  - The popup closes on a tap outside, system back, opening the filter popup, picking a row or chip, See all, or IME Search (which runs the search and hides the keyboard). With no results and no correction it closes and the page's own "No results" state shows; with only a correction the pill shows alone.
  - The popup wraps its content with 24dp bottom padding, is capped at the space above the keyboard and scrolls when taller.
  - Searches are recorded in Recent when a search runs (IME Search, a Popular or Recent row, a result row, See all).
- Unit tests for the popup helpers: kind and time labels, popular chips order, typing content, recipe correction in the global search, and clearing the search history.

### Changed

- Avatar menu option "Edit pfp" → "Edit profile".
- Home no longer shows recent-search chips or the ingredient toggle under the search bar; the Cook chip in the popup replaces both.
- The category page (old theme) uses the same popup for its saved items instead of the old suggestion dropdown.

### Removed

- **Voice search**: the microphone button on every search bar, `VoiceSearch`, `RedesignVoiceButton`, the speech-recognizer `<queries>` block in the manifest and their strings and icons.
- The old suggestion dropdown and the in-page "Did you mean" row on every search screen.

### Notes

- Version 0.3.2 (versionCode 19). No content or database change.

## 0.3.1 — 2026-12-29

Performance and app size: faster cold start, smoother scrolling, much lower memory use, a much smaller APK and faster install — same features, content and design.

### Changed

- **Photos as WebP**: all 2,104 recipe photos and 99 lesson images converted from 640 px JPEG to WebP (longest side 420 px, quality 55); the two large design PNGs converted to WebP and the unused `card_spicy_margherita.png` removed. Bundled images 59.1 MB → 34.4 MB.
- **R8 code shrinking** enabled for release (`isMinifyEnabled` + `isShrinkResources`, rules for kotlinx.serialization and enums; Room, Hilt, Coil, DataStore, Haze, lifecycle and the YouTube player ship their own rules): dex 52.6 MB (14.9 MB in the APK) → 4.3 MB (2.3 MB in the APK). Release APK 80.6 MB → 41.1 MB.
- **Baseline profile**: a hand-written `app/src/main/baseline-prof.txt` covering app startup, the data layer, search and the main screens (on top of the library profiles already shipped by Compose, DataStore, Haze and Coil), installed at startup by `androidx.profileinstaller`.
- **Startup**: the seed check no longer reads and parses the 8.2 MB of preloaded JSON on every cold start. `SeedRecipeLoader.SEED_VERSION` holds the hash of the bundled assets (guarded by `SeedVersionTest`); when the stored version matches and preloaded recipes exist, the sync returns immediately. The seed sync now runs once per process on the application scope (`SeedSynchronizer`, started from `LuxApplication`), not from every ViewModel's init.
- **Recipe decoding**: `RoomRecipeDataSource.observeRecipes()` watches light `(id, updatedAt)` stamps, reuses decoded `Recipe` objects for rows that did not change (a changed section link only copies the recipe) and fetches full rows only for new or changed ids. `RecipeRepositoryImpl` shares one decoded recipe flow and one sections-with-recipes flow across all collectors (`shareIn`, replay 1), builds every section's recipe list in one pass and reuses it for Home, Recipes, All recipes, section pages and History. Search documents now hit the per-recipe cache across screens.
- **Images at runtime**: Coil uses hardware bitmaps decoded at the size each image is drawn, a memory cache of 20% of the available memory, and no crossfade on cards, hero and menu images.
- `.gitattributes` keeps `app/src/main/assets/**` byte-exact so the seed version hash is stable on every machine.
- Version 0.3.1 (versionCode 18).

### Notes

- No feature, content or design changes; 2,104 recipes and 138 lessons unchanged. No database schema change and no new dependency.
- Measured on emulator-5554 (release build, existing data): cold start on Home 1.2–1.8 s → 0.6–0.9 s (welcome flow 0.4–0.7 s); janky frames Home 27% → 20%, Recipes 48% → 15%, All recipes 68% → 13%, recipe page 16% → 12.5%; memory PSS 138 MB → 77 MB on Home and 173 MB → 97 MB on All recipes; fresh install 10.5 s → 4.3 s; APK 80.6 MB → 41.1 MB.

## 0.3.0 — 2026-12-29

First-launch welcome flow and profile (name + picture).

### Added

- **Welcome flow** shown only the first time the app opens (and again after clearing the app data): three full-screen steps with no bottom bar, edge-to-edge behind the status bar:
  - **Welcome**: red block with rounded bottom corners, LUX wordmark, 3-step progress (active pill + two dots), "Let's start your cooking journey." title, subtitle and Next button. No Skip.
  - **Name**: back glass circle, progress, "What's your name?", outlined text field (30 characters max) with an "N / 30" counter, Next and Skip.
  - **Picture**: back glass circle, progress, "Add your picture", 180dp dashed circle with a camera icon, Camera (system camera through TakePicture + FileProvider, no new permission) and Gallery (Android photo picker, PickVisualMedia) buttons, Done and Skip. The picked picture shows inside the circle.
  - Back circle and system back go to the previous step; system back on step 1 leaves the app. Skip on steps 2 and 3 finishes immediately, saving the typed name and picked picture (if any).
  - On an update from 0.2.0 the flow shows once (the flag is new).
- **Profile**: name (30 characters max, trimmed) and picture (copied into `filesDir/profile`, scaled to at most 512 px, JPEG) stored in the existing DataStore preferences (`profile_name`, `profile_picture`, `onboarding_done`). Empty or skipped name shows "Chef".
- **Home header**: greeting name from the profile (replacing the hardcoded "Lucifer") and the profile picture as the 44dp avatar; the new placeholder person picture (`avatar_default`) is used when no picture is set.
- **Avatar menu**: tapping the Home avatar opens a small dark menu growing from the avatar's top-left corner with one option "Edit pfp" (pencil icon); tapping outside closes it.
- **Edit profile sheet**: like the Edit category sheet — title "Edit profile", subtitle "Name and picture", picture with "Change picture" (chooser sheet: Camera / Gallery / Remove picture), name field with "N / 30" counter, "Save changes" light button. Saving updates Home immediately; closing without saving keeps the old values and deletes a picked but unsaved picture. "Remove picture" only appears when a custom picture is set (the default placeholder cannot be removed).
- **Menu screen** avatars (pinned header and header) show the profile picture.
- Unit tests for the profile repository (defaults, finish, skip, name trim / truncate / blank, picture set / clear, edit after onboarding, display name).

### Changed

- `RedesignCategoryNameField` uses the field background and text tokens (fixes readability in light theme) and takes `placeholder` and `maxLength`.
- `CategoryPicturePicker` is public and reused by the Edit profile sheet.
- New default avatar placeholder image (`avatar_default.png`).
- Version 0.3.0 (versionCode 17).

### Notes

- No new dependencies and no database schema change.

## 0.2.0 — 2026-12-29

Search improvements: typo-tolerant search in every search bar, global search from Home, recent searches, filters and sort, synonyms, "why it matched", voice search, search in steps and notes, and ingredient search.

### Added

- **Typo-tolerant search engine** (`domain/search/`): every query word must match a word of the item exactly, as a prefix, or within a small edit distance (one typo for 3–5 letter words, two for 6+; adjacent swapped letters count as one typo); accents and punctuation are ignored; results are ranked with name matches above ingredients, descriptions, steps, notes and tags.
- **Live suggestions** under every search bar (up to 5), with the matching part highlighted; tapping a suggestion fills the search bar.
- **"Did you mean"** correction when a word is misspelled, shown as a button in the empty state and as the first suggestion.
- **Global search from the Home search bar**: while typing, Home shows grouped results — Recipes (N) with up to 10 cards, Learn (N) with up to 5 lessons, Saved (N) with up to 5 saved items — each with "See all" opening All recipes / Learn / Saved with the query filled in. The filter popup applies to the Recipes group.
- **2-column All Recipes-style grid for search results** in every search bar: Home global search, All recipes, Recipes tab, section pages, Saved (categories hidden while searching), Learn, All videos, Articles, History and My recipes.
- **"Why it matched"** line on search result cards: "Contains mozzarella" (ingredient), "In description", "In steps", "In your note", "Matches vegetarian" (tag or synonym). Name matches show no line.
- **Synonyms** (`Synonyms.kt`): veggie / veg / vegetarian → vegetarian recipes, dessert / sweets → cake, cookie, brownie, pie, tart, pudding, cheesecake, sweet, salami → pepperoni / salami / sausage / chorizo, soda → drink / cocktail / smoothie / milkshake, bbq → barbecue / grill, choc → chocolate / cocoa, spicy / hot → spicy recipes, alcoholic / boozy → alcoholic drinks, mocktail, breakfast, cheesy / cheese, meat, seafood / fish, quick / easy.
- **Search inside user recipe steps and notes**: user recipe steps, pizza assembly steps, dough / sauce / drink / bakery / dish steps and the "My note" text of every recipe are searchable; `NoteRepository.observeAllNotes()` feeds notes into the index.
- **"Cook with what I have"** toggle under the Home search bar: type ingredients separated by commas (or semicolons / new lines); recipes are ranked by how many of those ingredients they contain, with "3 of 4 ingredients" and "Missing: …" (or "All ingredients") on each card. Works offline on every recipe kind (pizza sauce / toppings, dough flours / extras, drink ingredients, bakery, dish, food, ingredient and user recipes).
- **Recent searches**: the last 3 searches appear as chips under the Home search bar when the query is empty; a search is remembered when you press search or open a result; tap a chip to run it, long-press to remove it. Stored in the existing DataStore preferences (`search_recent`), no database change.
- **Voice search**: mic button beside the search button on Home and beside the filter button in the search overlay; uses Android's speech recognizer (`RecognizerIntent.ACTION_RECOGNIZE_SPEECH`) and shows "Voice search is not available on this phone" when the phone has none. No new permission or dependency.
- **Sort** in the filter popup: Best match (default), Quickest (total time ascending) and A–Z; counted in the filter badge and applied to search results everywhere (Home global Recipes group, All recipes, Recipes tab, section pages, History, My recipes).
- Unit tests for the search engine (typos, swapped letters, accents, ranking, suggestions, corrections, synonyms, reasons, steps, notes, ingredient search, global search, saved items, sort, recent searches).

### Changed

- Every search surface uses the same engine: All recipes, Recipes tab, section pages, Saved, All categories, category page, Learn, All videos, Articles, History and My recipes.
- `LessonFilter.matches` uses the fuzzy lesson search.
- Search result cards highlight the matching words in the title.
- Version 0.2.0 (versionCode 16).

### Notes

- No new dependencies and no database schema change; recent searches live in the existing DataStore preferences.
- Search documents and normalized ingredient names are cached per recipe so typing stays fast with 2,104 recipes.
## 0.1.1 — 2026-12-29

Recipe instructions cleanup for all 2,104 recipes, plus a duplicate-recipe list (no recipes deleted).

### Changed

- **Recipe instructions cleaned for all 2,104 recipes** (1,249 recipes changed, 20,196 → 25,752 steps):
  - Junk steps removed: FAQ blocks, comments, author bios, post navigation, URLs, health claims, section headings and blog promos.
  - Other recipes' steps dropped on 14 multi-recipe pages (e.g. Barfi 61 → 12 steps, Granita 37 → 5, Sharbat Nana 24 other-recipe steps removed); only the recipe named in the title keeps its steps.
  - Long steps split into one action per step (target ≤200 characters, single unbreakable sentences up to 250; longest step 245 characters, none over 250).
  - Step numbering removed; short step titles kept ("Combine and simmer: ...").
  - 1,316 useful tips and notes moved from steps into the recipe's Tips field (appended to existing tips) across 689 recipes.
  - 2 recipes with no real instructions keep empty steps: Persian Tea with Mint and Dried Lime, Shir Khorma (their notes moved to Tips).
  - Ingredients, amounts, times, titles, descriptions, ids, recipe count (2,104) and JSON schema unchanged.
- **Duplicate list**: 115 duplicate groups covering 275 recipes (exact-name, near, cross-type), 130 variant pairs listed separately (gluten-free, sugar-free, vegan, air-fryer, etc.) and 318 similar-name pairs judged different. No recipes were deleted.

## 0.1.0 — 2026-12-29

Real content: 2,104 recipes with real photos, 138 real Learn lessons with offline images, and the made-ingredient catalog removed.

### Added

- **2,104 preloaded recipes** in the nine recipe files (replacing the 46 sample recipes):
  - Pizza 201, Bakery 226, Dough 218, Drinks 228, Food 267, Ingredients 214, Desserts 250, Starters 250, Side dishes 250.
  - Every recipe keeps its candidate id, name, description, ingredients, steps, tips, source name, source URL and country.
  - Shared sections (Recommended, Quick bake, Easy options, Weekend favorites) and the app section objects (Drinks, Bakery, Food, Dough, Ingredients, Desserts, Starters, Side dishes) are kept; sort order is renumbered 1..N in each file.
- **A real photo for every recipe**: 2,104 JPEG photos in `assets/images/recipes/<id>.jpg` (53.7 MiB, average 26.8 KB, max 640 px wide). `imageRef` and `heroImageRef` point to the local asset. 1,926 photos come from the recipe's own source page; 164 are close-match fallbacks (Wikipedia, Wikimedia Commons, TheMealDB, Openverse, allrecipes image CDN, web search) because allrecipes.com blocks page requests; 14 sample photos were kept.
- **138 Learn lessons** (replacing the 8 sample lessons): 71 videos, 67 articles, 1 featured lesson, 59 with timestamps, 21 with the Dough Maker link.
  - 9 topics: Dough 26, Drinks 25, Cooking 18, Baking 16, Tools 13, Ingredients 12, Cleaning 10, Sauce 10, Cheese 8. New topics: **Cooking**, **Drinks**, **Ingredients**, each with its own color.
  - **Offline images**: 71 video thumbnails and 28 article images stored in `assets/images/lessons/` (99 JPEGs, 1.6 MB). Videos show the local thumbnail; articles show their local images without internet.
- Database version 10: migration 9 → 10 deletes old made-ingredient bookmarks and category items.

### Changed

- **Made-ingredient catalog removed**: the made-ingredient page, route, catalog, bookmarks, related links and the Fresh Mozzarella sample photo are gone. The Ingredients row now shows the 214 preloaded ingredient recipes.
- **Recipes tab rows** in this order: Recommended, Quick bake, Easy options, All recipes, Drinks, Bakery, Desserts, Starters, Side dishes, Food, Dough, Ingredients. Each type row uses its data section when present, otherwise it is built from recipes of that kind and opens All recipes.
- **Recipes tab subtitle** is now a daily motivational quote (24 quotes, one per day, same all day).
- Settings "Clear bookmarks" text no longer mentions made ingredients.
- Version 0.1.0 (versionCode 14).

### Notes

- Candidate folders, validators and reports stay outside the repository.
- Reports: `BUFA-6-no-photo-recipes.md` (0 recipes without a photo; the 163 fallback photos are listed), `BUFA-6-photo-sources.md` (sources and sizes), `BUFA-6-review-fields.md` (derived and missing fields filled in the candidates).
- Existing features unchanged: age gate, hide alcoholic drinks, timers, notes, related recipes, bookmarks, categories, search and filters.

## 0.0.13 — 2026-12-28

Three new recipe types: Dessert, Starter and Side dish, with 18 sample recipes.

### Added

- **Dessert**, **Starter** and **Side dish** recipe types with 3 new recipe files (`dessert_recipes.json`, `starter_recipes.json`, `side_dish_recipes.json`) and 6 sample recipes each (18 total): name, description, difficulty, prep and cook/bake minutes, servings, ingredients, steps with timers, oven settings where it makes sense, tips and placeholder photos.
- **New recipe page** for these types: 3 tiles (Difficulty, Prep, Cook/Bake), a Servings card with − / + that recalculates the ingredient amounts, Ingredients with checkboxes, Instructions with step timers, a Baking card only when the recipe has oven settings, Tips with note and "You might also like". No Pizzas/Size/Thickness card and no Pizza/Dough switch.
- **Recipes tab rows**: Drinks, Bakery, Desserts, Starters, Side dishes (in that order); each opens its own section page and All recipes chip.
- **Home circles**: Pizza, Spicy, Dough, Bakery, Drinks, Desserts, Starters, Side dishes.
- **Filter popup**: Type has 9 options in 3 rows of 3 — (All, Pizza, Dough), (Food, Drinks, Bakery), (Desserts, Starters, Side dishes).
- **All recipes chips**: Desserts, Starters, Side dishes added after Bakery.
- Database version 9 adds the `dishJson` column (migration 8 → 9) so the new recipe details are kept.
- The seed version changes automatically, so existing installs get the 18 new recipes on the next start.

### Changed

- Version 0.0.13 (versionCode 13).

### Notes

- New Recipe forms are unchanged: the new types are preloaded sample recipes only for now.
- Existing pizza, dough, drink, bakery, made-ingredient and user-recipe pages are unchanged.

## 0.0.12 — 2026-12-28

Drink page Units label and the redesigned +18 age check screen.

### Added

- **Units** label on the left of the ml / fl oz segmented control inside the Glasses card on the drink recipe page (the control is now content-sized on the right, as in the picture).
- Redesigned **+18 age check** screen: full-screen #242323 background, red block #49111C from the top to 61% of the screen height with 36 bottom corners, 140dp light circle with "18+", 40sp/900 title, 13sp/600 subtitle, "Yes, I am" light button and "No" dark button (58 high, radius 22, 20 side margins, 10 gap). No bottom bar, no back button; Yes / No / Back logic unchanged.

### Changed

- Version 0.0.12 (versionCode 12).
- Age check texts are sentence case ("Are you old enough to drink?", "This contains alcohol. Answer for the legal age where you live.", "Yes, I am", "No").

### Notes

- Only preloaded drink and bakery recipes use the drink / bakery pages; user-created recipes keep the user-recipe layout.
- The age check screen uses the redesign colour tokens, so it matches the dark picture in dark theme and stays readable in light theme.
- No other drink, bakery or made-ingredient page changes.

## 0.0.11 — 2026-12-28

Third redesign: Learn tab (Learn, All videos, Articles, lesson video, article reader, Learn filter popup), made-ingredient page, "You might also like" / "Used in" list pages, section pages and card name text rules.

### Added

- Redesigned **Learn** tab: red header with search and filter, topic chips, Featured card, Continue watching card with progress bar, Videos row, Articles list and empty state.
- New **All videos** page: two-line title, real video count, search, topic chips, Level filter and full-width video cards (includes the featured video).
- New **Articles** page: title, guide count, search, topic chips, Level filter, one featured guide card and article rows.
- Redesigned **Lesson video** page: 290-high hero with play circle and 0:00 / length bar, title, description, Length / Level / Source tiles, "In this video" chapters with time pills, "Open Dough maker →" on dough lessons, "Up next" rows, bookmark and long-press category picker.
- Redesigned **Article reader**: 320-high hero with title and meta, paragraphs, "Day by day" rows card, red Tip card, "Read next" rows with All →.
- **Learn filter popup**: Type (All / Videos / Articles), Level, Reset and Apply · N filters; All videos and Articles show Level only.
- Article blocks now support rows (title + text rows card) and a red tip card; the cold-proof article uses them.
- Redesigned **made-ingredient page** (Fresh Mozzarella) using the single recipe page layout: photo hero, stat tiles, amount slider card with live scaled ingredients, step cards, storage, tips with note and "Used in" row.
- Redesigned **"You might also like"** and **"Used in"** list pages using the All recipes layout (two-line title, count, search, filter, type chips, 2-column grid).
- Redesigned **section pages** (Recommended, Quick bake, Easy options, Drinks, Bakery, Weekend picks and any other section) using the All recipes layout; the old Drinks and Bakery category chips now live in the filter popup as a "Category" group.
- **Card name text rules** on every photo card: words never break mid-word, one-word names stay on one line and scale down (words longer than 10 letters show the first 10 letters + "..."), multi-word names wrap at spaces over at most 3 lines and end with "..." when cut.
- Unit tests for the card name rules.

### Changed

- Version 0.0.11 (versionCode 11).
- Lesson video player reports its position to the page so the hero progress bar and time labels follow the video; the player error state uses the redesign style.
- Stat tiles accept a value text style (lesson tiles use 20sp so "YouTube" fits).
- Related row accepts a title ("Used in" on the made-ingredient page).
- Recipe filters gained a section category used by the Drinks and Bakery filter popup.

### Notes

- All videos includes the featured video (4 videos with the current data).
- The Learn screens share one commit because they share the new Learn components and navigation routes.
- Learn card titles (lesson and article cards) keep normal wrapping; the card name rules apply to photo cards (recipes, made ingredients, categories, saved items).

## 0.0.10 — 2026-12-28

Second redesign: Menu, Settings, Single recipe, Dough maker, Dough history, category picker and category sheets, step timer popup, History and My recipes.

### Added

- Redesigned **Menu** screen: Dough maker tile with the last values, History and My recipes tiles, New recipe and Settings tiles.
- Redesigned **Settings** screen: grouped rows, switches, segmented units, Manage data opening in place, permission pills, footer kept.
- Redesigned **Single recipe** screen for all kinds (pizza, dough, drink, bakery and user recipes): photo hero, stat tiles, controls, ingredients card, step cards, info cards, tips, related cards and note dialog.
- Redesigned **Dough maker** screen with sliders for pizzas and size, style segmented control, light summary box and hydration editor sheet.
- **Step timer popup** (ready / running / paused / ringing) with range stepper, Next step / Done links and permission intro card; recipe steps now open the same timer popup and keep running when the sheet closes.
- Redesigned **Dough history** screen: Today / Earlier sections, cards with hydration pill, Flour / Water / Yeast boxes, Use again, bookmark, swipe-left delete and Clear all confirm.
- Redesigned **category picker** popup: New category row, category rows with picture, name, "N saved" and round check, live "Done · N selected", locked Pizza Dough row for doughs.
- Redesigned **category sheets and dialogs**: long-press action sheet (Edit / Merge / Delete; Pizza Dough has Edit only), New category and Edit category sheets with picture picker, Confirm delete, single-dialog Merge (Pizza Dough is never a target) and Confirm clear all. Red confirm buttons are hold-to-confirm.
- Redesigned **History** and **My recipes** pages using the All recipes layout, with long-press action sheets, Delete from history, Delete user recipe (also removes bookmarks, category links and history) and Edit.
- Unit tests for the redesigned formatting, Home, Saved, Recipes and All recipes screens.

### Changed

- Dough maker and recipe step text is sentence case.
- Recipe step timers use their own timer keys so dough and pizza steps can run at the same time.
- Category picker subtitle shows the item name ("Margherita · pick one or more").
- Version 0.0.10 (versionCode 10).

### Fixed

- "Add picture" for categories now imports the picked photo (the picture store returned null because `decodeStream` returns null with `inJustDecodeBounds`).
- Light theme text on red selected rows in the category picker.

### Notes

- The hydration editor has no typed number box or reset: −/+, slider and Apply only, as in the design.
- Recipe related card titles are 22sp because Archivo is wider than the mockup font.
- The recipe step timer popup has a small "Next step" / "Done" link under the note.
- Drink third tile is Strength or Glasses; bakery Storage is its own info card; user recipe steps use the timer minutes set in the recipe.

## 0.0.9 — 2026-12-27

First redesign: Home, Saved, All categories, Recipes and All recipes.

### Added

- Archivo font family (with OFL licence) and new redesign colour, type and dimension tokens.
- Shared redesign parts: photo cards, chips, saved badge, empty / loading / error states, filter popup and floating frosted bottom bar (Haze, solid fallback below Android 12).
- Collapsing header with pinned glass back / search / + buttons, status-bar scrim and search overlay.
- Redesigned **Home**: category circles filter the feed, Today's picks, Quick bake / Easy options / Weekend picks rows, search and filter.
- Redesigned **Saved**: categories (4 recent), saved cards, badge tap to unsave with UNDO, long-press category picker, search and filter.
- Redesigned **All categories**: two-line header, + button, 170-high cards, search and filter.
- Redesigned **Recipes** tab: Recommended, Quick bake, Easy options, All recipes, Ingredients, Drinks and Bakery rows, search and filter.
- Redesigned **All recipes** screen: type chips (All / Pizza / Dough / Drinks / Bakery), 2-column 210-high cards, search, filter and empty state.
- Unit tests for the redesign formatting and screens.

### Changed

- Version 0.0.9 (versionCode 9).
- Other screens (Learn, New recipe, ingredient pages, category page) keep the old look.

### Fixed

- Saved and All categories top spacing after the Phase 4 review.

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
